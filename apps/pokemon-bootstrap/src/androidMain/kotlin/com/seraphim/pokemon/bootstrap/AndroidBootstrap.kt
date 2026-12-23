package com.seraphim.pokemon.bootstrap

import android.app.Application
import com.seraphim.shared.database.AndroidDatabaseFactory
import com.seraphim.shared.network.cache.RoomCacheStore
import org.koin.core.module.Module

fun pokemonNetworkModule(
    application: Application,
    baseUrl: String = DEFAULT_ORIGIN,
    cacheEnabled: Boolean = true,
): Module = networkModule(
    baseUrl,
    if (cacheEnabled) {
        { RoomCacheStore.open(AndroidDatabaseFactory(application)) }
    } else {
        null
    },
)
