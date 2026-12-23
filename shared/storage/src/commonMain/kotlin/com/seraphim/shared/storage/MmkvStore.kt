package com.seraphim.shared.storage

import com.tencent.mmkv.kmp.MMKV
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.update
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalAtomicApi::class)
internal class MmkvStore(private val kv: MMKV) : KvStore {
    private val listeners = AtomicReference(emptySet<(String?) -> Unit>())

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(key: KvKey<T>): T {
        val name = key.name
        return when (val default = key.defaultValue) {
            is Boolean -> kv.decodeBool(name, default)
            is Int -> kv.decodeInt(name, default)
            is Long -> kv.decodeLong(name, default)
            is Float -> kv.decodeFloat(name, default)
            is Double -> kv.decodeDouble(name, default)
            is String -> kv.decodeString(name, default) ?: default
            else -> error("Unsupported key type")
        } as T
    }

    override fun <T : Any> set(key: KvKey<T>, value: T) {
        val name = key.name
        require(key.defaultValue::class == value::class) { "Unexpected type for key $name" }
        val saved = when (value) {
            is Boolean -> kv.encodeBool(name, value)
            is Int -> kv.encodeInt(name, value)
            is Long -> kv.encodeLong(name, value)
            is Float -> kv.encodeFloat(name, value)
            is Double -> kv.encodeDouble(name, value)
            is String -> kv.encodeString(name, value)
            else -> error("Unsupported value type")
        }
        check(saved) { "MMKV failed to write key $name" }
        notifyChanged(name)
    }

    override fun contains(key: KvKey<*>) = contains(key.name)

    fun contains(name: String) = kv.containsKey(name)

    override fun remove(key: KvKey<*>) = remove(key.name)

    fun remove(name: String) {
        kv.removeValueForKey(name)
        notifyChanged(name)
    }

    override fun clear() {
        kv.clearAll()
        notifyChanged(null)
    }

    private fun notifyChanged(name: String?) {
        listeners.load().forEach { it(name) }
    }

    override fun <T : Any> observe(key: KvKey<T>): Flow<T> = callbackFlow {
        val listener: (String?) -> Unit = { name ->
            if (name == null || name == key.name) trySend(Unit)
        }
        // 先订阅再读取，合并快速连续写入。取消订阅后不保留键、值或收集器。
        listeners.update { it + listener }
        trySend(Unit)
        awaitClose { listeners.update { it - listener } }
    }.buffer(Channel.CONFLATED).map { get(key) }.distinctUntilChanged()
}
