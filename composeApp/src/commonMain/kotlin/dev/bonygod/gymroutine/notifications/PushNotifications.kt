package dev.bonygod.gymroutine.notifications

expect object PushNotifications {
    fun initialize()

    suspend fun getToken(): String?

    suspend fun hasPermission(): Boolean
}
