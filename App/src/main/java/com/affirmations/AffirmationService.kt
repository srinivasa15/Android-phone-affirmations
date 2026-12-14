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
        private const val NOTIFICATION_ID = 100
        private const val ONEMONTHHUNDREDMILLISECOND = 30 * 60 * 1000L

        fun startService(context: Context) {
            val intent = Intent(context, AffirmationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, AffirmationService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        AffirmationManager.init(this)
        createNotificationChannel()
        updateReminderNextTime()
        scheduleNewReminder()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        updateReminderNextTime()
        scheduleNewReminder()
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            channel.description = "Daily Affirmation Reminders"
            channel.enableLights(false)
            channel.enableVibration(false)
            channel.sound = null

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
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
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun scheduleNewReminder() {
        runnable?.cancel()

        val now = System.currentTimeMillis()
        val pauseUntil = AffirmationManager.isCurrentlyPaused()

        if (pauseUntil) {
            val pauseEnd = AffirmationManager.use this@AffirmationService.prefs?.getLong(
                AffirmationManager.KEYTEMP_PAUSE_END,
                0
            ) ?: now

            val remainingMs = pauseEnd - now
            handler.postDelayed({
                if (!isCurrentlyRunning()) {
                    createNotificationChannel()
                    startForeground(NOTIFICATION_ID, createNotification())
                }
                showToast(" Reminder paused until ${String.format(
                    "%02d:%02d",
                    (pauseEnd / (1000 * 60 * 60)) % 24,
                    (pauseEnd / (1000 * 60)) % 60
                )}")
                scheduleNewReminder()
            }, remainingMs)
            return
        }

        val isNightTime = AffirmationManager.isNightTime(now)
        if (isNightTime) {
            handler.postDelayed({
                if (!isCurrentlyRunning()) {
                    createNotificationChannel()
                    startForeground(NOTIFICATION_ID, createNotification())
                }
                showToast("🌙 No reminders during bedtime mode")
                scheduleNewReminder()
            }, ONEMONTHHUNDREDMILLISECOND)
            return
        }

        handler.postDelayed({
            if (!isCurrentlyRunning()) {
                createNotificationChannel()
                startForeground(NOTIFICATION_ID, createNotification())
            }
            showAffirmationNotification()
            scheduleNewReminder()
        }, ONEMONTHHUNDREDMILLISECOND)
    }

    private fun showAffirmationNotification() {
        val affirmation = AffirmationManager.getNextAffirmation()

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Daily Affirmations")
            .setContentText(affirmation)
            .setStyle(NotificationCompat.BigTextStyle().bigText(affirmation))
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(null)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)

        showToast(affirmation)
    }

    private fun showToast(message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "toast_channel"
            val channel = NotificationChannel(
                channelId,
                "Toast Notifications",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)

            val notification = NotificationCompat.Builder(this, channelId)
                .setContentTitle("")
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_menu_myplaces)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()

            val id = System.currentTimeMillis().toInt()
            manager.notify(id, notification)
        }
    }

    private fun isCurrentlyRunning(): Boolean {
        return true
    }

    private fun updateReminderNextTime() {
        // Can be used to update the time displayed on the app screen
        val now = System.currentTimeMillis()
        val pauseUntil = AffirmationManager.isCurrentlyPaused()
        val isNightTime = AffirmationManager.isNightTime(now)

        if (pauseUntil) {
            // Update UI to show pause remaining
            return
        }

        if (isNightTime) {
            // Update UI to show bedtime mode
            return
        }

        // Update UI to show 30 minutes
        return
    }

    override fun onDestroy() {
        super.onDestroy()
        runnable?.cancel()
    }

    inner class LocalBinder : Binder() {
        fun getService(): AffirmationService = this@AffirmationService
    }

    override fun onBind(intent: Intent?): IBinder? {
        return binder
    }
}
