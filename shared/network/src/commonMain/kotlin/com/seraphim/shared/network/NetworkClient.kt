package com.seraphim.shared.network

import com.seraphim.shared.network.cache.CacheExecutor
import com.seraphim.shared.network.cache.CacheOptions
import com.seraphim.shared.network.cache.CachePolicy
import com.seraphim.shared.network.cache.CacheStore
import com.seraphim.shared.network.serializable.json
import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.takeFrom
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.IOException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

internal data class Response(val status: Int, val headers: Headers, val body: String)

class NetworkClient(
    private val httpClient: HttpClient,
    private val baseUrl: String,
    cacheStore: CacheStore? = null,
    private val scope: () -> String = { "" },
    private val language: () -> String? = { null },
    now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val codec: Json = json,
    private val onCacheIssue: (Exception) -> Unit = {},
) {
    private val cache = cacheStore?.let { CacheExecutor(it, now, onCacheIssue) }

    suspend inline fun <reified T> get(
        path: String,
        noinline configure: HttpRequestBuilder.() -> Unit = {},
    ): NetworkResult<T> = request(HttpMethod.Get, path, serializer<T>(), configure)

    inline fun <reified T> getFlow(
        path: String,
        noinline configure: HttpRequestBuilder.() -> Unit = {},
    ): Flow<NetworkResult<T>> = flow {
        val final = request(HttpMethod.Get, path, serializer<T>(), configure) { emit(it) }
        emit(final)
    }

    suspend inline fun <reified T> request(
        method: HttpMethod,
        path: String,
        noinline configure: HttpRequestBuilder.() -> Unit = {},
    ): NetworkResult<T> = request(method, path, serializer<T>(), configure)

    @PublishedApi
    internal suspend fun <T> request(
        method: HttpMethod,
        path: String,
        serializer: KSerializer<T>,
        configure: HttpRequestBuilder.() -> Unit,
        onStale: (suspend (NetworkResult.Success<T>) -> Unit)? = null,
    ): NetworkResult<T> {
        val builder = buildRequest(path, configure).apply {
            this.method = method
            expectSuccess = false
        }
        val options = builder.attributes.getOrNull(CacheOptions)
        fun decode(body: String): NetworkResult<T> = try {
            val text = if (body.isBlank() && serializer == serializer<Unit>()) "{}" else body
            NetworkResult.Success(codec.decodeFromString(serializer, text))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            builder.attributes.getOrNull(traceKey)?.failure("DECODE", e)
            NetworkResult.Failure(NetworkError.Serialization(e))
        }

        if (method == HttpMethod.Get && options != null && options.policy != CachePolicy.Disabled) {
            if (cache != null) {
                return cache.execute(builder, options, scope(), ::decode, onStale) {
                    fetch(builder)
                }
            }
            onCacheIssue(IllegalStateException("GET cache requested without a CacheStore"))
            if (options.policy == CachePolicy.CacheOnly) {
                return NetworkResult.Failure(NetworkError.CacheMiss)
            }
        }

        return when (val result = fetch(builder)) {
            is NetworkResult.Failure -> result
            is NetworkResult.Success -> decode(result.data.body)
        }
    }

    private fun buildRequest(path: String, configure: HttpRequestBuilder.() -> Unit) =
        HttpRequestBuilder().apply {
            url.takeFrom(baseUrl)
            url.takeFrom(path)
            language()?.let { headers.append(HttpHeaders.AcceptLanguage, it) }
            configure()
        }

    suspend fun invalidate(path: String, configure: HttpRequestBuilder.() -> Unit = {}) {
        cache?.invalidate(buildRequest(path, configure), scope())
    }

    suspend fun clearTag(tag: String) {
        cache?.clearTag(scope(), tag)
    }

    suspend fun clearScope(value: String = scope()) {
        cache?.clearScope(value)
    }

    private suspend fun fetch(builder: HttpRequestBuilder): NetworkResult<Response> = try {
        val response = httpClient.request(builder)
        // Ktor copies request attributes. Keep just the trace for decoding outside its pipeline.
        response.call.attributes.getOrNull(traceKey)?.let { builder.attributes.put(traceKey, it) }
        val status = response.status.value
        val body = response.bodyAsText()
        if (status in 200..299 || status == 304 && HttpHeaders.IfNoneMatch in builder.headers) {
            NetworkResult.Success(Response(status, response.headers, body))
        } else {
            NetworkResult.Failure(NetworkError.Http(status, body))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        NetworkResult.Failure(
            when (e) {
                is HttpRequestTimeoutException,
                is ConnectTimeoutException,
                is SocketTimeoutException,
                    -> NetworkError.Timeout(e)

                is IOException -> NetworkError.Connection(e)
                else -> NetworkError.Unexpected(e)
            },
        )
    }
}
