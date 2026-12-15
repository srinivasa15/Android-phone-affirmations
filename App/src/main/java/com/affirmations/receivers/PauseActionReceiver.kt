package com.affirmations.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.affirmations.AffirmationManager
import com.affirmations.ReminderScheduler

class PauseActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PAUSE_DAY = "pause_day"
        const val ACTION_PAUSE_HOURS = "pause_hours"
        const val ACTION_PAUSE_FOR_WHILE = "pause_while"
        const val ACTION_RESUME_NOW = "resume_now"

        const val EXTRA_HOURS = "hours"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        val appContext = context.applicationContext
        AffirmationManager.init(appContext)

        when (intent.action) {
            ACTION_PAUSE_DAY -> {
                AffirmationManager.pauseForDay()
            }

            ACTION_PAUSE_HOURS -> {
                val hours = intent.getIntExtra(EXTRA_HOURS, 2)
                AffirmationManager.pauseForHours(hours.coerceAtLeast(1))
            }

            ACTION_PAUSE_FOR_WHILE -> {
                val minutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 60)
                    .coerceAtLeast(1)

                AffirmationManager.setPauseUntil(
                    System.currentTimeMillis() + minutes * 60_000L
                )
            }

            ACTION_RESUME_NOW -> {
                AffirmationManager.resumeNow()
            }

            else -> return
        }

        // Reschedule only. Never display an affirmation from a pause action.
        ReminderScheduler.scheduleNext(appContext)
    }
}
