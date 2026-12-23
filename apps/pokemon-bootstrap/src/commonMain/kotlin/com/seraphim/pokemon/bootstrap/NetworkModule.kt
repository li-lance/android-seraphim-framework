package com.seraphim.pokemon.bootstrap

import com.seraphim.shared.logging.SeraphimLog
import com.seraphim.shared.network.NetworkClient
import com.seraphim.shared.network.cache.CacheStore
import com.seraphim.shared.network.createHttpClient
import io.ktor.client.HttpClient
import org.koin.dsl.module
import org.koin.dsl.onClose

internal const val DEFAULT_ORIGIN = "https://pokeapi.co"

internal fun networkModule(
    baseUrl: String,
    store: (() -> CacheStore)?,
    client: () -> HttpClient = { createHttpClient() },
) = module {
    single { client() } onClose { it?.close() }
    if (store != null) {
        single<CacheStore> { store() } onClose { (it as? AutoCloseable)?.close() }
    }
    single {
        NetworkClient(
            httpClient = get(),
            baseUrl = baseUrl,
            cacheStore = getOrNull(),
            onCacheIssue = { error ->
                if (store != null) {
                    SeraphimLog.withTag("NetworkCache").w(error) { "Pokémon GET cache unavailable" }
                }
            },
        )
    }
    single { PokemonCatalog(get()) }
}
