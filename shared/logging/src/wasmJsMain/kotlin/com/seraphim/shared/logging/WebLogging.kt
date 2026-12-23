@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.seraphim.shared.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import kotlin.js.JsString
import kotlin.js.toJsString

private object BrowserLogWriter : LogWriter() {
    private val append = openLogStore()
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        append(severity.name.toJsString(), tag.toJsString(), message.toJsString())
    }
}

fun initializeWebLogging(debug: Boolean = false) {
    SeraphimLog.initialize(BrowserLogWriter, debug)
}

// Reuse the connection and serialize writes in IndexedDB's transaction queue.
private fun openLogStore(): (JsString, JsString, JsString) -> Unit = js(
    """
    (() => {
        let connection;
        return (level, tag, message) => {
            const timestamp = Date.now();
            if (!connection) {
                connection = new Promise((resolve, reject) => {
                    const open = indexedDB.open("seraphim-logs", 1);
                    open.onupgradeneeded = () => open.result.createObjectStore("records", {autoIncrement:true});
                    open.onsuccess = () => resolve(open.result);
                    open.onerror = () => reject(open.error);
                });
            }
            connection.then(db => {
                const tx = db.transaction("records", "readwrite");
                const store = tx.objectStore("records");
                const write = store.add({timestamp, level, tag, message});
                write.onsuccess = () => {
                    if (write.result > 5000) store.delete(write.result - 5000);
                };
                tx.onabort = () => console.error("Seraphim log transaction failed");
            }).catch(() => {
                connection = null;
                console.error("Seraphim log storage unavailable");
            });
        };
    })()
    """,
)
