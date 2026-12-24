package dev.bonygod.gymroutine

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.bonygod.crashlytics.kmp.core.CrashlyticsConfig
import dev.bonygod.crashlytics.kmp.core.CrashlyticsKMP
import dev.bonygod.crashlytics.kmp.core.CrashlyticsKeys
import dev.bonygod.gymroutine.core.navigation.BottomTab
import dev.bonygod.gymroutine.core.navigation.Navigator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val navigator: Navigator by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Firebase.initialize(this)
        // CrashlyticsKMP.initialize() necesita Firebase ya inicializado. initPlatform() ya se llamó
        // en GymRoutineApp, así que isDebugBuild de AndroidPlatform tiene su appContext.
        val platform = getPlatform()
        CrashlyticsKMP.initialize(
            CrashlyticsConfig(
                isDebugBuild = platform.isDebugBuild,
                // La app aún no está publicada y se prueba en debug: sin esto la librería desactiva
                // la recolección y no llegaría nada a la consola. Poner a false al publicar.
                collectionEnabledInDebug = true,
                defaultCustomKeys = mapOf(CrashlyticsKeys.PLATFORM to platform.name),
            ),
        )
        setContent {
            App()
        }
        if (savedInstanceState == null) openRoutinesIfRequested(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRoutinesIfRequested(intent)
    }

    private fun openRoutinesIfRequested(intent: Intent?) {
        val requested = intent?.getBooleanExtra(EXTRA_OPEN_ROUTINES, false) == true ||
            intent?.getStringExtra(EXTRA_TYPE) == TYPE_ROUTINE_INVITE
        if (requested) navigator.openTab(BottomTab.Routines)
    }

    companion object {
        const val EXTRA_OPEN_ROUTINES = "dev.bonygod.gymroutine.extra.OPEN_ROUTINES"
        private const val EXTRA_TYPE = "type"
        private const val TYPE_ROUTINE_INVITE = "routine_invite"
    }
}
