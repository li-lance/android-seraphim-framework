package com.seraphim.android.pokemon.fixture

import androidx.navigation3.runtime.NavKey
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.framework.FailureMode
import com.seraphim.android.core.framework.LoadingMode
import com.seraphim.android.core.framework.PokemonViewModel
import com.seraphim.android.core.framework.RequestInfo
import com.seraphim.android.core.framework.RequestProblem
import com.seraphim.android.core.framework.RequestResult
import com.seraphim.pokemon.bootstrap.PokemonPage
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.Serializable

@Serializable
internal data object Catalog : NavKey

@Serializable
internal data class PokemonDetail(val name: String) : NavKey

internal sealed interface CatalogIntent {
    data class Read(val offset: Int, val limit: Int, val refresh: Boolean) : CatalogIntent

    data object Retry : CatalogIntent
}

internal data class CatalogState(
    val names: Async<List<String>> = Async.Uninitialized,
    val failedCall: RequestInfo<CatalogIntent>? = null,
)

/** Tests control completion without starting a client or changing the application's Koin graph. */
internal class TestCatalog {
    val calls = mutableListOf<CatalogIntent.Read>()
    private val responses = Channel<PokemonPage>(Channel.UNLIMITED)

    fun answer(page: PokemonPage) {
        responses.trySend(page).getOrThrow()
    }

    suspend fun list(input: CatalogIntent.Read): PokemonPage {
        calls += input
        return responses.receive()
    }
}

internal class CatalogViewModel(private val catalog: TestCatalog) :
    PokemonViewModel<CatalogState, CatalogIntent>(CatalogState()) {
    init {
        dispatch(CatalogIntent.Read(0, 20, refresh = false))
    }

    override fun dispatch(intent: CatalogIntent) {
        when (intent) {
            is CatalogIntent.Read -> read(intent)

            CatalogIntent.Retry -> {
                val operation = withState { it.content.failedCall?.operation }
                if (operation is CatalogIntent.Read) read(operation)
            }
        }
    }

    private fun read(input: CatalogIntent.Read) = request(
        operation = input,
        loading = if (input.refresh) LoadingMode.Dialog else LoadingMode.Page,
        onFailure = if (input.refresh) FailureMode.KeepContent else FailureMode.ShowErrorPage,
        retainValue = CatalogState::names,
        execute = {
            val page = catalog.list(input)
            val code = page.error
            if (code != null) {
                RequestResult.Failure(RequestProblem(code))
            } else {
                RequestResult.Success(page.names)
            }
        },
    ) { call, result ->
        copy(names = result, failedCall = call.takeIf { result is Async.Fail })
    }
}

internal data class DetailState(val name: String, val selected: Boolean = false)

internal class PokemonDetailViewModel(name: String) :
    PokemonViewModel<DetailState, Boolean>(DetailState(name)) {
    var cleared = false
        private set

    override fun dispatch(intent: Boolean) = setState { copy(selected = intent) }

    override fun onCleared() {
        cleared = true
    }
}
