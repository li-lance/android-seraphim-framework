package com.seraphim.shared.network.cache

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MemoryCacheStore(private val capacity: Int = 256) : CacheStore {
    init {
        require(capacity > 0)
    }

    private val lock = Mutex()
    private val entries = linkedMapOf<String, CacheEntry>()

    override suspend fun get(key: String) = lock.withLock { entries[key] }

    override suspend fun put(entry: CacheEntry) {
        lock.withLock {
            entries.remove(entry.key)
            entries[entry.key] = entry
            if (entries.size > capacity) entries.remove(entries.keys.first())
        }
    }

    override suspend fun remove(key: String) {
        lock.withLock { entries.remove(key) }
    }

    override suspend fun clearScope(scope: String) {
        lock.withLock { entries.values.removeAll { it.scope == scope } }
    }

    override suspend fun clearTag(scope: String, tag: String) {
        lock.withLock { entries.values.removeAll { it.scope == scope && it.tag == tag } }
    }
}
