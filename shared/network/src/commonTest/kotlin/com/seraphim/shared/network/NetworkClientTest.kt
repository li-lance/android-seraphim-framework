package com.seraphim.shared.network

import com.seraphim.shared.network.cache.CacheEntry
import com.seraphim.shared.network.cache.CachePolicy
import com.seraphim.shared.network.cache.CacheStore
import com.seraphim.shared.network.cache.cache
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class NetworkClientTest {
    private val entries = mutableMapOf<String, CacheEntry>()
    private var reads = 0
    private var calls = 0
    private var now = 0L
    private var user = "alice"
    private var status = HttpStatusCode.OK
    private var headers = Headers.Empty
    private var body: String? = null
    private var offline = false
    private var gate: CompletableDeferred<Unit>? = null
    private var requestTag: String? = null
    private var writes = 0
    private var brokenStorage = false
    private val store = object : CacheStore {
        override suspend fun get(key: String): CacheEntry? {
            reads++
            if (brokenStorage) error("Storage unavailable")
            return entries[key]
        }

        override suspend fun put(entry: CacheEntry) {
            writes++
            if (brokenStorage) error("Storage full")
            entries[entry.key] = entry
        }

        override suspend fun remove(key: String) {
            entries.remove(key)
        }

        override suspend fun clearScope(scope: String) = Unit
        override suspend fun clearTag(scope: String, tag: String) = Unit
    }
    private val http = HttpClient(
        MockEngine {
            calls++
            requestTag = it.headers[HttpHeaders.IfNoneMatch]
            gate?.await()
            if (offline) throw IOException("offline")
            respond(body ?: calls.toString(), status, headers)
        },
    )
    private val api =
        NetworkClient(http, "https://example.org/", store, scope = { user }, now = { now })

    private suspend fun load(mode: CachePolicy = CachePolicy.CacheFirst, refresh: Boolean = false) =
        api.get<Int>("/list") {
            cache {
                policy = mode
                ttl = 10.seconds
                maxStale = 5.seconds
                forceRefresh = refresh
            }
        }

    @Test
    fun disabledNeverTouchesStorage() = runTest {
        assertEquals(NetworkResult.Success(1), api.get<Int>("/list"))
        assertEquals(NetworkResult.Success(2), load(CachePolicy.Disabled))
        assertEquals(0, reads)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun cacheFirstExpiresAndCanBeRefreshed() = runTest {
        assertEquals(NetworkResult.Success(1), load())
        assertEquals(NetworkResult.Success(1), load())
        assertEquals(NetworkResult.Success(2), load(refresh = true))
        assertEquals(NetworkResult.Success(2), load(CachePolicy.CacheOnly))
        now = 10_000
        assertEquals(NetworkResult.Failure(NetworkError.CacheMiss), load(CachePolicy.CacheOnly))
        assertEquals(NetworkResult.Success(3), load())
        assertEquals(NetworkResult.Success(4), load(CachePolicy.Refresh))
    }

    @Test
    fun separateUsersLanguagesAndPages() = runTest {
        suspend fun page(index: Int, lang: String) = api.get<Int>("/items") {
            cache {}
            parameter("page", index)
            header(HttpHeaders.AcceptLanguage, lang)
        }
        page(1, "en")
        page(1, "zh")
        page(2, "zh")
        user = "bob"
        page(1, "zh")
        user = "alice"
        assertEquals(NetworkResult.Success(2), page(1, "zh"))
        assertEquals(4, calls)
    }

    @Test
    fun networkFirstFallsBackOnlyForTransientErrorsWithinLimit() = runTest {
        load()
        now = 11_000
        offline = true
        assertEquals(NetworkResult.Success(1), load(CachePolicy.NetworkFirst))
        now = 15_000
        assertIs<NetworkResult.Failure>(load(CachePolicy.NetworkFirst))
        offline = false
        load()
        status = HttpStatusCode.Unauthorized
        assertIs<NetworkResult.Failure>(load(CachePolicy.NetworkFirst))
        assertTrue(entries.isEmpty())
    }

    @Test
    fun invalidBodiesAndNoStoreAreNeverPersisted() = runTest {
        body = "oops"
        assertIs<NetworkResult.Failure>(load())
        assertTrue(entries.isEmpty())
        body = "42"
        headers = headersOf(HttpHeaders.CacheControl, "no-store")
        load()
        load()
        assertEquals(3, calls)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun revalidatesETagAndRespectsServerFreshness() = runTest {
        headers =
            headersOf(
                HttpHeaders.ETag to listOf("\"abc\""),
                HttpHeaders.CacheControl to listOf("max-age=1"),
            )
        load()
        now = 1_001
        status = HttpStatusCode.NotModified
        body = ""
        assertEquals(NetworkResult.Success(1), load())
        assertEquals("\"abc\"", requestTag)
        assertEquals(NetworkResult.Success(1), load())
        assertEquals(2, calls)
    }

    @Test
    fun duplicateRequestsShareOneFetch() = runTest {
        gate = CompletableDeferred()
        val requests = List(4) { async { load() } }
        testScheduler.runCurrent()
        gate!!.complete(Unit)
        assertEquals(List(4) { NetworkResult.Success(1) }, requests.awaitAll())
        assertEquals(1, calls)
    }

    @Test
    fun flowCanShowCachedDataBeforeRefreshing() = runTest {
        load()
        now = 11_000
        val values = api.getFlow<Int>("/list") {
            cache {
                ttl = 10.seconds
                maxStale = 5.seconds
            }
        }.toList()
        assertEquals(listOf(NetworkResult.Success(1), NetworkResult.Success(2)), values)
    }

    @Test
    fun noStoreInstalledDegradesToNetworkExceptCacheOnly() = runTest {
        val uncached = NetworkClient(http, "https://example.org/")
        repeat(2) { uncached.get<Int>("/list") { cache {} } }
        val miss = uncached.get<Int>("/list") { cache { policy = CachePolicy.CacheOnly } }
        assertEquals(NetworkResult.Failure(NetworkError.CacheMiss), miss)
        assertEquals(2, calls)
    }

    @Test
    fun mutationsAndUnscopedCredentialsBypassTheCache() = runTest {
        repeat(2) {
            api.request<Int>(HttpMethod.Post, "/list") { cache {} }
            NetworkClient(http, "https://example.org", store).get<Int>("/list") {
                header(HttpHeaders.Authorization, "Bearer token")
                cache {}
            }
        }
        assertEquals(4, calls)
        assertEquals(0, reads)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun aBrokenStoreDoesNotLoseASuccessfulResponse() = runTest {
        brokenStorage = true
        assertEquals(NetworkResult.Success(1), load())
        assertEquals(NetworkResult.Failure(NetworkError.CacheMiss), load(CachePolicy.CacheOnly))
        assertEquals(1, calls)
    }

    @Test
    fun invalidationSurvivesLateNetworkResponses() = runTest {
        gate = CompletableDeferred()
        val request = async { load() }
        testScheduler.runCurrent()
        api.clearScope()
        gate!!.complete(Unit)
        request.await()
        assertTrue(entries.isEmpty())
        load()
        api.invalidate("/list")
        assertTrue(entries.isEmpty())
    }

    @Test
    fun cacheControlNoCacheOnTheRequestForcesValidation() = runTest {
        load()
        val result = api.get<Int>("/list") {
            header(HttpHeaders.CacheControl, "no-cache")
            cache { }
        }
        assertEquals(NetworkResult.Success(2), result)
        assertEquals(NetworkResult.Success(2), load())
    }

    @Test
    fun corruptedCacheIsRemovedAndRepaired() = runTest {
        load()
        val record = entries.values.single()
        entries[record.key] = record.copy(payload = "not-an-integer")
        assertEquals(NetworkResult.Success(2), load())
        assertEquals("2", entries[record.key]?.payload)
    }

    @Test
    fun mustRevalidatePreventsOfflineFallbackAfterExpiry() = runTest {
        headers = headersOf(HttpHeaders.CacheControl, "max-age=1, must-revalidate")
        load()
        now = 1_200
        offline = true
        assertIs<NetworkResult.Failure>(load(CachePolicy.NetworkFirst))
    }

    @Test
    fun identicalInflightRequestsPersistOnlyOnce() = runTest {
        gate = CompletableDeferred()
        val first = async { load() }
        val second = async { load() }
        testScheduler.runCurrent()
        gate!!.complete(Unit)
        awaitAll(first, second)
        assertEquals(1, writes)
    }

    @Test
    fun cancellingOneScreenDoesNotCancelAnotherWaitingForTheSameGet() = runTest {
        gate = CompletableDeferred()
        val first = async { load() }
        val second = async { load() }
        testScheduler.runCurrent()
        first.cancelAndJoin()
        gate!!.complete(Unit)
        assertIs<NetworkResult.Success<Int>>(second.await())
    }

    @Test
    fun aSuccessfulEmptyResponseAcceptsUnit() = runTest {
        status = HttpStatusCode.NoContent
        body = ""
        assertEquals(NetworkResult.Success(Unit), api.request<Unit>(HttpMethod.Delete, "/list"))
    }

    @Test
    fun differentAutomaticLanguagesUseDifferentCacheKeys() = runTest {
        var language = "en"
        val local = NetworkClient(http, "https://example.org", store, language = { language })
        local.get<Int>("/localized") { cache {} }
        language = "zh"
        assertEquals(NetworkResult.Success(2), local.get<Int>("/localized") { cache {} })
        local.invalidate("/localized")
        assertEquals(1, entries.size)
    }
}
