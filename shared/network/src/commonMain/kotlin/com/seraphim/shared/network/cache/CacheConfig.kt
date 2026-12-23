package com.seraphim.shared.network.cache

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.util.AttributeKey
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

enum class CachePolicy { Disabled, CacheFirst, NetworkFirst, CacheOnly, Refresh }

class CacheConfig {
    var policy = CachePolicy.CacheFirst
    var ttl = 5.minutes
    var maxStale = Duration.ZERO
    var forceRefresh = false
    var tag = ""
    var schemaVersion = 1
}

internal val CacheOptions = AttributeKey<CacheConfig>("SeraphimGetCache")

/** Only NetworkClient GET requests with this attribute participate in application caching. */
fun HttpRequestBuilder.cache(configure: CacheConfig.() -> Unit = {}) {
    val options = CacheConfig().apply(configure)
    require(options.ttl.isFinite() && !options.ttl.isNegative())
    require(options.maxStale.isFinite() && !options.maxStale.isNegative())
    require(!(options.forceRefresh && options.policy == CachePolicy.CacheOnly))
    attributes.put(CacheOptions, options)
}
