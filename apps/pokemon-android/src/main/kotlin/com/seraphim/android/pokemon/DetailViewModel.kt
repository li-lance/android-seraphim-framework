package com.seraphim.android.pokemon

import androidx.lifecycle.viewModelScope
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.framework.FailureMode
import com.seraphim.android.core.framework.LoadingMode
import com.seraphim.android.core.framework.PokemonViewModel
import com.seraphim.android.core.framework.RequestProblem
import com.seraphim.android.core.framework.RequestResult
import com.seraphim.shared.storage.KvStore
import kotlinx.coroutines.launch

internal data class Profile(val item: Pokemon, val family: List<Pokemon>)

private fun List<Pokemon>.profile(id: Int): Profile? {
    val item = firstOrNull { it.id == id } ?: return null
    val family = if (id == 1) filter { it.id in 1..3 }.sortedBy { it.id } else emptyList()
    return Profile(item, family)
}

internal data class DetailState(val profile: Async<Profile>, val favorite: Boolean)
internal enum class DetailIntent { Load, Favorite }

internal class DetailViewModel(
    private val id: Int,
    private val catalog: HomeCatalog,
    private val store: KvStore,
) : PokemonViewModel<DetailState, DetailIntent>(
    DetailState(
        catalog.cachedIndex?.profile(id)?.let { Async.Success(it) } ?: Async.Uninitialized,
        id in store.favoriteIds(),
    ),
) {
    init {
        if (withState { it.content.profile.value } == null) dispatch(DetailIntent.Load)
        viewModelScope.launch {
            store.observe(favoriteKey).collect {
                val saved = id in store.favoriteIds()
                setState { copy(favorite = saved) }
            }
        }
    }

    override fun dispatch(intent: DetailIntent) {
        when (intent) {
            DetailIntent.Favorite -> store.updateFavorite(id, id !in store.favoriteIds())

            DetailIntent.Load -> {
                if (withState { it.content.profile is Async.Loading }) return
                request(
                    operation = intent,
                    loading = LoadingMode.Page,
                    onFailure = FailureMode.KeepContent,
                    execute = {
                        val data = catalog.index().profile(id)
                        if (data != null) {
                            RequestResult.Success(data)
                        } else {
                            RequestResult.Failure(RequestProblem("unknown_species"))
                        }
                    },
                ) { _, result -> copy(profile = result) }
            }
        }
    }
}
