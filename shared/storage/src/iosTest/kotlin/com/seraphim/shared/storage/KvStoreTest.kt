package com.seraphim.shared.storage

import com.tencent.mmkv.kmp.MMKV
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class KvStoreTest {
    private lateinit var store: KvStore

    @BeforeTest
    fun prepare() {
        initMMKV()
        store = MmkvStore(MMKV.mmkvWithID("kv-store-test"))
        store.clear()
    }

    @Test
    fun roundTripsSupportedTypesAndRestoresDefaults() {
        fun <T : Any> checkValue(key: KvKey<T>, value: T) {
            assertFalse(key in store)
            assertEquals(key.defaultValue, store[key])
            store[key] = value
            assertTrue(key in store)
            assertEquals(value, store[key])
            store.remove(key)
            assertEquals(key.defaultValue, store[key])
        }

        checkValue(KvKey("text", "default"), "中文")
        checkValue(KvKey("enabled", false), true)
        checkValue(KvKey("count", 0), Int.MIN_VALUE)
        checkValue(KvKey("time", 0L), Long.MAX_VALUE)
        checkValue(KvKey("scale", 1f), 1.5f)
        checkValue(KvKey("ratio", 0.0), 0.125)
        assertFailsWith<IllegalArgumentException> { KvKey("list", listOf(1)) }
    }

    @Test
    fun observesWritesRemovalAndClear() = runBlocking {
        val key = KvKey("count", 0)
        val values = withTimeout(5_000) {
            var step = 0
            store.observe(key).onEach {
                when (step++) {
                    0 -> store[key] = 1

                    1 -> {
                        store[key] = 1
                        store[KvKey("other", 0)] = 99
                        store.remove(key)
                    }

                    2 -> store[key] = 2

                    3 -> store.clear()
                }
            }.take(5).toList()
        }
        assertEquals(listOf(0, 1, 0, 2, 0), values)
    }
}
