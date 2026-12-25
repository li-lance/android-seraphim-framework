package com.seraphim.android.pokemon

import android.content.res.Resources
import com.seraphim.android.core.framework.RequestProblem
import com.seraphim.android.core.framework.RequestResult
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.pokemon.bootstrap.PokemonCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class Pokemon(
    val id: Int,
    val identifier: String,
    val english: String,
    val chinese: String,
    val generation: Int,
    val heightDm: Int,
    val weightHg: Int,
    val baseTotal: Int,
    val legendary: Boolean,
    val types: List<PokemonTypeStyle>,
    val stats: List<Int> = emptyList(),
) {
    val number = "#" + id.toString().padStart(4, '0')

    fun matches(text: String): Boolean {
        val query = text.trim()
        return query.isEmpty() || chinese.contains(query) || english.contains(query, true) ||
            identifier.contains(query, true) || number.startsWith("#" + query.removePrefix("#")) ||
            id.toString().startsWith(query.removePrefix("#"))
    }
}

internal enum class HomeTab { Dex, Explore, Favorites, Profile }

internal enum class DexOrder(val ordering: Comparator<Pokemon>) {
    Number(compareBy(Pokemon::id)),
    Reverse(compareByDescending(Pokemon::id)),
    Height(compareByDescending(Pokemon::heightDm)),
    Weight(compareByDescending(Pokemon::weightHg)),
    Stats(compareByDescending(Pokemon::baseTotal)),
}

internal enum class SizeFilter {
    Any,
    Below,
    AtLeast,
    ;

    fun matches(value: Int, threshold: Int): Boolean = when (this) {
        Any -> true
        Below -> value < threshold
        AtLeast -> value >= threshold
    }
}

internal data class DexFilter(
    val type: PokemonTypeStyle? = null,
    val generation: Int = 0,
    val height: SizeFilter = SizeFilter.Any,
    val weight: SizeFilter = SizeFilter.Any,
    val legendary: Boolean = false,
    val saved: Boolean = false,
) {
    fun matches(item: Pokemon, favorites: Set<Int>): Boolean =
        (type == null || type in item.types) &&
            (generation == 0 || generation == item.generation) &&
            height.matches(item.heightDm, 10) && weight.matches(item.weightHg, 100) &&
            (!legendary || item.legendary) && (!saved || item.id in favorites)
}

// These are the featured entries in the home design. Search and filters use the full index.
internal val featuredArtwork = mapOf(
    1 to R.drawable.pokemon_1,
    4 to R.drawable.pokemon_4,
    7 to R.drawable.pokemon_7,
    25 to R.drawable.pokemon_25,
    39 to R.drawable.pokemon_39,
    54 to R.drawable.pokemon_54,
    94 to R.drawable.pokemon_94,
    133 to R.drawable.pokemon_133,
    150 to R.drawable.pokemon_150,
    152 to R.drawable.pokemon_152,
    155 to R.drawable.pokemon_155,
    158 to R.drawable.pokemon_158,
    252 to R.drawable.pokemon_252,
    255 to R.drawable.pokemon_255,
    258 to R.drawable.pokemon_258,
    384 to R.drawable.pokemon_384,
)

internal class HomeCatalog(private val resources: Resources, private val catalog: PokemonCatalog) {
    // PokeAPI snapshot keyed by national number. Never infer an ID from a page offset.
    // Both the home entry and a cold notification may request the same immutable bundled data.
    private val localIndex = lazy {
        // PokeAPI stat order: HP, attack, defense, special attack, special defense, speed.
        val stats = resources.openRawResource(R.raw.base_stats).bufferedReader().useLines { rows ->
            rows.associate { row ->
                val values = row.split(',').map(String::toInt)
                values.first() to values.drop(1)
            }
        }
        resources.openRawResource(R.raw.pokedex).bufferedReader().useLines { rows ->
            rows.map { row ->
                val columns = row.split('\t')
                Pokemon(
                    id = columns[0].toInt(),
                    identifier = columns[1],
                    english = columns[2],
                    chinese = columns[3],
                    generation = columns[4].toInt(),
                    heightDm = columns[5].toInt(),
                    weightHg = columns[6].toInt(),
                    baseTotal = columns[7].toInt(),
                    legendary = columns[8] == "1",
                    types = columns.drop(9).map(PokemonTypeStyle::valueOf),
                    stats = stats.getValue(columns[0].toInt()),
                )
            }.toList()
        }
    }

    val cachedIndex: List<Pokemon>?
        get() = if (localIndex.isInitialized()) localIndex.value else null

    suspend fun index(): List<Pokemon> = withContext(Dispatchers.IO) { localIndex.value }

    suspend fun list(index: List<Pokemon>, refresh: Boolean): RequestResult<List<Pokemon>> {
        val page = catalog.list(offset = 0, limit = index.size, refresh = refresh)
        page.error?.let { return RequestResult.Failure(RequestProblem(it)) }
        val byName = index.associateBy(Pokemon::identifier)
        val entries = page.names.mapNotNull(byName::get).distinctBy(Pokemon::id)
        if (page.names.isNotEmpty() && entries.isEmpty()) {
            return RequestResult.Failure(RequestProblem("invalid_response"))
        }
        return RequestResult.Success(entries)
    }
}
