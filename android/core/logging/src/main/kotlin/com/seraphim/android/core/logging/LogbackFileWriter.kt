package com.seraphim.android.core.logging

import android.content.Context
import android.content.pm.ApplicationInfo
import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.encoder.EncoderBase
import ch.qos.logback.core.rolling.RollingFileAppender
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy
import ch.qos.logback.core.status.Status
import ch.qos.logback.core.util.FileSize
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import com.seraphim.shared.logging.SeraphimLog
import java.io.File
import java.io.Writer
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.SecretKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Install once from Application.onCreate, before constructing network clients. */
fun Context.initializeLogging(): LogbackFileWriter {
    val debug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val process = android.app.Application.getProcessName().substringAfter(':', "main")
    val writer =
        LogbackFileWriter(File(noBackupFilesDir, "logs/$process"), if (debug) null else ::logKey)
    SeraphimLog.initialize(writer, debug)
    return writer
}

/** One ordered IO consumer. Backpressure on saturation instead of dropping low-priority records. */
class LogbackFileWriter internal constructor(
    private val directory: File,
    keyProvider: (() -> SecretKey)? = null,
) : LogWriter() {
    private val key by lazy { keyProvider?.invoke() }
    private val session = UUID.randomUUID().toString()
    private val errors = AtomicLong()
    val failedWrites get() = errors.get()

    @Volatile
    var lastError: String? = null
        private set
    private val context = LoggerContext()
    private val logger by lazy { createLogger() }
    private var sequence = 0L
    private val queue = Channel<() -> Unit>(256)
    private val worker = CoroutineScope(Dispatchers.IO).launch {
        try {
            for (task in queue) {
                try {
                    task()
                } catch (error: Exception) {
                    lastError = error.toString()
                    errors.incrementAndGet()
                }
            }
        } finally {
            context.stop()
        }
    }

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val timestamp = System.currentTimeMillis()
        val result = queue.trySendBlocking {
            val record = buildJsonObject {
                put("timestamp", timestamp)
                put("session", session)
                put("sequence", ++sequence)
                put("level", severity.name)
                put("tag", tag)
                put("message", message)
                throwable?.let { put("exception", it.stackTraceToString()) }
            }.toString()
            val line = key?.let { encryptLine(record, it) } ?: record
            when (severity) {
                Severity.Verbose -> logger.trace(line)
                Severity.Debug -> logger.debug(line)
                Severity.Info -> logger.info(line)
                Severity.Warn -> logger.warn(line)
                Severity.Error, Severity.Assert -> logger.error(line)
            }
        }
        if (result.isFailure) errors.incrementAndGet()
    }

    /** Writes decrypted JSONL to a caller-owned destination after all earlier records. */
    suspend fun exportTo(destination: Writer) {
        val done = CompletableDeferred<Unit>()
        queue.send {
            try {
                val files = directory.listFiles().orEmpty().filter { it.extension == "log" }
                for (file in files.sortedBy { it.lastModified() }) {
                    file.forEachLine { line ->
                        val encrypted = line.startsWith("v1.")
                        val record = if (encrypted) decryptLine(line, key ?: logKey()) else line
                        destination.appendLine(record)
                    }
                }
                destination.flush()
                done.complete(Unit)
            } catch (error: Exception) {
                done.completeExceptionally(error)
            }
        }
        done.await()
    }

    suspend fun close() {
        queue.close()
        worker.join()
    }

    private fun createLogger(): Logger {
        check(directory.isDirectory || directory.mkdirs())
        context.statusManager.add {
            if (it.level == Status.ERROR) {
                lastError = "${it.message} ${it.throwable}"
                errors.incrementAndGet()
            }
        }
        context.start()
        val output = RollingFileAppender<ILoggingEvent>().apply {
            context = this@LogbackFileWriter.context
            name = "Seraphim"
            file = File(directory, "current.log").path
            encoder = object : EncoderBase<ILoggingEvent>() {
                override fun headerBytes(): ByteArray? = null
                override fun footerBytes(): ByteArray? = null
                override fun encode(event: ILoggingEvent) =
                    (event.message + "\n").encodeToByteArray()
            }.also {
                it.context = context
                it.start()
            }
        }
        val policy = SizeAndTimeBasedRollingPolicy<ILoggingEvent>().apply {
            context = this@LogbackFileWriter.context
            setParent(output)
            fileNamePattern = File(directory, "history-%d{yyyy-MM-dd}.%i.log").path
            setMaxFileSize(FileSize.valueOf("10MB"))
            maxHistory = 7
            setTotalSizeCap(FileSize.valueOf("100MB"))
            isCleanHistoryOnStart = true
            start()
        }
        output.rollingPolicy = policy
        output.start()
        check(output.isStarted)
        return context.getLogger("seraphim.file").apply {
            level = Level.TRACE
            isAdditive = false
            addAppender(output)
        }
    }
}
