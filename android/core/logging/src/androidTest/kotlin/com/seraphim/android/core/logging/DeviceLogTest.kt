package com.seraphim.android.core.logging

import androidx.test.platform.app.InstrumentationRegistry
import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.SeraphimLogger
import java.io.File
import java.io.StringWriter
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLogTest {
    @Test
    fun realKeystoreAndLogbackSurviveReopeningWithConsoleDisabled() = runBlocking {
        val root = InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir
        val dir = File(root, "test-${UUID.randomUUID()}")
        val writer = LogbackFileWriter(dir, ::logKey)
        val logs = SeraphimLogger(writer, debug = false)
        logs.withTag("App").v { "before restart" }
        logs.http(logs.httpLevel("/test"), Severity.Debug) {
            "response body $it"
        }
        writer.close()
        assertEquals(0L, writer.failedWrites)
        val stored = File(dir, "current.log").readText()
        assertFalse("before restart" in stored)
        assertTrue(stored.startsWith("v1."))
        val next = LogbackFileWriter(dir, ::logKey)
        val dump = StringWriter()
        next.exportTo(dump)
        next.close()
        assertTrue("before restart" in dump.toString())
        assertTrue("response body BODY" in dump.toString())
        dir.deleteRecursively()
        Unit
    }

    @Test
    fun rollingDoesNotLoseRecordsOrSplitMessages() = runBlocking {
        val root = InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir
        val dir = File(root, "test-${UUID.randomUUID()}")
        val file = LogbackFileWriter(dir)
        val text = "x".repeat(16 * 1024)
        repeat(1024) { file.log(Severity.Debug, text, "HTTP") }
        file.close()
        assertEquals(file.lastError, 0L, file.failedWrites)
        val files = dir.listFiles()!!.filter { it.extension == "log" }
        assertTrue(files.size >= 2)
        val numbers = files.flatMap { log ->
            log.readLines().map {
                val entry = Json.parseToJsonElement(it).jsonObject
                assertEquals(text, entry.getValue("message").jsonPrimitive.content)
                entry.getValue("sequence").jsonPrimitive.content.toInt()
            }
        }
        assertEquals((1..1024).toList(), numbers.sorted())
        dir.deleteRecursively()
        Unit
    }
}
