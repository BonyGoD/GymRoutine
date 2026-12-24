package dev.bonygod.gymroutine.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.bonygod.gymroutine.R
import dev.bonygod.gymroutine.appContext

actual object RestAlerts {
    internal const val CHANNEL_ID_ONGOING = "rest_timer_ongoing"
    internal const val CHANNEL_ID_FINISHED = "rest_timer_finished"

    private const val PREFS_NAME = "rest_alerts_prefs"
    private const val KEY_PERMISSION_REQUESTED = "permission_requested"

    actual fun initialize() {
        val notificationManager = NotificationManagerCompat.from(appContext)

        val ongoingChannel =
            NotificationChannelCompat
                .Builder(CHANNEL_ID_ONGOING, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(appContext.getString(R.string.rest_alerts_channel_ongoing_name))
                .setShowBadge(false)
                .setVibrationEnabled(false)
                .build()

        val finishedChannel =
            NotificationChannelCompat
                .Builder(CHANNEL_ID_FINISHED, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(appContext.getString(R.string.rest_alerts_channel_finished_name))
                .setVibrationEnabled(true)
                .build()

        notificationManager.createNotificationChannel(ongoingChannel)
        notificationManager.createNotificationChannel(finishedChannel)
    }

    actual fun schedule(
        id: Int,
        endsAtMillis: Long,
        title: String,
        body: String,
    ) {
        if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) return

        val intent =
            Intent(appContext, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_SCHEDULE
                putExtra(RestTimerService.EXTRA_ID, id)
                putExtra(RestTimerService.EXTRA_ENDS_AT, endsAtMillis)
                putExtra(RestTimerService.EXTRA_TITLE, title)
                putExtra(RestTimerService.EXTRA_BODY, body)
            }
        ContextCompat.startForegroundService(appContext, intent)
    }

    actual fun cancel(id: Int) {
        val intent =
            Intent(appContext, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_CANCEL
                putExtra(RestTimerService.EXTRA_ID, id)
            }
        appContext.startService(intent)
    }

    actual fun cancelAll() {
        val intent =
            Intent(appContext, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_CANCEL_ALL
            }
        appContext.startService(intent)
    }

    actual suspend fun isEnabled(): Boolean = NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    actual fun wasPermissionRequested(): Boolean = preferences().getBoolean(KEY_PERMISSION_REQUESTED, false)

    actual fun markPermissionRequested() {
        preferences().edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
    }

    actual fun openSettings() {
        val packageName = appContext.packageName
        val intent =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    private fun preferences() = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

@Composable
actual fun rememberNotificationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onResult(granted)
        }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onResult(NotificationManagerCompat.from(appContext).areNotificationsEnabled())
        }
    }
}
