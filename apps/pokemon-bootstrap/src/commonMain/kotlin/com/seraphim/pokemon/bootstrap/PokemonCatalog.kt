package com.seraphim.pokemon.bootstrap

import com.seraphim.shared.network.NetworkClient
import com.seraphim.shared.network.NetworkError
import com.seraphim.shared.network.NetworkResult
import com.seraphim.shared.network.cache.cache
import io.ktor.client.request.parameter
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.Serializable

@Serializable
private data class PokemonListDto(val results: List<Item>) {
    @Serializable
    data class Item(val name: String)
}

@Serializable
data class PokemonPage(val names: List<String>, val error: String? = null)

class PokemonCatalog internal constructor(private val network: NetworkClient) {
    suspend fun list(offset: Int, limit: Int, refresh: Boolean): PokemonPage {
        if (offset < 0 || limit <= 0) return PokemonPage(emptyList(), "invalid_page")
        val result = network.get<PokemonListDto>("/api/v2/pokemon") {
            parameter("offset", offset)
            parameter("limit", limit)
            cache {
                tag = "pokemon-list"
                ttl = 30.minutes
                forceRefresh = refresh
            }
        }
        return when (result) {
            is NetworkResult.Success -> PokemonPage(result.data.results.map { it.name })
            is NetworkResult.Failure -> PokemonPage(emptyList(), result.error.code())
        }
    }
}

private fun NetworkError.code(): String = when (this) {
    NetworkError.CacheMiss -> "cache_miss"
    is NetworkError.Connection -> "connection"
    is NetworkError.Timeout -> "timeout"
    is NetworkError.Http -> "http_$status"
    is NetworkError.Serialization -> "invalid_response"
    is NetworkError.Unexpected -> "unexpected"
}
