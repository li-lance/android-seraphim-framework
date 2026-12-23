@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.seraphim.pokemon.bootstrap

import kotlin.js.JsString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.await
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class WebBootstrapTest {
    @Test
    fun reopeningTheAppReusesOnlyOptedInResponses() = runTest {
        val restore = stubFetch()
        suspend fun firstName(refresh: Boolean = false): String {
            val response = loadPokemon(0, 1, refresh).await<JsString>().toString()
            return Json.decodeFromString<PokemonPage>(response).names.single()
        }
        try {
            startPokemon("https://example.org", true)
            assertEquals("item-1", firstName(refresh = true))
            closePokemon()
            startPokemon("https://example.org", true)
            assertEquals("item-1", firstName())
            startPokemon("https://example.org", false)
            assertEquals("item-2", firstName())
            assertEquals("item-3", firstName())
        } finally {
            closePokemon()
            restore()
        }
    }
}

private fun stubFetch(): () -> Unit = js(
    """
    (() => {
        const original = globalThis.fetch;
        let calls = 0;
        globalThis.fetch = async () => new Response(
            JSON.stringify({results: [{name: "item-" + (++calls)}]}),
            { headers: {"Content-Type":"application/json"} }
        );
        return () => { globalThis.fetch = original; };
    })()
    """,
)
