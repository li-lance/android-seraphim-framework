package com.seraphim.android.core.logging

import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.SeraphimLogger
import java.io.StringWriter
import javax.crypto.KeyGenerator
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LogbackFileWriterTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun releaseRoundTripsAllLevelsAndLongMessagesWithoutPlaintext() = runBlocking {
        val dir = folder.newFolder()
        val key = KeyGenerator.getInstance("AES").generateKey()
        val file = LogbackFileWriter(dir) { key }
        val logs = SeraphimLogger(file, debug = false)
        val text = "日志🍎".repeat(4096)
        val expected = (0..300).map { if (it == 0) text else "content #$it" }
        expected.forEachIndexed { index, value ->
            logs.withTag("Orders").log(Severity.entries[index % 6], "Orders", null, value)
        }
        val dump = StringWriter()
        file.exportTo(dump)
        assertTrue(dir.listFiles()!!.any { it.length() > 0 })
        assertFalse(dir.listFiles()!!.any { it.readText().contains("content") })
        assertEquals(
            expected,
            dump.toString().lineSequence().filter { it.isNotBlank() }.map {
                Json.parseToJsonElement(it).jsonObject.getValue("message").jsonPrimitive.content
            }.toList(),
        )
        file.close()
    }
}
