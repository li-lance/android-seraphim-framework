package com.seraphim.android.core.logging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.HttpLogLevel
import com.seraphim.shared.logging.SeraphimLog

/** Explicit adb broadcasts in debug builds only. No file controls are exposed. */
class LogControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val console = SeraphimLog.console
        console.enabled = intent.getBooleanExtra("enabled", console.enabled)
        HttpLogLevel.entries.find { it.name.equals(intent.getStringExtra("http"), true) }
            ?.let { console.httpLevel = it }
        Severity.entries.find { it.name.equals(intent.getStringExtra("min"), true) }
            ?.let { console.minSeverity = it }
        intent.getStringExtra("url")?.let { filter ->
            console.httpFilter = { it.contains(filter, ignoreCase = true) }
        }
        intent.getStringExtra("tag")?.let { filter ->
            console.tagFilter = { it.contains(filter, ignoreCase = true) }
        }
        if (isOrderedBroadcast) {
            resultData =
                "enabled=${console.enabled} min=${console.minSeverity} http=${console.httpLevel}"
        }
    }
}
