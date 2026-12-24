package com.seraphim.android.core.framework

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PokemonViewModelTest {
    private val store = ViewModelStore()
    private lateinit var model: Model

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val factory = viewModelFactory { initializer { Model() } }
        model = ViewModelProvider.create(store, factory)[Model::class]
    }

    @After
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun stateChangesAreImmediateAndRequestsCommitAgainstLatestContent() = runTest {
        val result = CompletableDeferred<RequestResult<List<String>>>()
        assertEquals(Async.Uninitialized, model.snapshot().content.names)
        val job = model.read { result.await() }
        val start = model.snapshot()
        assertEquals(Async.Loading(null), start.content.names)
        assertEquals(start.pageRequests.single(), start.content.events.single().first)
        model.dispatch("selected")
        assertEquals("selected", model.snapshot().content.selection)
        result.complete(RequestResult.Success(emptyList()))
        job.join()
        val end = model.snapshot()
        assertEquals("selected", end.content.selection)
        assertEquals(Async.Success(emptyList()), end.content.names)
        assertTrue(end.activeRequests.isEmpty())
        assertEquals(1, start.activeRequests.size)
    }

    @Test
    fun presentationOptionsAreIndependentOfRequestOutcome() = runTest {
        for (loading in LoadingMode.entries) {
            for (failure in FailureMode.entries) {
                for (outcome in Outcome.entries) {
                    val gate = CompletableDeferred<Unit>()
                    val job = model.read(loading = loading, failure = failure) {
                        gate.await()
                        when (outcome) {
                            Outcome.Success -> RequestResult.Success(listOf("pikachu"))
                            Outcome.Failure -> RequestResult.Failure(RequestProblem("http_404"))
                            Outcome.Exception -> error("private response")
                            Outcome.Timeout -> RequestResult.Failure(RequestProblem("timeout"))
                            Outcome.Cancel -> error("cancelled before delivery")
                        }
                    }
                    val state = model.snapshot()
                    val call = state.activeRequests.values.single()
                    assertEquals(loading, call.loading)
                    assertEquals(failure, call.onFailure)
                    assertEquals(loading == LoadingMode.Page, state.pageRequests.isNotEmpty())
                    assertEquals(loading == LoadingMode.Dialog, state.dialogRequests.isNotEmpty())
                    assertNull(state.content.names.value)
                    if (outcome == Outcome.Cancel) job.cancel() else gate.complete(Unit)
                    job.join()
                    val end = model.snapshot()
                    assertEquals(outcome == Outcome.Cancel, job.isCancelled)
                    val expected = when (outcome) {
                        Outcome.Success -> Async.Success(listOf("pikachu"))
                        Outcome.Failure -> Async.Fail(RequestProblem("http_404"), null)
                        Outcome.Exception -> Async.Fail(RequestProblem("unexpected"), null)
                        Outcome.Timeout -> Async.Fail(RequestProblem("timeout"), null)
                        Outcome.Cancel -> Async.Cancelled(null)
                    }
                    assertEquals(expected, end.content.names)
                    assertEquals(
                        listOf(Async.Loading(null), expected),
                        end.content.events.filter {
                            it.first == call
                        }.map { it.second },
                    )
                    assertTrue(end.activeRequests.isEmpty())
                }
            }
        }
    }

    @Test
    fun identicalOperationsCanFinishOutOfOrderAndRetainTheLatestValue() = runTest {
        val late = CompletableDeferred<RequestResult<List<String>>>()
        model.read { RequestResult.Success(listOf("first")) }.join()
        val a = model.read(retain = true) { late.await() }
        val first = model.snapshot().pageRequests.single()
        assertEquals(Async.Loading(listOf("first")), model.snapshot().content.names)
        val early = CompletableDeferred<RequestResult<List<String>>>()
        val b = model.read(loading = LoadingMode.Dialog) { early.await() }
        val second = model.snapshot().dialogRequests.single()
        assertEquals(first.operation, second.operation)
        assertNotEquals(first.id, second.id)
        assertEquals(2, model.snapshot().activeRequests.size)
        early.complete(RequestResult.Success(listOf("new")))
        b.join()
        assertEquals(listOf(first), model.snapshot().pageRequests)
        assertTrue(model.snapshot().dialogRequests.isEmpty())
        late.complete(RequestResult.Failure(RequestProblem("timeout")))
        a.join()
        val end = model.snapshot()
        assertTrue(end.activeRequests.isEmpty())
        assertEquals(Async.Fail(RequestProblem("timeout"), listOf("new")), end.content.names)
        assertEquals(
            listOf(first, second, second, first),
            end.content.events.takeLast(4).map {
                it.first
            },
        )
    }

    @Test
    fun ignoringAResultStillEndsItsOwnRequestAndCancellationRetainsLatestData() = runTest {
        val first = CompletableDeferred<RequestResult<List<String>>>()
        val a = model.read(operation = "ignore") { first.await() }
        val b = model.read(operation = "refresh", retain = true) {
            CompletableDeferred<Nothing>().await()
        }
        first.complete(RequestResult.Success(listOf("ignored")))
        a.join()
        assertEquals("refresh", model.snapshot().pageRequests.single().operation)
        assertNull(model.snapshot().content.names.value)
        model.read { RequestResult.Success(listOf("fresh")) }.join()
        b.cancelAndJoin()
        assertEquals(Async.Cancelled(listOf("fresh")), model.snapshot().content.names)
        assertTrue(model.snapshot().activeRequests.isEmpty())
    }

    @Test
    fun clearingOwnerCancelsRequestsEvenWhenTheOperationSwallowsCancellation() = runTest {
        val job = model.read {
            runCatching { CompletableDeferred<Nothing>().await() }
                .getOrElse { RequestResult.Success(emptyList()) }
        }
        assertFalse(job.isCompleted)
        store.clear()
        job.join()
        assertTrue(job.isCancelled)
        assertIs<Async.Cancelled<*>>(model.snapshot().content.names)
        assertTrue(model.snapshot().activeRequests.isEmpty())
    }

    private enum class Outcome { Success, Failure, Exception, Timeout, Cancel }

    private data class State(
        val selection: String? = null,
        val names: Async<List<String>> = Async.Uninitialized,
        val events: List<Pair<RequestInfo<String>, Async<List<String>>>> = emptyList(),
    )

    private class Model : PokemonViewModel<State, String>(State()) {
        override fun dispatch(intent: String) = setState { copy(selection = intent) }

        fun snapshot() = withState { it }

        fun read(
            operation: String = "read",
            loading: LoadingMode = LoadingMode.Page,
            failure: FailureMode = FailureMode.ShowErrorPage,
            retain: Boolean = false,
            execute: suspend () -> RequestResult<List<String>>,
        ): Job = request(
            operation = operation,
            loading = loading,
            onFailure = failure,
            retainValue = if (retain) State::names else null,
            execute = execute,
        ) { call, value ->
            if (call.operation ==
                "ignore"
            ) {
                this
            } else {
                copy(names = value, events = events + (call to value))
            }
        }
    }
}
