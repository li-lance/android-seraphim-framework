@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class, kotlin.js.ExperimentalJsExport::class)

package com.seraphim.pokemon.bootstrap

import com.seraphim.shared.logging.initializeWebLogging
import com.seraphim.shared.network.cache.IndexedDbCacheStore
import kotlin.js.JsExport
import kotlin.js.JsString
import kotlin.js.Promise
import kotlin.js.toJsString
import kotlin.js.unsafeCast
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.promise
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication

private class WebApp(baseUrl: String, cacheEnabled: Boolean) {
    val scope = MainScope()
    val app = koinApplication {
        val store = if (cacheEnabled) {
            { IndexedDbCacheStore() }
        } else {
            null
        }
        modules(networkModule(baseUrl, store))
    }
}

private var current: WebApp? = null

@JsExport
fun startPokemon(baseUrl: String, cacheEnabled: Boolean) {
    closePokemon()
    initializeWebLogging()
    current = WebApp(baseUrl.ifBlank { DEFAULT_ORIGIN }, cacheEnabled)
}

@JsExport
fun loadPokemon(offset: Int, limit: Int, refresh: Boolean): Promise<JsString> {
    val runtime = checkNotNull(current) { "Call startPokemon first" }
    return runtime.scope.promise {
        val page = runtime.app.koin.get<PokemonCatalog>().list(offset, limit, refresh)
        Json.encodeToString(page).toJsString()
    }.unsafeCast<Promise<JsString>>()
}

@JsExport
fun closePokemon() {
    current?.let {
        it.scope.cancel()
        it.app.close()
    }
    current = null
}
