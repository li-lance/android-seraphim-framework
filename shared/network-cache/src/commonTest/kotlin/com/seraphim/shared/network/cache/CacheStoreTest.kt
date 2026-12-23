package com.seraphim.shared.network.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

internal suspend fun checkStore(store: CacheStore) {
    val first = CacheEntry("first", "one", "list", "[]", 0L, 100L, 200L, "etag")
    val second = first.copy(key = "second", scope = "two")
    val detail = first.copy(key = "detail", tag = "detail")
    store.put(first)
    store.put(second)
    store.put(detail)
    assertEquals(first, store.get("first"))
    store.put(first.copy(payload = "[1]"))
    assertEquals("[1]", store.get("first")?.payload)
    store.clearTag("one", "list")
    assertNull(store.get("first"))
    assertEquals(second, store.get("second"))
    assertEquals(detail, store.get("detail"))
    store.clearScope("one")
    assertNull(store.get("detail"))
    assertEquals(second, store.get("second"))
    store.remove("second")
    assertNull(store.get("second"))
}

class CacheStoreTest {
    @Test
    fun memoryStoreHonorsScopesAndTags() = runTest {
        checkStore(MemoryCacheStore())
    }
}
