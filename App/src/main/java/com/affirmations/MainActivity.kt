package com.affirmations

import android.Manifest
import android.app.ActivityManager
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

    private var isServiceRunning = false
    private var reminderTimer: CountDownTimer? = null

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        AffirmationManager.init(this)

        statusText = findViewById(R.id.statusText)
        currentAffirmationText = findViewById(R.id.currentAffirmation)
        nextReminderText = findViewById(R.id.nextReminder)
        pauseButton = findViewById(R.id.pauseButton)
        startButton = findViewById(R.id.startButton)
        showFirstButton = findViewById(R.id.showFirstButton)

        updateRemindersStatus()
        showNextAffirmation()

        pauseButton.setOnClickListener {
            startActivity(Intent(this, PreferencesActivity::class.java))
        }

        startButton.setOnClickListener {
            if (isServiceRunning) {
                stopRemindersService()
            } else {
                checkNotificationPermissionAndStartService()
            }
        }

        showFirstButton.setOnClickListener {
            showNextAffirmation()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshRemindersServiceStatus()

        if (AffirmationManager.areRemindersEnabled() && !isServiceRunning) {
            val notificationPermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (notificationPermissionGranted) {
                startRemindersService()
            }
        }
    }

    private fun refreshRemindersServiceStatus() {
        val activityManager =
            getSystemService(ACTIVITY_SERVICE) as ActivityManager

        isServiceRunning = activityManager
            .getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == AffirmationService::class.java.name }

        updateRemindersStatus()
        updateTimeline()
    }

    private fun checkNotificationPermissionAndStartService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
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
                startRemindersService()
            }
        } else {
            startRemindersService()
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
                startRemindersService()
            } else {
                Toast.makeText(
                    this,
                    "Notification permission is required for reminders",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun startRemindersService() {
        AffirmationManager.setRemindersEnabled(true)
        AffirmationService.startService(this)

        isServiceRunning = true
        updateRemindersStatus()
        updateTimeline()
    }

    private fun updateRemindersStatus() {
        if (isServiceRunning) {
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

        if (!isServiceRunning) return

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

        val nextText = if (!isServiceRunning) {
            "Reminders are stopped"
        } else if (nextTime > 0L) {
            formatTime(nextTime)
        } else {
            "Scheduling..."
        }

        val countdownText = if (isServiceRunning && nextTime > 0L) {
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
        val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
        return formatter.format(Date(time))
    }

    private fun stopRemindersService() {
        AffirmationManager.setRemindersEnabled(false)
        AffirmationService.stopService(this)

        isServiceRunning = false
        reminderTimer?.cancel()
        reminderTimer = null

        AffirmationManager.clearNextAffirmationTime()

        updateRemindersStatus()
        updateTimeline()

        Toast.makeText(
            this,
            "Reminders stopped",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun showNextAffirmation() {
        val affirmation = AffirmationManager.getNextAffirmation()
        currentAffirmationText.text = affirmation
    }

    override fun onDestroy() {
        reminderTimer?.cancel()
        super.onDestroy()
    }
}
