package com.seraphim.shared.network.cache

import com.seraphim.shared.network.NetworkError
import com.seraphim.shared.network.NetworkResult
import com.seraphim.shared.network.Response
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class CacheExecutor(
    private val store: CacheStore,
    private val now: () -> Long,
    private val onIssue: (Exception) -> Unit,
) {
    private val lock = Mutex()
    private val pending = mutableMapOf<String, CompletableDeferred<NetworkResult<Response>>>()
    private var generation = 0L

    // Never let a response in flight repopulate data that was explicitly invalidated.
    private suspend fun invalidate(action: suspend () -> Unit) = lock.withLock {
        generation++
        action()
    }

    suspend fun invalidate(builder: HttpRequestBuilder, scope: String) = invalidate {
        store.remove(
            builder.cacheKey(
                scope,
                builder.attributes.getOrNull(CacheOptions)?.schemaVersion ?: 1,
            ),
        )
    }

    suspend fun clearScope(scope: String) = invalidate { store.clearScope(scope) }
    suspend fun clearTag(scope: String, tag: String) = invalidate { store.clearTag(scope, tag) }

    suspend fun <T> execute(
        request: HttpRequestBuilder,
        config: CacheConfig,
        scope: String,
        decode: (String) -> NetworkResult<T>,
        onStale: (suspend (NetworkResult.Success<T>) -> Unit)?,
        fetch: suspend () -> NetworkResult<Response>,
    ): NetworkResult<T> {
        val mode = if (config.forceRefresh) CachePolicy.Refresh else config.policy
        val miss = NetworkResult.Failure(NetworkError.CacheMiss)
        if (!request.canCache(scope)) {
            if (mode == CachePolicy.CacheOnly) return miss
            return when (val result = fetch()) {
                is NetworkResult.Success -> decode(result.data.body)
                is NetworkResult.Failure -> result
            }
        }

        val key = request.cacheKey(scope, config.schemaVersion)
        val version = lock.withLock { generation }
        var entry = safe { store.get(key) }
        val cached = entry?.let { decode(it.payload) as? NetworkResult.Success<T> }
        if (entry != null && cached == null) {
            safe { store.remove(key) }
            entry = null
        }
        val expires =
            entry?.let { minOf(it.expiresAt, it.updatedAt + config.ttl.inWholeMilliseconds) } ?: 0L

        fun usable() = entry != null &&
                now() < minOf(entry.staleUntil, expires + config.maxStale.inWholeMilliseconds)

        val validate = request.requiresValidation()
        val fresh = cached != null && now() < expires && !validate
        if (mode == CachePolicy.CacheOnly) return if (fresh) cached else miss
        if (mode == CachePolicy.CacheFirst && fresh) return cached
        if (mode == CachePolicy.CacheFirst && cached != null && usable() && !validate) {
            onStale?.invoke(cached)
        }

        entry?.etag?.let { request.headers.append(HttpHeaders.IfNoneMatch, it) }
        return sharedFetch("$version:$key:${entry?.etag.orEmpty()}", fetch) { result, owner ->
            when (result) {
                is NetworkResult.Failure -> {
                    val error = result.error
                    if (owner &&
                        error is NetworkError.Http &&
                        error.status in listOf(401, 403, 404, 410)
                    ) {
                        update(version, key, null)
                    }
                    val transient =
                        error is NetworkError.Timeout ||
                                error is NetworkError.Connection ||
                                (error is NetworkError.Http && error.status in 500..599)
                    if (mode == CachePolicy.NetworkFirst &&
                        transient &&
                        cached != null &&
                        usable() &&
                        !validate
                    ) {
                        cached
                    } else {
                        result
                    }
                }

                is NetworkResult.Success -> {
                    val response = result.data
                    val decoded = if (response.status == 304 &&
                        cached != null
                    ) {
                        cached
                    } else {
                        decode(response.body)
                    }
                    if (owner && decoded is NetworkResult.Success) {
                        val next = response.toEntry(request, config, key, scope, entry, now())
                        update(version, key, next)
                    }
                    decoded
                }
            }
        }
    }

    private suspend fun update(version: Long, key: String, next: CacheEntry?) {
        safe {
            lock.withLock {
                if (version == generation) {
                    if (next != null) store.put(next) else store.remove(key)
                }
            }
        }
    }

    private suspend fun <T> safe(action: suspend () -> T): T? = try {
        action()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onIssue(e)
        null
    }

    private suspend fun <T> sharedFetch(
        key: String,
        fetch: suspend () -> NetworkResult<Response>,
        consume: suspend (NetworkResult<Response>, Boolean) -> T,
    ): T {
        val mine = CompletableDeferred<NetworkResult<Response>>()
        // A cancelled owner relinquishes the request. Only still-active waiters can retry.
        while (true) {
            val active = lock.withLock {
                pending[key]?.takeUnless { it.isCancelled } ?: mine.also { pending[key] = it }
            }
            if (active === mine) break
            val response = try {
                active.await()
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive()
                if (!active.isCancelled) throw e
                continue
            }
            return consume(response, false)
        }
        try {
            val result = fetch()
            return consume(result, true).also { mine.complete(result) }
        } catch (e: Throwable) {
            mine.completeExceptionally(e)
            throw e
        } finally {
            withContext(NonCancellable) {
                lock.withLock { if (pending[key] === mine) pending.remove(key) }
            }
        }
    }
}
