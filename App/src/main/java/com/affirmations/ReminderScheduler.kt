package com.affirmations

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import com.affirmations.receivers.ReminderAlarmReceiver

object ReminderScheduler {

    private const val PREFS_NAME = "affirmation_prefs"
    private const val KEY_WINDOW_CONFIGURED = "reminder_window_configured"
    private const val KEY_WINDOW_START = "reminder_window_start"
    private const val KEY_WINDOW_END = "reminder_window_end"

    private const val INTERVAL_MS = 30 * 60 * 1000L
    private const val ALARM_REQUEST_CODE = 301

    fun isWindowConfigured(context: Context): Boolean {
        return preferences(context).getBoolean(KEY_WINDOW_CONFIGURED, false)
    }

    fun saveWindow(
        context: Context,
        startMinutes: Int,
        endMinutes: Int
    ): Boolean {
        if (startMinutes !in 0..1439 ||
            endMinutes !in 1..1440 ||
            endMinutes <= startMinutes
        ) {
            return false
        }

        preferences(context).edit()
            .putInt(KEY_WINDOW_START, startMinutes)
            .putInt(KEY_WINDOW_END, endMinutes)
            .putBoolean(KEY_WINDOW_CONFIGURED, true)
            .apply()

        scheduleNext(context)
        return true
    }

    fun getWindowStart(context: Context): Int {
        return preferences(context).getInt(KEY_WINDOW_START, 480)
    }

    fun getWindowEnd(context: Context): Int {
        return preferences(context).getInt(KEY_WINDOW_END, 1320)
    }

    fun getNextReminderTime(
        context: Context,
        now: Long = System.currentTimeMillis()
    ): Long {
        if (!isWindowConfigured(context)) return 0L

        val preferences = preferences(context)
        val start = preferences.getInt(KEY_WINDOW_START, 480)
        val end = preferences.getInt(KEY_WINDOW_END, 1320)

        val pauseUntil = preferences.getLong("temp_pause_end", 0L)
        val baseTime = maxOf(now, pauseUntil)

        val calendar = Calendar.getInstance().apply {
            timeInMillis = baseTime
        }

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val dayStart = calendar.timeInMillis
        val windowStart = dayStart + start * 60_000L
        val windowEnd = dayStart + end * 60_000L

        if (baseTime < windowStart) {
            return windowStart
        }

        if (baseTime >= windowEnd) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            return calendar.timeInMillis + start * 60_000L
        }

        val elapsed = baseTime - windowStart
        val intervals = (elapsed / INTERVAL_MS) + 1
        val candidate = windowStart + intervals * INTERVAL_MS

        return if (candidate < windowEnd) {
            candidate
        } else {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            calendar.timeInMillis + start * 60_000L
        }
    }

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        AffirmationManager.init(appContext)

        if (!AffirmationManager.areRemindersEnabled() ||
            !isWindowConfigured(appContext)
        ) {
            cancel(appContext)
            AffirmationManager.clearNextAffirmationTime()
            return
        }

        val nextTime = getNextReminderTime(appContext)

        if (nextTime <= 0L) return

        AffirmationManager.saveNextAffirmationTime(nextTime)

        val alarmManager =
            appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val pendingIntent = alarmPendingIntent(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTime,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                nextTime,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.cancel(alarmPendingIntent(context))
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_REMINDER
        }

        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
