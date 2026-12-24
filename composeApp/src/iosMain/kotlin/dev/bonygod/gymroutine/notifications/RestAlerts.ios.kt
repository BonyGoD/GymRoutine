package dev.bonygod.gymroutine.notifications

import androidx.compose.runtime.Composable
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume
import kotlin.time.Clock

actual object RestAlerts {
    private const val PERMISSION_REQUESTED_KEY = "rest_alerts_permission_requested"
    private const val NOTIFICATION_ID_PREFIX = "rest-"
    private const val MIN_TIME_INTERVAL_SECONDS = 1.0

    actual fun initialize() = Unit

    actual fun schedule(
        id: Int,
        endsAtMillis: Long,
        title: String,
        body: String,
    ) {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val secondsUntilEnd = (endsAtMillis - nowMillis) / 1000.0
        val timeInterval =
            if (secondsUntilEnd < MIN_TIME_INTERVAL_SECONDS) MIN_TIME_INTERVAL_SECONDS else secondsUntilEnd

        val content =
            UNMutableNotificationContent().apply {
                setTitle(title)
                setBody(body)
                setSound(UNNotificationSound.defaultSound)
            }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(timeInterval, false)
        val request = UNNotificationRequest.requestWithIdentifier(identifierFor(id), content, trigger)

        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request, null)
    }

    actual fun cancel(id: Int) {
        UNUserNotificationCenter
            .currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(listOf(identifierFor(id)))
    }

    actual fun cancelAll() {
        UNUserNotificationCenter.currentNotificationCenter().removeAllPendingNotificationRequests()
    }

    actual suspend fun isEnabled(): Boolean =
        suspendCancellableCoroutine { continuation ->
            val notificationCenter = UNUserNotificationCenter.currentNotificationCenter()
            notificationCenter.getNotificationSettingsWithCompletionHandler { settings ->
                continuation.resume(settings?.authorizationStatus == UNAuthorizationStatusAuthorized)
            }
        }

    actual fun wasPermissionRequested(): Boolean =
        NSUserDefaults.standardUserDefaults.boolForKey(PERMISSION_REQUESTED_KEY)

    actual fun markPermissionRequested() {
        NSUserDefaults.standardUserDefaults.setBool(true, forKey = PERMISSION_REQUESTED_KEY)
    }

    actual fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication().openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }

    private fun identifierFor(id: Int): String = "$NOTIFICATION_ID_PREFIX$id"
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberNotificationPermissionRequester(onResult: (granted: Boolean) -> Unit): () -> Unit =
    {
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(options) { granted, _ ->
            dispatch_async(dispatch_get_main_queue()) {
                if (granted) {
                    UIApplication.sharedApplication().registerForRemoteNotifications()
                }
                onResult(granted)
            }
        }
    }
