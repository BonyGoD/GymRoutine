package dev.bonygod.gymroutine.sharing.domain.error

sealed class ShareError(message: String) : Exception(message) {
    class InvalidEmail : ShareError("Correo electrónico no válido")
    class OwnEmail : ShareError("No puedes compartir una rutina contigo mismo")
    class NetworkError : ShareError("Error de red. Comprueba tu conexión")
    class Unauthorized : ShareError("No autorizado")
    class UnknownError(cause: String = "Error desconocido") : ShareError(cause)
}
