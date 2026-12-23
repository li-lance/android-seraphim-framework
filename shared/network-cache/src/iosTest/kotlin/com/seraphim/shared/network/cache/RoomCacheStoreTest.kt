package com.seraphim.shared.network.cache

import com.seraphim.shared.database.NativeDatabaseFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class RoomCacheStoreTest {
    @Test
    fun persistsBetweenConnections() = runTest {
        fun open() = RoomCacheStore.open(
            NativeDatabaseFactory.forDatabase<NetworkCacheDatabase>(),
            "cache-test.db",
        )

        val first = open()
        try {
            checkStore(first)
            first.put(CacheEntry("persist", "one", "", "42", 1L, 2L, 3L))
        } finally {
            first.close()
        }
        val second = open()
        try {
            assertEquals("42", second.get("persist")?.payload)
            second.clearScope("one")
        } finally {
            second.close()
        }
    }
}
