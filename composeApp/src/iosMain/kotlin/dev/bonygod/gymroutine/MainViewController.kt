package dev.bonygod.gymroutine

import androidx.compose.ui.window.ComposeUIViewController
import dev.bonygod.gymroutine.notifications.PushNotifications

fun MainViewController() = ComposeUIViewController(
    configure = { PushNotifications.initialize() },
) { App() }
