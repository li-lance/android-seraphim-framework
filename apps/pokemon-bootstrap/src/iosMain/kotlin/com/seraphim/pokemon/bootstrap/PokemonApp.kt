package com.seraphim.pokemon.bootstrap

import com.seraphim.shared.database.NativeDatabaseFactory
import com.seraphim.shared.logging.initializeIosLogging
import com.seraphim.shared.network.cache.NetworkCacheDatabase
import com.seraphim.shared.network.cache.RoomCacheStore
import org.koin.dsl.koinApplication

private fun iosStore() = RoomCacheStore.open(
    NativeDatabaseFactory.forDatabase<NetworkCacheDatabase>(),
)

/** Swift owns this app and its isolated Koin container. */
class PokemonApp(baseUrl: String, cacheEnabled: Boolean) {
    constructor() : this(DEFAULT_ORIGIN, true)

    init {
        initializeIosLogging()
    }

    private val app = koinApplication {
        modules(networkModule(baseUrl, if (cacheEnabled) ::iosStore else null))
    }

    @Throws(Exception::class)
    suspend fun loadPokemon(offset: Int, limit: Int, refresh: Boolean): PokemonPage =
        app.koin.get<PokemonCatalog>().list(offset, limit, refresh)

    fun close() = app.close()
}
