package com.affirmations.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.affirmations.R
import com.affirmations.AffirmationService
import com.affirmations.EnhancedAffirmationManager
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.theme.material3.MaterialTextButton

class EnhancedMainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var currentAffirmationText: TextView
    private lateinit var toggleButton: MaterialTextButton
    private lateinit var pauseButton: Button
    private lateinit var manageAffirmationsButton: Button

    private var isServiceRunning = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startRemindersService()
        } else {
            Toast.makeText(this, "Enable notifications for reminders", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_enhanced)

        statusText = findViewById(R.id.statusText)
        currentAffirmationText = findViewById(R.id.currentAffirmation)
        toggleButton = findViewById(R.id.toggleButton)
        pauseButton = findViewById(R.id.pauseButton)
        manageAffirmationsButton = findViewById(R.id.manageAffirmationsButton)

        EnhancedAffirmationManager.init(this)

        updateRemindersStatus()
        showCurrentAffirmation()

        toggleButton.setOnClickListener {
            toggleReminders()
        }

        pauseButton.setOnClickListener {
            val intent = Intent(this, PauseModeDialog::class.java)
            startActivity(intent)
        }

        manageAffirmationsButton.setOnClickListener {
            val intent = Intent(this, AffirmationListActivity::class.java)
            startActivity(intent)
        }
    }

    private fun showCurrentAffirmation() {
        val affirmation = EnhancedAffirmationManager.getCurrentAffirmation()
        currentAffirmationText.text = affirmation
    }

    private fun updateRemindersStatus() {
        runOnUiThread {
            if (isServiceRunning) {
                statusText.text = "✓ Reminders Active"
                toggleButton.text = "Stop"
            } else {
                statusText.text = "○ Reminders Paused"
                toggleButton.text = "Start"
            }
        }
    }

    private fun toggleReminders() {
        if (isServiceRunning) {
            stopRemindersService()
        } else {
            checkNotificationPermissionAndStartService()
        }
    }

    private fun checkNotificationPermissionAndStartService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                startRemindersService()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            startRemindersService()
        }
    }

    private fun startRemindersService() {
        val serviceIntent = Intent(this, AffirmationService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        isServiceRunning = true
        updateRemindersStatus()
        Toast.makeText(this, "Reminders started!", Toast.LENGTH_SHORT).show()
    }

    private fun stopRemindersService() {
        val serviceIntent = Intent(this, AffirmationService::class.java)
        stopService(serviceIntent)
        isServiceRunning = false
        updateRemindersStatus()
        Toast.makeText(this, "Reminders stopped", Toast.LENGTH_SHORT).show()
    }
}