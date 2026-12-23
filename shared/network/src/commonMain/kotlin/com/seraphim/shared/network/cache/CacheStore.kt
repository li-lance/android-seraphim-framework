package com.seraphim.shared.network.cache

import kotlinx.serialization.Serializable

/** A private application cache. All timestamps are epoch milliseconds. */
@Serializable
data class CacheEntry(
    val key: String,
    val scope: String,
    val tag: String,
    val payload: String,
    val updatedAt: Long,
    val expiresAt: Long,
    val staleUntil: Long,
    val etag: String? = null,
    val cacheControl: String? = null,
)

interface CacheStore {
    suspend fun get(key: String): CacheEntry?
    suspend fun put(entry: CacheEntry)
    suspend fun remove(key: String)
    suspend fun clearScope(scope: String)
    suspend fun clearTag(scope: String, tag: String)
}
