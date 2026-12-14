package com.affirmations.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.affirmations.AffirmationManager

class PauseActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PAUSE_DAY = "pause_day"
        const val ACTION_PAUSE_HOURS = "pause_hours"
        const val ACTION_PAUSE_FOR_WHILE = "pause_while"
        const val ACTION_RESUME_NOW = "resume_now"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            ACTION_PAUSE_DAY -> {
                AffirmationManager.pauseForDay()
            }
            ACTION_PAUSE_HOURS -> {
                val hours = intent.getIntExtra("hours", 2)
                AffirmationManager.pauseForHours(hours)
            }
            ACTION_PAUSE_FOR_WHILE -> {
                AffirmationManager.pauseForHours(2)
            }
            ACTION_RESUME_NOW -> {
                AffirmationManager.resumeNow()
            }
        }
    }
}
