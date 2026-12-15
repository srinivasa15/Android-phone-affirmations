package com.affirmations

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var currentAffirmationText: TextView
    private lateinit var nextReminderText: TextView
    private lateinit var pauseButton: Button
    private lateinit var startButton: Button
    private lateinit var showFirstButton: Button

    private var remindersEnabled = false
    private var reminderTimer: CountDownTimer? = null

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        AffirmationManager.init(this)

        // Stop the previous Handler-based reminder service.
        stopService(Intent(this, AffirmationService::class.java))

        statusText = findViewById(R.id.statusText)
        currentAffirmationText = findViewById(R.id.currentAffirmation)
        nextReminderText = findViewById(R.id.nextReminder)
        pauseButton = findViewById(R.id.pauseButton)
        startButton = findViewById(R.id.startButton)
        showFirstButton = findViewById(R.id.showFirstButton)

        remindersEnabled = AffirmationManager.areRemindersEnabled()

        updateRemindersStatus()
        showNextAffirmation()

        pauseButton.setOnClickListener {
            startActivity(Intent(this, PreferencesActivity::class.java))
        }

        startButton.setOnClickListener {
            if (remindersEnabled) {
                stopReminders()
            } else {
                checkNotificationPermissionAndStart()
            }
        }

        showFirstButton.setOnClickListener {
            showNextAffirmation()
        }
    }

    override fun onResume() {
        super.onResume()

        AffirmationManager.init(this)

        // Ensure an old version's foreground service cannot run alongside alarms.
        stopService(Intent(this, AffirmationService::class.java))

        remindersEnabled = AffirmationManager.areRemindersEnabled()

        if (remindersEnabled && ReminderScheduler.isWindowConfigured(this)) {
            ReminderScheduler.scheduleNext(this)
        }

        updateRemindersStatus()
        updateTimeline()
    }

    private fun checkNotificationPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_CODE
            )
        } else {
            configureWindowAndStart()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == NOTIFICATION_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                configureWindowAndStart()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission is required for reminders",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun configureWindowAndStart() {
        if (ReminderScheduler.isWindowConfigured(this)) {
            activateReminders()
            return
        }

        Toast.makeText(
            this,
            "Choose when Affinesta should send your daily affirmations",
            Toast.LENGTH_LONG
        ).show()

        TimePickerDialog(
            this,
            { _, startHour, startMinute ->
                val start = startHour * 60 + startMinute

                TimePickerDialog(
                    this,
                    endTimeSelection@{ _, endHour, endMinute ->
                        val end = endHour * 60 + endMinute

                        if (end <= start) {
                            Toast.makeText(
                                this,
                                "End time must be later than start time",
                                Toast.LENGTH_LONG
                            ).show()
                            return@endTimeSelection
                        }

                        if (ReminderScheduler.saveWindow(this, start, end)) {
                            activateReminders()
                        }
                    },
                    22,
                    0,
                    false
                ).apply {
                    setTitle("When should reminders stop?")
                    show()
                }
            },
            8,
            0,
            false
        ).apply {
            setTitle("When should reminders start?")
            show()
        }
    }

    private fun activateReminders() {
        AffirmationManager.init(this)
        AffirmationManager.setRemindersEnabled(true)

        remindersEnabled = true
        ReminderScheduler.scheduleNext(this)

        updateRemindersStatus()
        updateTimeline()

        Toast.makeText(
            this,
            "Affinesta reminders activated",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun stopReminders() {
        AffirmationManager.setRemindersEnabled(false)
        ReminderScheduler.cancel(this)
        AffirmationManager.clearNextAffirmationTime()

        remindersEnabled = false
        reminderTimer?.cancel()
        reminderTimer = null

        updateRemindersStatus()
        updateTimeline()

        Toast.makeText(
            this,
            "Reminders stopped",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateRemindersStatus() {
        if (remindersEnabled) {
            statusText.text = "✓ Reminders Active"
            startButton.text = "Stop Reminders"
        } else {
            statusText.text = "○ Reminders Paused"
            startButton.text = "Start Reminders"
        }
    }

    private fun updateTimeline() {
        reminderTimer?.cancel()
        reminderTimer = null

        updateTimelineText()

        if (!remindersEnabled) return

        val nextTime = AffirmationManager.getNextAffirmationTime()
        val remaining = nextTime - System.currentTimeMillis()

        if (remaining > 0) {
            reminderTimer = object : CountDownTimer(remaining, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    updateTimelineText()
                }

                override fun onFinish() {
                    updateTimelineText()
                }
            }.start()
        }
    }

    private fun updateTimelineText() {
        val lastTime = AffirmationManager.getLastAffirmationTime()
        val nextTime = AffirmationManager.getNextAffirmationTime()

        val lastText = if (lastTime > 0L) {
            formatTime(lastTime)
        } else {
            "Not yet sent"
        }

        val nextText = if (!remindersEnabled) {
            "Reminders are stopped"
        } else if (nextTime > 0L) {
            formatTime(nextTime)
        } else {
            "Scheduling..."
        }

        val countdownText = if (remindersEnabled && nextTime > 0L) {
            val remaining = (nextTime - System.currentTimeMillis()).coerceAtLeast(0L)
            val hours = remaining / 3_600_000
            val minutes = (remaining % 3_600_000) / 60_000
            val seconds = (remaining % 60_000) / 1000

            if (hours > 0) {
                "$hours hr $minutes min $seconds sec"
            } else {
                "$minutes min $seconds sec"
            }
        } else {
            "—"
        }

        nextReminderText.text =
            "Last affirmation: $lastText\n" +
            "Next affirmation: $nextText\n" +
            "Time remaining: $countdownText"
    }

    private fun formatTime(time: Long): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(Date(time))
    }

    private fun showNextAffirmation() {
        currentAffirmationText.text = AffirmationManager.getNextAffirmation()
    }

    override fun onDestroy() {
        reminderTimer?.cancel()
        super.onDestroy()
    }
}
