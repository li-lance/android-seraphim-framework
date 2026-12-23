package com.seraphim.shared.network

import com.seraphim.shared.network.serializable.json
import io.ktor.client.call.DoubleReceiveException
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException

suspend inline fun <reified DTO> receiveBffResult(block: () -> HttpResponse): BffResult<DTO> =
    runCatchingOrError {
        val response = block()
        return if (response.status.isSuccess()) {
            try {
                BffResult.Success(response.body())
            } catch (e: NoTransformationFoundException) {
                response.logDecodeFailure(e)
                BffResult.Failure.SerializationError(e)
            } catch (e: DoubleReceiveException) {
                response.logDecodeFailure(e)
                BffResult.Failure.NetworkError(e)
            } catch (e: SerializationException) {
                response.logDecodeFailure(e)
                throw e
            }
        } else {
            try {
                val errorText = response.readRawBytes().decodeToString()
                BffResult.Failure.LocalizedError(json.decodeFromString(errorText))
            } catch (e: SerializationException) {
                response.logDecodeFailure(e)
                BffResult.Failure.HttpError(response.status)
            }
        }
    }
