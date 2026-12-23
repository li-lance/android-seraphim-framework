package com.seraphim.shared.network

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.HttpLogLevel
import com.seraphim.shared.logging.SeraphimLogger
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest

class HttpLoggingTest {
    private class Recorder : LogWriter() {
        val messages = mutableListOf<String>()
        override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
            messages += message
        }
    }

    private val console = Recorder()
    private val file = Recorder()
    private val logs = SeraphimLogger(file, true, console)

    @Test
    fun fourLevelsOnOneClientAlwaysKeepBothTextBodiesAndRedactSecrets() = runTest {
        val response = """{"error":"invalid","user":{"password":"secret"}}"""
        val engine = MockEngine {
            respond(
                response,
                HttpStatusCode.BadRequest,
                headersOf(
                    "Content-Type" to listOf("application/json"),
                    "Set-Cookie" to listOf("sid=secret"),
                ),
            )
        }
        HttpClient(engine) { installSeraphimHttpLogging(logs) }.use { http ->
            for (level in HttpLogLevel.entries) {
                logs.console.httpLevel = level
                file.messages.clear()
                console.messages.clear()
                val result = http.post("https://example.org/orders?token=secret&page=2") {
                    header(HttpHeaders.Authorization, "Bearer secret")
                    header("X-Trace", "ok")
                    contentType(ContentType.Application.Json)
                    setBody("""{"sku":"apple","access_token":"secret"}""")
                }
                assertEquals(response, result.bodyAsText())
                val local = file.messages.joinToString()
                val visible = console.messages.joinToString()
                assertContains(local, "--> POST")
                assertContains(local, "<-- 400")
                assertContains(local, "X-Trace: ok")
                assertContains(local, "apple")
                assertContains(local, "invalid")
                assertContains(local, "page=2")
                assertFalse("secret" in local + visible)
                assertEquals(level != HttpLogLevel.NONE, "--> POST" in visible)
                assertEquals(level >= HttpLogLevel.HEADERS, "X-Trace: ok" in visible)
                assertEquals(level == HttpLogLevel.BODY, "apple" in visible)
                assertEquals(level == HttpLogLevel.BODY, "invalid" in visible)
            }
        }
    }

    @Test
    fun decodingErrorsKeepRequestIdAndBodyOnlyOnce() = runTest {
        val engine = MockEngine { respond("""{"item":"broken"}""") }
        HttpClient(engine) { installSeraphimHttpLogging(logs) }.use { http ->
            val api = NetworkClient(http, "https://example.org")
            kotlin.test.assertIs<NetworkResult.Failure>(api.get<Int>("/orders"))
            assertEquals(3, file.messages.size)
            val id = file.messages.first().substringBefore("]")
            assertContains(file.messages.last(), id)
            assertContains(file.messages.last(), "DECODE FAILED")
        }
    }

    @Test
    fun fileOrFilterExceptionsNeverChangeTheHttpResult() = runTest {
        val failing = object : LogWriter() {
            override fun log(
                severity: Severity,
                message: String,
                tag: String,
                throwable: Throwable?,
            ) {
                error("disk unavailable")
            }
        }
        val logger = SeraphimLogger(failing, true, console)
        logger.console.httpFilter = { error("filter unavailable") }
        HttpClient(MockEngine { respond("hello") }) {
            installSeraphimHttpLogging(logger)
        }.use { http ->
            assertEquals("hello", http.post("https://example.org/orders").bodyAsText())
        }
    }

    @Test
    fun binaryAndStreamingBodiesStayReadableButOnlyMetadataIsLogged() = runTest {
        val engine = MockEngine { request ->
            val type = if (request.url.encodedPath == "/file") {
                "application/octet-stream"
            } else {
                "text/event-stream"
            }
            respond("private payload", headers = headersOf("Content-Type", type))
        }
        HttpClient(engine) { installSeraphimHttpLogging(logs) }.use { http ->
            val fileResponse = http.post("https://example.org/file") {
                contentType(ContentType.Application.OctetStream)
                setBody("upload payload".encodeToByteArray())
            }
            assertEquals("private payload", fileResponse.bodyAsText())
            http.prepareGet("https://example.org/stream").execute { response ->
                assertEquals("private payload", response.bodyAsText())
            }
            val output = file.messages.joinToString()
            assertContains(output, "[binary]")
            assertContains(output, "[stream]")
            assertFalse("payload" in output + console.messages.joinToString())
        }
    }

    @Test
    fun multipartKeepsFormFieldsAndFileMetadataAndRespectsResponseCharset() = runTest {
        val engine = MockEngine {
            respond(
                byteArrayOf(99, 97, 102, -23),
                headers = headersOf("Content-Type", "text/plain; charset=ISO-8859-1"),
            )
        }
        HttpClient(engine) { installSeraphimHttpLogging(logs) }.use { http ->
            val form = formData {
                append("title", "订单")
                append("password", "sensitive")
                append("upload", "private payload".encodeToByteArray())
            }
            val response = http.post("https://example.org/orders") {
                setBody(MultiPartFormDataContent(form))
            }
            assertEquals("café", response.bodyAsText())
            val request = file.messages.first()
            assertContains(request, "title=订单")
            assertContains(request, "upload=[file")
            assertContains(request, "15 bytes]")
            assertContains(file.messages.last(), "café")
            val output = (file.messages + console.messages).joinToString()
            assertFalse("sensitive" in output || "private payload" in output)
        }
    }

    @Test
    fun inFlightLevelIsStableAndFailuresAreLoggedEvenWithConsoleOff() = runTest {
        val engine = MockEngine { request ->
            logs.console.httpLevel = HttpLogLevel.NONE
            if (request.url.encodedPath == "/failed") error("failed with token=secret")
            respond("hello")
        }
        HttpClient(engine) { installSeraphimHttpLogging(logs) }.use { http ->
            http.post("https://example.org/orders")
            assertContains(console.messages.last(), "hello")
            val before = console.messages.size
            kotlin.test.assertFailsWith<IllegalStateException> {
                http.post("https://example.org/failed")
            }
            assertEquals(before, console.messages.size)
            assertContains(file.messages.last(), "REQUEST FAILED")
            assertContains(file.messages.last(), "IllegalStateException")
            assertFalse("secret" in file.messages.last())
        }
    }

    @Test
    fun largeRedactedResponseDoesNotLoseTheTailOrModifyTheDto() = runTest {
        logs.console.httpLevel = HttpLogLevel.NONE
        val value = "x".repeat(1024 * 1024) + "最后一条🍎"
        val body = """{"text":"$value","token":"secret"}"""
        HttpClient(MockEngine { respond(body) }) { installSeraphimHttpLogging(logs) }.use { http ->
            assertEquals(body, http.post("https://example.org/items").bodyAsText())
            val saved = file.messages.last()
            kotlin.test.assertTrue(value in saved)
            assertFalse("secret" in saved)
        }
    }
}
