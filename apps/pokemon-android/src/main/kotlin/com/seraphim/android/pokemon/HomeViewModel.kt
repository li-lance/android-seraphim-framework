package com.seraphim.android.pokemon

import androidx.lifecycle.viewModelScope
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.framework.FailureMode
import com.seraphim.android.core.framework.LoadingMode
import com.seraphim.android.core.framework.PokemonViewModel
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore
import kotlinx.coroutines.launch

internal val favoriteKey = KvKey("pokedex.favorites", "")
internal val historyKey = KvKey("pokedex.recent", "")

private fun String.parseFavorites() = split(',').mapNotNull(String::toIntOrNull).toSet()

internal fun KvStore.favoriteIds(): Set<Int> = this[favoriteKey].parseFavorites()

// Both the UI and notification receiver modify the same set on the main thread.
internal fun KvStore.updateFavorite(id: Int, add: Boolean) {
    val old = favoriteIds()
    val next = if (add) old + id else old - id
    if (next != old) this[favoriteKey] = next.joinToString(",")
}

private val heroPool = listOf(25, 1, 4, 7)

internal data class HomeState(
    val catalog: Async<List<Pokemon>> = Async.Uninitialized,
    val tab: HomeTab = HomeTab.Dex,
    val deck: List<Int> = heroPool,
    val filter: DexFilter = DexFilter(),
    val order: DexOrder = DexOrder.Number,
    val favorites: Set<Int> = emptySet(),
    val recent: List<String> = emptyList(),
) {
    val entries get() = catalog.value.orEmpty()

    fun visibleEntries(): List<Pokemon> {
        val featuredOnly = tab == HomeTab.Dex && filter == DexFilter()
        return entries.filter { item ->
            when (tab) {
                HomeTab.Dex -> !featuredOnly || item.id in featuredArtwork
                HomeTab.Explore -> true
                HomeTab.Favorites -> item.id in favorites
                HomeTab.Profile -> false
            } && filter.matches(item, favorites)
        }.sortedWith(order.ordering)
    }
}

internal sealed interface HomeIntent {
    data object Load : HomeIntent
    data object Refresh : HomeIntent
    data object Random : HomeIntent
    data class Switch(val tab: HomeTab) : HomeIntent
    data class Favorite(val id: Int) : HomeIntent
    data class Filter(val filter: DexFilter) : HomeIntent
    data class Sort(val order: DexOrder) : HomeIntent
    data class Remember(val query: String) : HomeIntent
    data object ClearRecent : HomeIntent
}

internal class HomeViewModel(private val source: HomeCatalog, private val store: KvStore) :
    PokemonViewModel<HomeState, HomeIntent>(
        HomeState(
            deck = heroPool.take(1) + heroPool.drop(1).shuffled(),
            favorites = store.favoriteIds(),
            recent = store[historyKey].lines().filter(String::isNotBlank),
        ),
    ) {
    private var index = emptyList<Pokemon>()

    init {
        viewModelScope.launch {
            store.observe(favoriteKey).collect {
                val ids = it.parseFavorites()
                setState { copy(favorites = ids) }
            }
        }
        dispatch(HomeIntent.Load)
    }

    override fun dispatch(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Load, HomeIntent.Refresh -> read(intent)

            HomeIntent.Random -> {
                // Keep the two visible backs in order, then shuffle the unseen cards.
                val deck = withState { it.content.deck }
                val tail = (deck.drop(3) + deck.first()).shuffled()
                setState { copy(deck = deck.slice(1..2) + tail) }
            }

            is HomeIntent.Switch -> setState {
                if (tab == intent.tab) this else copy(tab = intent.tab, filter = DexFilter())
            }

            is HomeIntent.Sort -> setState { copy(order = intent.order) }

            is HomeIntent.Filter -> setState { copy(filter = intent.filter) }

            is HomeIntent.Favorite -> {
                store.updateFavorite(intent.id, withState { intent.id !in it.content.favorites })
            }

            is HomeIntent.Remember -> {
                val query = intent.query.trim().replace('\n', ' ').take(64)
                if (query.isBlank()) return
                val recent = withState { it.content.recent }
                saveHistory((listOf(query) + recent.filterNot { it.equals(query, true) }).take(5))
            }

            HomeIntent.ClearRecent -> saveHistory(emptyList())
        }
    }

    private fun saveHistory(queries: List<String>) {
        store[historyKey] = queries.joinToString("\n")
        setState { copy(recent = queries) }
    }

    private fun read(input: HomeIntent) {
        if (withState { it.content.catalog is Async.Loading }) return
        val refresh = input == HomeIntent.Refresh
        request(
            operation = input,
            loading = if (refresh) LoadingMode.Dialog else LoadingMode.Page,
            onFailure = FailureMode.KeepContent,
            retainValue = HomeState::catalog,
            execute = {
                if (index.isEmpty()) index = source.index()
                // Start browsing the bundled index immediately, even during a slow cold sync.
                if (!refresh) setState { copy(catalog = Async.Loading(index)) }
                source.list(index, refresh)
            },
        ) { _, result -> copy(catalog = result) }
    }
}
