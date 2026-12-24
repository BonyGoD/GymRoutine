package dev.bonygod.gymroutine.sharing.domain.mapper

private const val MAX_EMAIL_LENGTH = 254

fun String.normalizeEmail(): String = trim().lowercase()

fun String.isValidEmailAddress(): Boolean {
    if (isEmpty() || length > MAX_EMAIL_LENGTH || any { it.isWhitespace() }) return false
    val at = indexOf('@')
    if (at <= 0 || at != lastIndexOf('@')) return false
    val domain = substring(at + 1)
    val dot = domain.lastIndexOf('.')
    return dot > 0 && dot < domain.length - 1
}
