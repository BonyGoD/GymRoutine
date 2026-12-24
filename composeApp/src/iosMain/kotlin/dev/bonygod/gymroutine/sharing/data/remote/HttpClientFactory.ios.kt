package dev.bonygod.gymroutine.sharing.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.darwin.Darwin

internal actual fun createHttpClient(configuration: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Darwin) { configuration() }
