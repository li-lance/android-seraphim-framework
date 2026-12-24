package com.seraphim.android.core.framework

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Collections
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

abstract class PokemonViewModel<S : Any, I : Any>(initialState: S) : ViewModel() {
    private val state = MutableStateFlow(PokemonUiState<S, I>(initialState))
    val uiState: StateFlow<PokemonUiState<S, I>> = state.asStateFlow()

    abstract fun dispatch(intent: I)

    /** Reducers must be pure. Atomic updates can retry against newer content. */
    protected fun setState(reducer: S.() -> S) {
        state.update { it.copy(content = it.content.reducer()) }
    }

    protected fun <R> withState(read: (PokemonUiState<S, I>) -> R): R = read(state.value)

    /**
     * Launches one independent operation. The caller decides which results to merge.
     * [retainValue] is evaluated on the latest content at each non-success transition.
     */
    protected fun <T : Any> request(
        operation: I,
        loading: LoadingMode,
        onFailure: FailureMode,
        retainValue: ((S) -> Async<T>)? = null,
        execute: suspend () -> RequestResult<T>,
        reducer: S.(RequestInfo<I>, Async<T>) -> S,
    ): Job = viewModelScope.launch {
        val call = RequestInfo(RequestId(), operation, loading, onFailure)

        fun commit(transition: (S) -> Async<T>) {
            state.update { current ->
                val result = transition(current.content)
                val requests = if (result is Async.Loading) {
                    current.activeRequests + (call.id to call)
                } else {
                    current.activeRequests - call.id
                }
                PokemonUiState(
                    content = current.content.reducer(call, result),
                    activeRequests = Collections.unmodifiableMap(requests),
                )
            }
        }

        commit { Async.Loading(retainValue?.invoke(it)?.value) }
        val result = try {
            executeSafely(execute).also { ensureActive() }
        } catch (cancelled: CancellationException) {
            commit { Async.Cancelled(retainValue?.invoke(it)?.value) }
            throw cancelled
        }

        commit {
            when (result) {
                is RequestResult.Success -> Async.Success(result.data)

                is RequestResult.Failure -> Async.Fail(
                    result.problem,
                    retainValue?.invoke(it)?.value,
                )
            }
        }
    }

    private suspend fun <T : Any> executeSafely(
        execute: suspend () -> RequestResult<T>,
    ): RequestResult<T> = try {
        execute()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        RequestResult.Failure(RequestProblem("unexpected"))
    }
}
