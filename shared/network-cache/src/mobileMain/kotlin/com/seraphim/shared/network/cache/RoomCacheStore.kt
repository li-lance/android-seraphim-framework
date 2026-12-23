package com.seraphim.shared.network.cache

import com.seraphim.shared.database.DatabaseBuilder
import com.seraphim.shared.database.DatabaseFactory

class RoomCacheStore(private val database: NetworkCacheDatabase) :
    CacheStore,
    AutoCloseable {
    private val dao = database.cacheDao()

    override suspend fun get(key: String) = dao.get(key)?.run {
        CacheEntry(key, scope, tag, payload, updatedAt, expiresAt, staleUntil, etag, cacheControl)
    }

    override suspend fun put(entry: CacheEntry) = entry.run {
        dao.put(
            NetworkCacheEntity(
                key, scope, tag, payload, updatedAt, expiresAt, staleUntil, etag, cacheControl,
            ),
        )
    }

    override suspend fun remove(key: String) = dao.remove(key)
    override suspend fun clearScope(scope: String) = dao.clearScope(scope)
    override suspend fun clearTag(scope: String, tag: String) = dao.clearTag(scope, tag)
    override fun close() = database.close()

    companion object {
        fun open(factory: DatabaseFactory, name: String = "network-cache.db") =
            RoomCacheStore(DatabaseBuilder.build(factory, NetworkCacheDatabase::class, name))
    }
}
