package dev.bonygod.gymroutine.notifications

import androidx.compose.runtime.Composable

expect object RestAlerts {
    fun initialize()

    fun schedule(
        id: Int,
        endsAtMillis: Long,
        title: String,
        body: String,
    )

    fun cancel(id: Int)

    fun cancelAll()

    suspend fun isEnabled(): Boolean

    fun wasPermissionRequested(): Boolean

    fun markPermissionRequested()

    fun openSettings()
}

@Composable
expect fun rememberNotificationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit
