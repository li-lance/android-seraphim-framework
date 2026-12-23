package com.seraphim.shared.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import co.touchlab.kermit.io.RollingFileLogWriter
import co.touchlab.kermit.io.RollingFileLogWriterConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private object IosLogWriter : LogWriter() {
    private val queue = Channel<() -> Unit>(256)
    private val file by lazy {
        val root = NSSearchPathForDirectoriesInDomains(
            NSApplicationSupportDirectory,
            NSUserDomainMask,
            true,
        )
            .first() as String
        val directory = Path(root, "SeraphimLogs")
        SystemFileSystem.createDirectories(directory)
        RollingFileLogWriter(
            RollingFileLogWriterConfig(
                "app",
                directory,
                rollOnSize = 10L * 1024 * 1024,
                maxLogFiles = 10,
            ),
        )
    }

    init {
        CoroutineScope(Dispatchers.Default).launch {
            for (write in queue) {
                runCatching {
                    write()
                }.onFailure { println("Seraphim log write failed: ${it::class.simpleName}") }
            }
        }
    }

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        queue.trySendBlocking { file.log(severity, message, tag, throwable) }
    }
}

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun initializeIosLogging(debug: Boolean = kotlin.native.Platform.isDebugBinary) {
    SeraphimLog.initialize(IosLogWriter, debug)
}
