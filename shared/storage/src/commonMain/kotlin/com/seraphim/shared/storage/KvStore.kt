package com.seraphim.shared.storage

import kotlinx.coroutines.flow.Flow

/** 每个名称使用固定的类型。键不存在或被移除时，读取结果为 [defaultValue]。 */
data class KvKey<T : Any>(val name: String, val defaultValue: T) {
    init {
        require(name.isNotEmpty()) { "An empty storage key is not supported" }
        when (defaultValue) {
            is Boolean, is Int, is Long, is Float, is Double, is String -> Unit

            else -> throw IllegalArgumentException(
                "Unsupported type: ${defaultValue::class.simpleName}",
            )
        }
    }
}

interface KvStore {
    operator fun <T : Any> get(key: KvKey<T>): T

    /** 写入失败时抛出 IllegalStateException。 */
    operator fun <T : Any> set(key: KvKey<T>, value: T)

    operator fun contains(key: KvKey<*>): Boolean

    fun remove(key: KvKey<*>)

    fun clear()

    /** 每次订阅先读取当前值，再观察通过此实例写入、删除或清空后的值。 */
    fun <T : Any> observe(key: KvKey<T>): Flow<T>
}
