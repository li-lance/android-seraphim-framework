@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.seraphim.shared.logging

import kotlin.coroutines.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest

class WebLoggingTest {
    @Test
    fun indexedDbReceivesVerboseWithConsoleDisabled() = runTest {
        initializeWebLogging()
        val marker = Uuid.random().toString()
        SeraphimLog.withTag("Test").v { marker }
        val saved = suspendCancellableCoroutine<String?> { continuation ->
            lastEntry { continuation.resume(it) }
        }
        assertEquals(marker, saved)
    }
}

private fun lastEntry(done: (String?) -> Unit): Unit = js(
    """
    {
        const open = indexedDB.open("seraphim-logs");
        open.onsuccess = () => {
            const db = open.result;
            const read = db.transaction("records").objectStore("records").openCursor(null, "prev");
            read.onsuccess = () => done(read.result?.value.message ?? null);
            read.onerror = () => done(null);
            db.close();
        };
        open.onerror = () => done(null);
    }
    """,
)
