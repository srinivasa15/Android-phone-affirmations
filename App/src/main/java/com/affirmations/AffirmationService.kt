package com.affirmations

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class AffirmationService : Service() {

    private val binder = LocalBinder()
    private val handler = Handler(Looper.getMainLooper())
    private var runnable: Runnable? = null

    companion object {
        private const val CHANNEL_ID = "affirmation_channel"
        private const val REMINDER_CHANNEL_ID = "affirmation_reminders"
        private const val NOTIFICATION_ID = 100
        private const val REMINDER_NOTIFICATION_ID = 101
        private const val REMINDER_INTERVAL_MS = 30 * 60 * 1000L

        const val ACTION_RESCHEDULE = "com.affirmations.ACTION_RESCHEDULE"

        fun startService(context: Context) {
            val intent = Intent(context, AffirmationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun rescheduleService(context: Context) {
            val intent = Intent(context, AffirmationService::class.java).apply {
                action = ACTION_RESCHEDULE
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, AffirmationService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        AffirmationManager.init(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AffirmationManager.init(this)
        createNotificationChannel()

        startForeground(NOTIFICATION_ID, createNotification())
        scheduleNewReminder()

        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Daily Affirmation Reminders"
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }

            val manager = getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            manager.createNotificationChannel(channel)

            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Affirmation Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Your scheduled personal affirmation reminders"
                enableLights(true)
                enableVibration(true)
            }

            manager.createNotificationChannel(reminderChannel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_content))
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun scheduleNewReminder() {
        runnable?.let { handler.removeCallbacks(it) }

        val now = System.currentTimeMillis()
        val pauseUntil = AffirmationManager.getPauseUntil()

        val shouldShowAffirmation: Boolean
        val targetTime: Long
        val nextAffirmationTime: Long

        when {
            pauseUntil > now -> {
                targetTime = pauseUntil
                nextAffirmationTime = targetTime + REMINDER_INTERVAL_MS
                shouldShowAffirmation = false
            }

            AffirmationManager.isNightTime(now) -> {
                targetTime = AffirmationManager.getNextBedtimeEnd(now)
                nextAffirmationTime = targetTime + REMINDER_INTERVAL_MS
                shouldShowAffirmation = false
            }

            else -> {
                val savedNextTime = AffirmationManager.getNextAffirmationTime()

                targetTime = if (savedNextTime > now) {
                    savedNextTime
                } else {
                    now + REMINDER_INTERVAL_MS
                }

                nextAffirmationTime = targetTime
                shouldShowAffirmation = true
            }
        }

        AffirmationManager.saveNextAffirmationTime(nextAffirmationTime)

        val delay = (targetTime - now).coerceAtLeast(1000L)

        runnable = Runnable {
            if (shouldShowAffirmation) {
                showAffirmationNotification()
            }
            scheduleNewReminder()
        }

        handler.postDelayed(runnable!!, delay)
    }

    private fun showAffirmationNotification() {
        // Never send an affirmation while reminders are paused or bedtime is active.
        if (AffirmationManager.isCurrentlyPaused() ||
            AffirmationManager.isNightTime()
        ) {
            return
        }

        val affirmation = AffirmationManager.getNextAffirmation()

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, REMINDER_CHANNEL_ID)
            .setContentTitle("Daily Affirmations")
            .setContentText(affirmation)
            .setStyle(NotificationCompat.BigTextStyle().bigText(affirmation))
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        manager.notify(REMINDER_NOTIFICATION_ID, notification)

        AffirmationManager.saveLastAffirmationTime()
    }

    override fun onDestroy() {
        runnable?.let { handler.removeCallbacks(it) }
        runnable = null
        super.onDestroy()
    }

    inner class LocalBinder : Binder() {
        fun getService(): AffirmationService = this@AffirmationService
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
