package com.seraphim.shared.storage

import com.tencent.mmkv.kmp.MMKV

private val defaultStore by lazy { MmkvStore(MMKV.defaultMMKV()) }

/** 在平台入口调用 initMMKV 后访问。新旧 API 共用同一个默认实例。 */
val defaultKvStore: KvStore get() = defaultStore

fun Any.safeKvSave(key: String) {
    defaultKvStore[KvKey(key, this)] = this
}

fun <T> safeKvGet(key: String, defaultValue: T): T {
    requireNotNull(defaultValue) { "A non-null default value is required" }
    return defaultKvStore[KvKey(key, defaultValue)]
}

fun kvRemove(key: String) = defaultStore.remove(key)

fun kvContains(key: String): Boolean = defaultStore.contains(key)

fun kvClearAll() = defaultKvStore.clear()
