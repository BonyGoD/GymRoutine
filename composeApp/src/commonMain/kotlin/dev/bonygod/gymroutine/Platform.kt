package dev.bonygod.gymroutine

interface Platform {
    val name: String
    val isDebugBuild: Boolean
    val adsEnabled: Boolean
    val os: String
    val language: String
}

expect fun getPlatform(): Platform

internal fun normalizeLanguage(raw: String?): String = when (raw?.lowercase()) {
    "ca" -> "ca"
    "en" -> "en"
    else -> "es"
}
