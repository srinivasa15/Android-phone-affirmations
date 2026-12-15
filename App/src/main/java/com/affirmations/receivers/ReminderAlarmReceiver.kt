package com.affirmations.receivers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.affirmations.AffirmationManager
import com.affirmations.MainActivity
import com.affirmations.ReminderScheduler
import com.affirmations.R
import java.util.Calendar

class ReminderAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_REMINDER = "com.affirmations.ACTION_REMINDER"
        private const val CHANNEL_ID = "affinesta_reminder_alerts"
        private const val NOTIFICATION_ID = 101
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REMINDER) return

        val appContext = context.applicationContext
        AffirmationManager.init(appContext)

        if (!AffirmationManager.areRemindersEnabled()) return

        if (AffirmationManager.isCurrentlyPaused()) {
            ReminderScheduler.scheduleNext(appContext)
            return
        }

        if (!isWithinReminderWindow(appContext)) {
            ReminderScheduler.scheduleNext(appContext)
            return
        }

        createNotificationChannel(appContext)
        showAffirmation(appContext)

        ReminderScheduler.scheduleNext(appContext)
    }

    private fun isWithinReminderWindow(context: Context): Boolean {
        val calendar = Calendar.getInstance()
        val minuteOfDay =
            calendar.get(Calendar.HOUR_OF_DAY) * 60 +
            calendar.get(Calendar.MINUTE)

        return minuteOfDay >= ReminderScheduler.getWindowStart(context) &&
            minuteOfDay < ReminderScheduler.getWindowEnd(context)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Affinesta Affirmations",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Your scheduled personal affirmations"
                enableVibration(true)
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    private fun showAffirmation(context: Context) {
        val affirmation = AffirmationManager.getNextAffirmation()

        val openAppIntent = Intent(context, MainActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(
            context,
            401,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentTitle("Affinesta")
            .setContentText(affirmation)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(affirmation)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.notify(NOTIFICATION_ID, notification)
        AffirmationManager.saveLastAffirmationTime()
    }
}
