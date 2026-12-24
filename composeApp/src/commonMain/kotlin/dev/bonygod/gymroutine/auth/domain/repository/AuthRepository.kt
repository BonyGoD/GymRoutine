package dev.bonygod.gymroutine.auth.domain.repository

import dev.bonygod.gymroutine.auth.domain.model.ExternalAuthCredential
import dev.bonygod.gymroutine.auth.domain.model.User

interface AuthRepository {

    suspend fun login(
        email: String,
        password: String,
    ): Result<User>

    suspend fun register(
        email: String,
        password: String,
        name: String,
        age: String,
        weight: String,
        height: String,
    ): Result<User>

    suspend fun loginWithExternalProvider(
        credential: ExternalAuthCredential,
    ): Result<User>

    suspend fun updateUserProfile(
        uid: String,
        age: String,
        weight: String,
        height: String,
    ): Result<User>

    suspend fun updateUserName(uid: String, name: String): Result<User>

    suspend fun markTutorialSeen(uid: String): Result<Unit>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun logout(): Result<Unit>

    suspend fun getCurrentUser(): Result<User?>

    suspend fun hasActiveSession(): Result<Boolean>

    suspend fun hasRecentLogin(): Result<Boolean>

    suspend fun deleteAccount(): Result<Unit>

    suspend fun savePushToken(token: String): Result<Unit>

    suspend fun removePushToken(token: String): Result<Unit>
}
