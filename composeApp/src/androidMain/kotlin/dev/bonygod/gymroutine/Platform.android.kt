package dev.bonygod.gymroutine

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import java.util.Locale

internal lateinit var appContext: Context
    private set

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.RELEASE}"

    // No requiere habilitar buildFeatures.buildConfig: el flag ya lo lleva el propio paquete instalado.
    override val isDebugBuild: Boolean
        get() = appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    override val adsEnabled: Boolean = true

    override val os: String = "android"

    override val language: String
        get() = normalizeLanguage(Locale.getDefault().language)
}

actual fun getPlatform(): Platform = AndroidPlatform()

fun initPlatform(context: Context) {
    appContext = context.applicationContext
}
