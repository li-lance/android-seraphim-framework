package com.seraphim.shared.network

import com.seraphim.shared.network.serializable.json
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

internal expect fun platformEngine(): HttpClientEngineFactory<*>

fun createHttpClient(timeoutMillis: Long = 30_000): HttpClient = HttpClient(platformEngine()) {
    expectSuccess = false
    installSeraphimHttpLogging()
    install(HttpTimeout) { requestTimeoutMillis = timeoutMillis }
    install(ContentNegotiation) { json(json) }
}
