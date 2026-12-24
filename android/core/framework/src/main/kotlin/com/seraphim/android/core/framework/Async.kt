package com.seraphim.android.core.framework

/** A stable error code for the UI to translate. Never put response bodies or exceptions here. */
data class RequestProblem(val code: String)

sealed interface RequestResult<out T : Any> {
    data class Success<T : Any>(val data: T) : RequestResult<T>

    data class Failure(val problem: RequestProblem) : RequestResult<Nothing>
}

/** State of one business field. An empty collection is a successful, non-null value. */
sealed interface Async<out T : Any> {
    val value: T?

    data object Uninitialized : Async<Nothing> {
        override val value: Nothing? = null
    }

    data class Loading<T : Any>(override val value: T? = null) : Async<T>

    data class Success<T : Any>(override val value: T) : Async<T>

    data class Fail<T : Any>(val problem: RequestProblem, override val value: T? = null) : Async<T>

    data class Cancelled<T : Any>(override val value: T? = null) : Async<T>
}
