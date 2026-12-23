package com.seraphim.pokemon.bootstrap

import com.seraphim.shared.network.NetworkClient
import com.seraphim.shared.network.cache.CacheStore
import com.seraphim.shared.network.cache.MemoryCacheStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication

class BootstrapTest {
    @Test
    fun optionalCacheAndCallersShareOneClientPerApp() = runTest {
        for (enabled in listOf(true, false)) {
            val urls = mutableListOf<String>()
            val http = HttpClient(
                MockEngine { request ->
                    urls.add(request.url.toString())
                    respond("""{"results":[{"name":"sample","url":"unused"}],"count":12}""")
                },
            )
            val store = if (enabled) MemoryCacheStore() else null
            val app = koinApplication {
                modules(networkModule("https://example.org", store?.let { { it } }) { http })
            }
            try {
                val koin = app.koin
                assertSame(koin.get<NetworkClient>(), koin.get<NetworkClient>())
                if (!enabled) assertNull(koin.getOrNull<CacheStore>())
                val catalog = koin.get<PokemonCatalog>()
                repeat(2) {
                    assertEquals(listOf("sample"), catalog.list(0, 10, false).names)
                }
                assertEquals(if (enabled) 1 else 2, urls.size)
                assertEquals("https://example.org/api/v2/pokemon?offset=0&limit=10", urls.first())
                catalog.list(0, 10, true)
                assertEquals(if (enabled) 2 else 3, urls.size)
            } finally {
                app.close()
            }
            assertFalse(http.coroutineContext[Job]!!.isActive)
        }
    }
}
