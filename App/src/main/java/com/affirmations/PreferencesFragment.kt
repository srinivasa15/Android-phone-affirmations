package com.affirmations

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.affirmations.databinding.ActivityPreferencesBinding
import com.affirmations.receivers.PauseActionReceiver
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class PreferencesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPreferencesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        AffirmationManager.init(this)
        setupPauseOptions()
        updateReminderWindowText()
    }

    private fun setupPauseOptions() {
        binding.reminderWindowCard.setOnClickListener {
            showReminderWindowPicker()
        }

        binding.pauseForDayCard.setOnClickListener {
            sendPauseAction(PauseActionReceiver.ACTION_PAUSE_DAY)
        }

        binding.pauseForHoursCard.setOnClickListener {
            sendPauseAction(
                PauseActionReceiver.ACTION_PAUSE_HOURS,
                hours = 2
            )
        }

        binding.pauseForWhileCard.setOnClickListener {
            showPauseDurationOptions()
        }

        binding.resumeNowCard.setOnClickListener {
            sendPauseAction(PauseActionReceiver.ACTION_RESUME_NOW)
        }
    }

    private fun showReminderWindowPicker() {
        val currentStart = ReminderScheduler.getWindowStart(this)
        val currentEnd = ReminderScheduler.getWindowEnd(this)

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
                            updateReminderWindowText()
                            Toast.makeText(
                                this,
                                "Daily reminder window updated",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    currentEnd / 60,
                    currentEnd % 60,
                    false
                ).apply {
                    setTitle("When should reminders stop?")
                    show()
                }
            },
            currentStart / 60,
            currentStart % 60,
            false
        ).apply {
            setTitle("When should reminders start?")
            show()
        }
    }

    private fun updateReminderWindowText() {
        val start = ReminderScheduler.getWindowStart(this)
        val end = ReminderScheduler.getWindowEnd(this)

        binding.reminderWindowSummary.text =
            if (ReminderScheduler.isWindowConfigured(this)) {
                "Daily reminders: ${formatMinutes(start)} – ${formatMinutes(end)}"
            } else {
                "Tap to configure your daily reminder hours"
            }
    }

    private fun formatMinutes(minutes: Int): String {
        val hour = minutes / 60
        val minute = minutes % 60
        val suffix = if (hour < 12) "AM" else "PM"
        val displayHour = when (val value = hour % 12) {
            0 -> 12
            else -> value
        }
        return String.format(
            java.util.Locale.getDefault(),
            "%d:%02d %s",
            displayHour,
            minute,
            suffix
        )
    }

    private fun showPauseDurationOptions() {
        showCustomDurationPicker()
    }

    private fun showCustomDurationPicker() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 12, 32, 8)
            gravity = android.view.Gravity.CENTER
        }

        val hoursPicker = NumberPicker(this).apply {
            minValue = 0
            maxValue = 23
            value = 1
            wrapSelectorWheel = false
            contentDescription = "Hours"
        }

        val minutesPicker = NumberPicker(this).apply {
            minValue = 0
            maxValue = 59
            value = 0
            wrapSelectorWheel = false
            contentDescription = "Minutes"
        }

        container.addView(
            hoursPicker,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        container.addView(
            minutesPicker,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Custom pause duration")
            .setMessage("Select hours and minutes.")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Start pause") { _, _ ->
                val totalMinutes =
                    hoursPicker.value * 60 + minutesPicker.value

                if (totalMinutes < 1) {
                    Toast.makeText(
                        this,
                        "Please choose at least one minute.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    sendCustomPause(totalMinutes)
                }
            }
            .show()
    }

    private fun sendCustomPause(minutes: Int) {
        sendPauseAction(
            PauseActionReceiver.ACTION_PAUSE_FOR_WHILE,
            durationMinutes = minutes
        )
    }

    private fun sendPauseAction(
        action: String,
        hours: Int? = null,
        durationMinutes: Int? = null
    ) {
        val pauseIntent = Intent(this, PauseActionReceiver::class.java).apply {
            this.action = action

            hours?.let {
                putExtra(PauseActionReceiver.EXTRA_HOURS, it)
            }

            durationMinutes?.let {
                putExtra(PauseActionReceiver.EXTRA_DURATION_MINUTES, it)
            }
        }

        sendBroadcast(pauseIntent)
        finish()
    }
}
