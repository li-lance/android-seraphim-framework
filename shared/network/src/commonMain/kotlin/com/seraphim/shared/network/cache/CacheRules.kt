package com.seraphim.shared.network.cache

import com.seraphim.shared.network.Response
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import okio.ByteString.Companion.encodeUtf8

/** Length delimiters preserve repeated values and query ordering without persisting the URL. */
internal fun HttpRequestBuilder.cacheKey(scope: String, version: Int): String = buildString {
    fun part(value: String) {
        append(value.length).append(':').append(value)
    }
    part("GET")
    part(version.toString())
    part(scope)
    part(url.buildString())
    headers.names().map { it.lowercase() }.sorted().forEach { name ->
        if (name != "authorization" && name != "cookie" && name != "cache-control") {
            part(name)
            val values = headers.getAll(name).orEmpty()
            part(values.size.toString())
            values.forEach { part(it) }
        }
    }
}.encodeUtf8().sha256().hex()

private fun String?.directives() = this.orEmpty().lowercase().split(',').map { it.trim() }

internal fun HttpRequestBuilder.requiresValidation() =
    headers[HttpHeaders.CacheControl].directives().any { it == "no-cache" || it == "max-age=0" }

internal fun HttpRequestBuilder.canCache(scope: String): Boolean {
    val credentials = HttpHeaders.Authorization in headers || HttpHeaders.Cookie in headers
    return (!credentials || scope.isNotBlank()) &&
            HttpHeaders.Range !in headers &&
            HttpHeaders.IfNoneMatch !in headers &&
            "no-store" !in headers[HttpHeaders.CacheControl].directives()
}

internal fun Response.toEntry(
    request: HttpRequestBuilder,
    config: CacheConfig,
    key: String,
    scope: String,
    previous: CacheEntry?,
    now: Long,
): CacheEntry? {
    val revalidated = previous.takeIf { status == 304 }
    val control =
        headers.getAll(HttpHeaders.CacheControl)?.joinToString(",") ?: revalidated?.cacheControl
    val rules = control.directives()
    if (status != 200 && revalidated == null || "no-store" in rules) return null
    val vary = headers.getAll(HttpHeaders.Vary).orEmpty().flatMap {
        it.split(',')
    }.map { it.trim().lowercase() }
    if (vary.any {
            it == "*" || it == "cookie" || it == "authorization" || it !in request.headers
        }
    ) {
        return null
    }
    val maxAge = rules.firstOrNull { it.startsWith("max-age=") }
        ?.substringAfter('=')?.trim('"')?.toLongOrNull()
    val age = headers[HttpHeaders.Age]?.toLongOrNull()?.coerceAtLeast(0) ?: 0
    val lifetime = if (maxAge != null) {
        (maxAge.coerceIn(0, Int.MAX_VALUE.toLong()) - age).coerceAtLeast(0) * 1000
    } else {
        Long.MAX_VALUE
    }
    val validate = rules.any { it.substringBefore('=') == "no-cache" }
    val ttl = if (validate) 0L else minOf(config.ttl.inWholeMilliseconds, lifetime)
    val canUseStale = !validate && "must-revalidate" !in rules
    val stale = if (canUseStale) config.maxStale.inWholeMilliseconds else 0L
    return CacheEntry(
        key, scope, config.tag, revalidated?.payload ?: body, now, now + ttl, now + ttl + stale,
        headers[HttpHeaders.ETag] ?: revalidated?.etag, control,
    )
}
