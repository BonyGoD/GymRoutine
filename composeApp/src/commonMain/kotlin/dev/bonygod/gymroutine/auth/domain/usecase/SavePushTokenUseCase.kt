package dev.bonygod.gymroutine.auth.domain.usecase

import dev.bonygod.gymroutine.auth.domain.repository.AuthRepository
import dev.bonygod.gymroutine.notifications.PushNotifications

class SavePushTokenUseCase(private val repository: AuthRepository) {

    suspend operator fun invoke(): Result<Unit> {
        if (!PushNotifications.hasPermission()) return Result.success(Unit)
        val token = PushNotifications.getToken() ?: return Result.success(Unit)
        return repository.savePushToken(token)
    }

    suspend operator fun invoke(token: String): Result<Unit> = repository.savePushToken(token)
}
