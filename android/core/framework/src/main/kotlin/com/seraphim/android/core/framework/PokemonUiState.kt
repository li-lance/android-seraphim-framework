package com.seraphim.android.core.framework

enum class LoadingMode { Page, Dialog }

enum class FailureMode { ShowErrorPage, KeepContent }

/** Identity belongs to a single invocation, even for two equal operations. */
class RequestId internal constructor()

data class RequestInfo<I : Any>(
    val id: RequestId,
    val operation: I,
    val loading: LoadingMode,
    val onFailure: FailureMode,
)

data class PokemonUiState<S : Any, I : Any>(
    val content: S,
    val activeRequests: Map<RequestId, RequestInfo<I>> = emptyMap(),
) {
    val pageRequests: List<RequestInfo<I>>
        get() = activeRequests.values.filter { it.loading == LoadingMode.Page }

    val dialogRequests: List<RequestInfo<I>>
        get() = activeRequests.values.filter { it.loading == LoadingMode.Dialog }
}
