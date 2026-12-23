package com.seraphim.shared.storage

import com.tencent.mmkv.kmp.MMKV
import com.tencent.mmkv.kmp.initialize

/** 在 iOS 应用启动时从主线程调用。 */
fun initMMKV() {
    MMKV.initialize()
}
