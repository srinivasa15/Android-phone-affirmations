package com.affirmations.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.affirmations.AffirmationManager
import com.affirmations.ReminderScheduler

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val appContext = context.applicationContext
                AffirmationManager.init(appContext)

                if (AffirmationManager.areRemindersEnabled() &&
                    ReminderScheduler.isWindowConfigured(appContext)
                ) {
                    ReminderScheduler.scheduleNext(appContext)
                }
            }
        }
    }
}
