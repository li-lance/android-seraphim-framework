package com.seraphim.shared.network

sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Failure(val error: NetworkError) : NetworkResult<Nothing>
}

sealed interface NetworkError {
    data object CacheMiss : NetworkError
    data class Http(val status: Int, val body: String) : NetworkError
    data class Connection(val cause: Throwable) : NetworkError
    data class Timeout(val cause: Throwable) : NetworkError
    data class Serialization(val cause: Throwable) : NetworkError
    data class Unexpected(val cause: Throwable) : NetworkError
}
