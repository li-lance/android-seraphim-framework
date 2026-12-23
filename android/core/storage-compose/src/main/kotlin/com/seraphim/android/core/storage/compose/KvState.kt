package com.seraphim.android.core.storage.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore

/** 首帧读取已保存的值。切换存储实例、键名或默认值时重新订阅。 */
@Composable
fun <T : Any> KvStore.collectAsStateWithLifecycle(key: KvKey<T>): State<T> = key(this, key) {
    val initial = remember { get(key) }
    val values = remember { observe(key) }
    values.collectAsStateWithLifecycle(initialValue = initial)
}
