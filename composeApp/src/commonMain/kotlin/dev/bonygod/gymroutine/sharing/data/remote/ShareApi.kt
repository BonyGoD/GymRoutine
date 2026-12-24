package dev.bonygod.gymroutine.sharing.data.remote

import dev.gitlive.firebase.auth.FirebaseAuth
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

private const val BASE_URL = "https://api-devware.vercel.app"
private const val SHARED_ROUTINE_PATH = "/gymroutine/rutina-compartida"
private const val REQUEST_TIMEOUT_MS = 5_000L

class ShareApi(private val auth: FirebaseAuth) {
    private val client = createHttpClient {
        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
        }
    }

    suspend fun notifyInvite(inviteId: String) {
        val idToken = auth.currentUser?.getIdToken(false) ?: return
        val escapedId = inviteId.replace("\\", "\\\\").replace("\"", "\\\"")
        client.post("$BASE_URL$SHARED_ROUTINE_PATH") {
            header("Authorization", "Bearer $idToken")
            contentType(ContentType.Application.Json)
            setBody("{\"inviteId\":\"$escapedId\"}")
        }
    }
}
