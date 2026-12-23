package com.seraphim.shared.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class SeraphimLoggerTest {
    private class Recorder : LogWriter() {
        val messages = mutableListOf<String>()
        override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
            messages += message
        }
    }

    @Test
    fun consoleChangesNeverFilterLocalEvents() {
        val file = Recorder()
        val console = Recorder()
        val logs = SeraphimLogger(file, debug = true, consoleWriter = console)
        val log = logs.withTag("Orders")
        log.v { "first" }
        logs.console.minSeverity = Severity.Warn
        log.d { "second" }
        logs.console.enabled = false
        log.e(IllegalStateException("test failure")) { "third" }
        assertEquals(listOf("first"), console.messages)
        assertEquals(3, file.messages.size)
        assertContains(file.messages.last(), "IllegalStateException")
        assertContains(file.messages.last(), "test failure")
    }

    @Test
    fun longUnicodeMessageIsReconstructableAndLocalMessageIsNotSplit() {
        val console = Recorder()
        val file = Recorder()
        val logs = SeraphimLogger(file, true, console)
        val text = "你好🍎🍊\n".repeat(5000)
        logs.withTag("Screen").i { text }
        assertEquals(text, file.messages.single())
        kotlin.test.assertTrue(console.messages.all { it.encodeToByteArray().size <= 3500 })
        assertEquals(text, console.messages.joinToString("") { it.substringAfter("] ") })
    }

    @Test
    fun secretsInFreeTextXmlAndExceptionsAreMasked() {
        val file = Recorder()
        val log = SeraphimLogger(file).withTag("Login")
        log.e(IllegalStateException("access_token=unsafe")) {
            """<password>unsafe</password> user=visible"""
        }
        kotlin.test.assertFalse("unsafe" in file.messages.single())
        assertContains(file.messages.single(), "user=visible")
    }
}
