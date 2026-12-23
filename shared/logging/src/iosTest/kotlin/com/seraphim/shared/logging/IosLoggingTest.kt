package com.seraphim.shared.logging

import kotlin.test.Test
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

class IosLoggingTest {
    @Test
    fun localFileReceivesVerboseWithConsoleDisabled() = runTest {
        initializeIosLogging(debug = false)
        val marker = Uuid.random().toString()
        SeraphimLog.withTag("Test").v { marker }
        val root = NSSearchPathForDirectoriesInDomains(
            NSApplicationSupportDirectory,
            NSUserDomainMask,
            true,
        ).first() as String
        val path = Path(root, "SeraphimLogs", "app.log")
        withContext(Dispatchers.Default) {
            withTimeout(5000) {
                while (!SystemFileSystem.exists(path) ||
                    !SystemFileSystem.source(path).buffered().use { marker in it.readString() }
                ) {
                    delay(20)
                }
            }
        }
    }
}
