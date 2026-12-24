package dev.bonygod.gymroutine.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import dev.bonygod.gymroutine.MainActivity
import dev.bonygod.gymroutine.R

class RestTimerService : Service() {
    private data class ActiveRest(
        val endsAtMillis: Long,
        val title: String,
        val body: String,
    )

    private val activeRests = mutableMapOf<Int, ActiveRest>()
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private val tickRunnable = Runnable { onTick() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_SCHEDULE -> {
                val id = intent.getIntExtra(EXTRA_ID, -1)
                val endsAtMillis = intent.getLongExtra(EXTRA_ENDS_AT, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
                if (id >= 0 && endsAtMillis > 0L) {
                    activeRests[id] = ActiveRest(endsAtMillis, title, body)
                }
            }
            ACTION_CANCEL -> {
                activeRests.remove(intent.getIntExtra(EXTRA_ID, -1))
            }
            ACTION_CANCEL_ALL -> {
                activeRests.clear()
            }
        }
        refresh()
        return START_NOT_STICKY
    }

    private fun refresh() {
        if (activeRests.isEmpty()) {
            stopAll()
            return
        }
        acquireWakeLock()
        ServiceCompat.startForeground(
            this,
            ONGOING_NOTIFICATION_ID,
            buildOngoingNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        scheduleTick()
    }

    private fun onTick() {
        val now = System.currentTimeMillis()
        val finishedIds = activeRests.filterValues { it.endsAtMillis <= now }.keys.toList()
        finishedIds.forEach { id ->
            val rest = activeRests.remove(id)
            if (rest != null) notifyFinished(id, rest)
        }
        if (activeRests.isEmpty()) {
            stopAll()
        } else {
            ServiceCompat.startForeground(
                this,
                ONGOING_NOTIFICATION_ID,
                buildOngoingNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
            scheduleTick()
        }
    }

    private fun scheduleTick() {
        handler.removeCallbacks(tickRunnable)
        val nextEndMillis = activeRests.values.minOfOrNull { it.endsAtMillis } ?: return
        val delayMillis = (nextEndMillis - System.currentTimeMillis()).coerceIn(0L, MAX_TICK_DELAY_MILLIS)
        handler.postDelayed(tickRunnable, delayMillis)
    }

    private fun notifyFinished(
        id: Int,
        rest: ActiveRest,
    ) {
        val notification =
            NotificationCompat
                .Builder(this, RestAlerts.CHANNEL_ID_FINISHED)
                .setSmallIcon(R.drawable.ic_rest_timer)
                .setContentTitle(rest.title)
                .setContentText(rest.body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(contentIntent())
                .build()
        NotificationManagerCompat.from(this).notify(FINISHED_NOTIFICATION_ID_OFFSET + id, notification)
    }

    private fun buildOngoingNotification(): Notification {
        val nextRest =
            activeRests.values.reduce { closest, rest ->
                if (rest.endsAtMillis < closest.endsAtMillis) rest else closest
            }
        return NotificationCompat
            .Builder(this, RestAlerts.CHANNEL_ID_ONGOING)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setContentTitle(getString(R.string.rest_alerts_ongoing_title))
            .setContentText(getString(R.string.rest_alerts_ongoing_text, nextRest.body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(nextRest.endsAtMillis)
            .setContentIntent(contentIntent())
            .build()
    }

    private fun contentIntent(): PendingIntent {
        val intent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock =
            powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
                setReferenceCounted(false)
                acquire(MAX_WAKE_LOCK_MILLIS)
            }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun stopAll() {
        handler.removeCallbacks(tickRunnable)
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SCHEDULE = "dev.bonygod.gymroutine.notifications.action.SCHEDULE"
        const val ACTION_CANCEL = "dev.bonygod.gymroutine.notifications.action.CANCEL"
        const val ACTION_CANCEL_ALL = "dev.bonygod.gymroutine.notifications.action.CANCEL_ALL"
        const val EXTRA_ID = "dev.bonygod.gymroutine.notifications.extra.ID"
        const val EXTRA_ENDS_AT = "dev.bonygod.gymroutine.notifications.extra.ENDS_AT"
        const val EXTRA_TITLE = "dev.bonygod.gymroutine.notifications.extra.TITLE"
        const val EXTRA_BODY = "dev.bonygod.gymroutine.notifications.extra.BODY"

        private const val ONGOING_NOTIFICATION_ID = 5000
        private const val FINISHED_NOTIFICATION_ID_OFFSET = 6000
        private const val MAX_TICK_DELAY_MILLIS = 60 * 1000L
        private const val MAX_WAKE_LOCK_MILLIS = 30 * 60 * 1000L
        private const val WAKE_LOCK_TAG = "GymRoutine:RestTimerWakeLock"
    }
}
