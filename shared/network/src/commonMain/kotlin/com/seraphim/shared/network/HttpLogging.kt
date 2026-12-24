package com.seraphim.shared.network

import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.HttpLogLevel
import com.seraphim.shared.logging.MASK
import com.seraphim.shared.logging.SeraphimLog
import com.seraphim.shared.logging.SeraphimLogger
import com.seraphim.shared.logging.isSensitiveField
import com.seraphim.shared.logging.redactJson
import com.seraphim.shared.logging.redactLogText
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.HttpClientCall
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.isSaved
import io.ktor.client.request.HttpSendPipeline
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HeadersBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.charset
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.PartData
import io.ktor.http.contentType
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.hostWithPortIfSpecified
import io.ktor.util.AttributeKey
import io.ktor.util.appendIfNameAbsent
import io.ktor.utils.io.charsets.Charsets
import io.ktor.utils.io.core.readText
import kotlin.time.TimeSource
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.io.Buffer

internal class HttpTrace(val logs: SeraphimLogger, val level: HttpLogLevel) {
    private val id = Uuid.random()
    var attempt = 0
    val label get() = "[req=$id attempt=$attempt]"

    fun emit(line: String, headers: Headers, body: String?, end: String) {
        logs.http(level, Severity.Debug) { detail ->
            buildString {
                append("$label $line")
                if (detail >= HttpLogLevel.HEADERS) {
                    headers.forEach { name, values ->
                        for (value in values) {
                            append("\n$name: ")
                            append(if (isSensitiveField(name)) MASK else redactLogText(value))
                        }
                    }
                    if (detail == HttpLogLevel.BODY && !body.isNullOrEmpty()) append("\n\n$body")
                    append("\n$end")
                }
            }
        }
    }

    fun failure(stage: String, cause: Throwable) {
        val cancelled = cause is CancellationException
        logs.http(level, if (cancelled) Severity.Debug else Severity.Error) { detail ->
            val title = if (cancelled) "CANCELLED" else "$stage FAILED"
            val reason = if (detail == HttpLogLevel.BODY) {
                redactLogText(cause.stackTraceToString())
            } else {
                cause::class.simpleName
            }
            "$label <-- HTTP $title: $reason"
        }
    }
}

internal val traceKey = AttributeKey<HttpTrace>("SeraphimTrace")

@PublishedApi
internal fun HttpResponse.logDecodeFailure(cause: Throwable) {
    call.attributes.getOrNull(traceKey)?.failure("DECODE", cause)
}

/** Install once on either a product client or a test engine. */
fun HttpClientConfig<*>.installSeraphimHttpLogging(logs: SeraphimLogger = SeraphimLog) {
    install(
        createClientPlugin("SeraphimHttpLogging") {
            onRequest { request, _ ->
                if (!logs.isActive) return@onRequest
                request.attributes.put(
                    traceKey,
                    HttpTrace(logs, logs.httpLevel(request.url.build().safeUrl())),
                )
            }

            // At Monitoring the body is serialized and retries/redirects are separate sends.
            client.sendPipeline.intercept(HttpSendPipeline.Monitoring) {
                val trace = context.attributes.getOrNull(traceKey) ?: return@intercept
                trace.attempt++
                val method = context.method.value
                val url = context.url.build().safeUrl()
                val content = subject as OutgoingContent
                val headers = HeadersBuilder().apply {
                    appendAll(context.headers.build())
                    appendAll(content.headers)
                    content.contentType?.let {
                        appendIfNameAbsent(HttpHeaders.ContentType, it.toString())
                    }
                    content.contentLength?.let {
                        appendIfNameAbsent(HttpHeaders.ContentLength, it.toString())
                    }
                }.build()
                val requestBody = previewSafely { content.preview(headers) }
                trace.emit("--> $method $url", headers, requestBody, "--> END $method")
                val start = TimeSource.Monotonic.markNow()
                val call = try {
                    proceed() as HttpClientCall
                } catch (error: Throwable) {
                    trace.failure("REQUEST", error)
                    throw error
                }
                val response = call.response
                val elapsed = start.elapsedNow().inWholeMilliseconds
                val body = previewSafely {
                    val type = response.contentType()
                    val isEventStream = type?.match(ContentType.Text.EventStream) == true
                    when {
                        !response.isSaved || isEventStream -> "[stream]"
                        response.headers.isFile() || !isText(type) -> "[binary]"
                        else -> textBody(response.readRawBytes(), type)
                    }
                }
                trace.emit(
                    "<-- ${response.status} $url (${elapsed}ms)",
                    response.headers,
                    body,
                    "<-- END HTTP",
                )
            }
        },
    )
}

// Malformed content metadata must not change the HTTP outcome or expose raw bytes.
private inline fun previewSafely(read: () -> String?): String? = try {
    read()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    "[unavailable: ${e::class.simpleName}]"
}

private fun Url.safeUrl(): String {
    val base = protocol.name + "://" + hostWithPortIfSpecified + encodedPath
    return if (encodedQuery.isEmpty()) base else "$base?${redactParams(encodedQuery)}"
}

private fun redactParams(value: String) = value.split('&').joinToString("&") {
    val key = it.substringBefore('=')
    val sensitive = try {
        isSensitiveField(key.decodeURLQueryComponent())
    } catch (_: IllegalArgumentException) {
        true
    }
    if (sensitive) "$key=$MASK" else it
}

private fun Headers.isFile(): Boolean =
    get(HttpHeaders.ContentDisposition)?.contains("attachment", ignoreCase = true) == true

private fun isText(type: ContentType?) = type == null ||
    type.contentType.equals("text", true) ||
    type.contentSubtype.lowercase().let {
        it.endsWith("json") ||
            it.endsWith("xml") ||
            it == "x-www-form-urlencoded" ||
            it == "javascript"
    }

private fun textBody(bytes: ByteArray, type: ContentType?): String {
    val charset = type?.charset() ?: Charsets.UTF_8
    val text = if (charset == Charsets.UTF_8) {
        bytes.decodeToString()
    } else {
        Buffer().apply { write(bytes) }.readText(charset)
    }
    if (type == null && ('\u0000' in text || '\uFFFD' in text)) return "[binary]"
    return when {
        type?.match(ContentType.Application.FormUrlEncoded) == true -> redactParams(text)

        type?.contentSubtype?.endsWith("json", true) == true ||
            text.trimStart().firstOrNull() in listOf('{', '[') -> redactJson(text)

        else -> redactLogText(text)
    }
}

@OptIn(io.ktor.utils.io.InternalAPI::class)
private fun OutgoingContent.preview(headers: Headers): String? = when (this) {
    is OutgoingContent.NoContent -> null

    is MultiPartFormDataContent -> parts.joinToString("\n") { part ->
        val name = part.name.orEmpty()
        val value = when {
            part !is PartData.FormItem -> {
                val length = part.headers[HttpHeaders.ContentLength] ?: "?"
                val type = part.contentType ?: ContentType.Application.OctetStream
                "[file $type $length bytes]"
            }

            isSensitiveField(name) -> MASK

            else -> redactLogText(part.value)
        }
        "$name=$value"
    }

    is OutgoingContent.ByteArrayContent -> {
        val type = contentType ?: headers[HttpHeaders.ContentType]?.let(ContentType::parse)
        if (headers.isFile() || !isText(type)) "[binary]" else textBody(bytes(), type)
    }

    else -> "[stream]"
}
