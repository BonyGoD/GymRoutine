package dev.bonygod.gymroutine.auth.domain.usecase

import dev.bonygod.gymroutine.auth.domain.repository.AuthRepository
import dev.bonygod.gymroutine.notifications.PushNotifications
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private val TOKEN_TIMEOUT = 3.seconds

class LogoutUseCase(private val repository: AuthRepository) {

    suspend operator fun invoke(): Result<Unit> {
        val token = withTimeoutOrNull(TOKEN_TIMEOUT) { PushNotifications.getToken() }
        if (token != null) repository.removePushToken(token)
        return repository.logout()
    }
}
