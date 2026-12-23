package com.seraphim.shared.storage

import android.content.Context
import com.tencent.mmkv.kmp.MMKV
import com.tencent.mmkv.kmp.initialize

fun initMMKV(context: Context) {
    MMKV.initialize(context.applicationContext)
}
