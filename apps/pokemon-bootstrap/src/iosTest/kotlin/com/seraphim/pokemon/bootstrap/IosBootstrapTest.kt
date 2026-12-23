package com.seraphim.pokemon.bootstrap

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class IosBootstrapTest {
    @Test
    fun swiftEntryResolvesItsDependenciesInIsolatedContainers() = runTest {
        val cached = PokemonApp()
        val plain = PokemonApp("https://example.org", false)
        try {
            // Validation runs after Koin resolves the catalog. No external requests.
            assertEquals("invalid_page", cached.loadPokemon(-1, 1, false).error)
            assertEquals("invalid_page", plain.loadPokemon(-1, 1, false).error)
        } finally {
            cached.close()
            plain.close()
        }
    }
}
