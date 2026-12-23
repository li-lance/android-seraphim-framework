package com.seraphim.shared.network.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class IndexedDbCacheStoreTest {
    @Test
    fun persistsBetweenConnections() = runTest {
        val name = "network-cache-test"
        val first = IndexedDbCacheStore(name)
        checkStore(first)
        first.put(CacheEntry("persist", "one", "", "42", 1L, 2L, 3L))
        val second = IndexedDbCacheStore(name)
        assertEquals("42", second.get("persist")?.payload)
        second.clearScope("one")
    }
}
