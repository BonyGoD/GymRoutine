package dev.bonygod.gymroutine.sharing.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig

internal expect fun createHttpClient(configuration: HttpClientConfig<*>.() -> Unit): HttpClient
