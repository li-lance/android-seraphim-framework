package com.seraphim.shared.network.cache

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json

/** Resolve writes on transaction commit, not on IDBRequest success. */
class IndexedDbCacheStore(private val name: String = "seraphim-network-cache") : CacheStore {
    override suspend fun get(key: String): CacheEntry? =
        transact("get", key)?.let { Json.decodeFromString<CacheEntry>(it) }

    override suspend fun put(entry: CacheEntry) {
        transact("put", Json.encodeToString(entry))
    }

    override suspend fun remove(key: String) {
        transact("remove", key)
    }

    override suspend fun clearScope(scope: String) {
        transact("scope", scope)
    }

    override suspend fun clearTag(scope: String, tag: String) {
        transact("tag", scope, tag)
    }

    private suspend fun transact(operation: String, value: String, tag: String = ""): String? =
        suspendCancellableCoroutine { continuation ->
            transaction(
                name,
                operation,
                value,
                tag,
                { if (continuation.isActive) continuation.resume(it) },
                {
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            IllegalStateException(it),
                        )
                    }
                },
            )
        }
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun transaction(
    name: String,
    operation: String,
    value: String,
    tag: String,
    success: (String?) -> Unit,
    failure: (String) -> Unit,
): Unit = js(
    """
    {
        try {
            const open = indexedDB.open(name, 1);
            open.onerror = () => failure(String(open.error));
            open.onblocked = () => failure("IndexedDB blocked");
            open.onupgradeneeded = () => {
                const store = open.result.createObjectStore("entries", {keyPath: "key"});
                store.createIndex("scope", "scope");
                store.createIndex("updatedAt", "updatedAt");
            };
            open.onsuccess = () => {
                const db = open.result;
                try {
                    const tx = db.transaction("entries", operation === "get" ? "readonly" : "readwrite");
                    const store = tx.objectStore("entries");
                    let result = null;
                    tx.oncomplete = () => success(result);
                    tx.onabort = () => failure(String(tx.error));
                    if (operation === "get") {
                        const req = store.get(value);
                        req.onsuccess = () => {
                            if (req.result) result = JSON.stringify(req.result);
                        };
                    } else if (operation === "put") {
                        store.put(JSON.parse(value));
                        const count = store.count();
                        count.onsuccess = () => {
                            let excess = count.result - 512;
                            if (excess <= 0) return;
                            const req = store.index("updatedAt").openCursor();
                            req.onsuccess = () => {
                                const cursor = req.result;
                                if (cursor && excess-- > 0) {
                                    cursor.delete();
                                    cursor.continue();
                                }
                            };
                        };
                    } else if (operation === "remove") {
                        store.delete(value);
                    } else {
                        const req = store.index("scope").openCursor(IDBKeyRange.only(value));
                        req.onsuccess = () => {
                            const cursor = req.result;
                            if (!cursor) return;
                            if (operation === "scope" || cursor.value.tag === tag) cursor.delete();
                            cursor.continue();
                        };
                    }
                } catch (error) {
                    failure(String(error));
                } finally {
                    db.close();
                }
            };
        } catch (error) {
            failure(String(error));
        }
    }
    """,
)
