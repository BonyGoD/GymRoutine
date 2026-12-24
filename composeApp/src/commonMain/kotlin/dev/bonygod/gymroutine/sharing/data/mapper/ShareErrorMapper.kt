package dev.bonygod.gymroutine.sharing.data.mapper

import dev.bonygod.gymroutine.sharing.domain.error.ShareError

internal fun Exception.toShareError(): ShareError {
    val msg = message?.lowercase() ?: ""
    return when {
        this is ShareError -> this
        msg.containsAny("network", "timeout", "unavailable")
        -> ShareError.NetworkError()
        msg.containsAny("permission", "unauthorized", "unauthenticated")
        -> ShareError.Unauthorized()
        else -> ShareError.UnknownError(message ?: "Error desconocido")
    }
}

internal fun <T> Result<T>.mapError(): Result<T> = fold(
    onSuccess = { Result.success(it) },
    onFailure = { throwable ->
        if (throwable is Exception) {
            Result.failure(throwable.toShareError())
        } else {
            Result.failure(throwable)
        }
    },
)

private fun String.containsAny(vararg keywords: String) = keywords.any { this.contains(it, ignoreCase = true) }
