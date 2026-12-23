package com.seraphim.shared.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import co.touchlab.kermit.platformLogWriter
import kotlin.concurrent.Volatile

enum class HttpLogLevel { NONE, BASIC, HEADERS, BODY }

class ConsoleSettings internal constructor(debug: Boolean) {
    @Volatile
    var enabled = debug

    @Volatile
    var minSeverity = Severity.Verbose

    @Volatile
    var httpLevel = if (debug) HttpLogLevel.BODY else HttpLogLevel.NONE

    @Volatile
    var tagFilter: (String) -> Boolean = { true }

    @Volatile
    var httpFilter: (String) -> Boolean = { true }
}

/** The app initializes this once. Existing tagged loggers see changes immediately. */
val SeraphimLog = SeraphimLogger()

class SeraphimLogger(
    fileWriter: LogWriter? = null,
    debug: Boolean = false,
    private val consoleWriter: LogWriter = platformLogWriter(),
) {
    val console = ConsoleSettings(debug)

    @Volatile
    private var local = fileWriter
    val isActive: Boolean get() = local != null || console.enabled

    /** Synchronous sink/filter failures must not interrupt application or network code. */
    @Volatile
    var lastFailure: Exception? = null
        private set

    private inline fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (e: Exception) {
        lastFailure = e
        null
    }

    fun initialize(fileWriter: LogWriter, debug: Boolean) {
        local = fileWriter
        console.enabled = debug
        console.httpLevel = if (debug) HttpLogLevel.BODY else HttpLogLevel.NONE
    }

    private val business = Logger(
        loggerConfigInit(
            object : LogWriter() {
                override fun log(
                    severity: Severity,
                    message: String,
                    tag: String,
                    throwable: Throwable?,
                ) {
                    val stack = throwable?.stackTraceToString()
                    val safe = redactLogText(if (stack == null) message else "$message\n$stack")
                    attempt { local?.log(severity, safe, tag) }
                    attempt {
                        if (console.enabled &&
                            severity >= console.minSeverity &&
                            console.tagFilter(tag)
                        ) {
                            printConsole(severity, tag, safe)
                        }
                    }
                }
            },
        ),
    )

    fun withTag(tag: String): Logger = business.withTag(tag)

    /** Snapshot once per request so a level change can't split a request/response pair. */
    fun httpLevel(url: String): HttpLogLevel =
        if (console.enabled && attempt { console.httpFilter(url) } == true) {
            console.httpLevel
        } else {
            HttpLogLevel.NONE
        }

    fun http(level: HttpLogLevel, severity: Severity, render: (HttpLogLevel) -> String) {
        val full = attempt { render(HttpLogLevel.BODY) } ?: return
        attempt { local?.log(severity, full, "HTTP") }
        if (level != HttpLogLevel.NONE && console.enabled) {
            attempt {
                val visible = if (level == HttpLogLevel.BODY) full else render(level)
                printConsole(severity, "HTTP", visible)
            }
        }
    }

    private fun printConsole(severity: Severity, tag: String, message: String) {
        // Budget at most three bytes per UTF-16 code unit including modified UTF-8 on Android.
        if (message.length <= 1024) {
            consoleWriter.log(severity, message, tag)
            return
        }
        val id = kotlin.uuid.Uuid.random().toString().take(8)
        var offset = 0
        var part = 1
        while (offset < message.length) {
            var end = minOf(offset + 1024, message.length)
            if (end < message.length && message[end].isLowSurrogate()) end--
            consoleWriter.log(severity, "[$id/${part++}] ${message.substring(offset, end)}", tag)
            offset = end
        }
    }
}
