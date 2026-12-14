package com.affirmations

import android.Manifest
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
            checkNotificationPermissionAndStartService()
        }

        showFirstButton.setOnClickListener {
            showNextAffirmation()
        }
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
        val serviceIntent = Intent(this, AffirmationService::class.java)
        startForegroundService(serviceIntent)
        isServiceRunning = true
        updateRemindersStatus()
    }

    private fun updateRemindersStatus() {
        if (isServiceRunning) {
            statusText.text = "✓ Reminders Active"
            startButton.text = "Stop Reminders"
            startButton.setOnClickListener {
                stopRemindersService()
            }
        } else {
            statusText.text = "○ Reminders Paused"
            startButton.text = "Start Reminders"
            startButton.setOnClickListener {
                checkNotificationPermissionAndStartService()
            }
        }
    }

    private fun stopRemindersService() {
        val serviceIntent = Intent(this, AffirmationService::class.java)
        stopService(serviceIntent)
        isServiceRunning = false
        reminderTimer?.cancel()
        updateRemindersStatus()
        Toast.makeText(this, "Reminders stopped", Toast.LENGTH_SHORT).show()
    }

    private fun showNextAffirmation() {
        val affirmation = AffirmationManager.getNextAffirmation()
        currentAffirmationText.text = affirmation

        if (isServiceRunning) {
            nextReminderText.text = "Next reminder tomorrow at 7 AM"
        } else {
            nextReminderText.text = "Start reminders to see your affirmations"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        reminderTimer?.cancel()
    }
}
