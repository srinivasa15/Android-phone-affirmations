package com.affirmations

import android.os.Bundle
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.affirmations.databinding.ActivityPreferencesBinding
import com.affirmations.receivers.PauseActionReceiver

class PreferencesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPreferencesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPauseOptions()
    }

    private fun setupPauseOptions() {
        val pauseCard1 = binding.pauseForDayCard
        val pauseCard2 = binding.pauseForHoursCard
        val pauseCard3 = binding.pauseForWhileCard
        val pauseCard4 = binding.bedtimeModeCard
        val resumeCard = binding.resumeNowCard

        pauseCard1.setOnClickListener {
            val pauseReceiver = Intent(this, PauseActionReceiver::class.java)
            pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_DAY
            sendBroadcast(pauseReceiver)
            finish()
        }

        pauseCard2.setOnClickListener {
            val pauseReceiver = Intent(this, PauseActionReceiver::class.java)
            pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_HOURS
            pauseReceiver.putExtra("hours", 2)
            sendBroadcast(pauseReceiver)
            finish()
        }

        pauseCard3.setOnClickListener {
            val pauseReceiver = Intent(this, PauseActionReceiver::class.java)
            pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_FOR_WHILE
            sendBroadcast(pauseReceiver)
            finish()
        }

        pauseCard4.setOnClickListener {
            val pauseReceiver = Intent(this, PauseActionReceiver::class.java)
            pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_HOURS
            pauseReceiver.putExtra("hours", 11) // Until 7 AM
            sendBroadcast(pauseReceiver)
            finish()
        }

        resumeCard.setOnClickListener {
            val pauseReceiver = Intent(this, PauseActionReceiver::class.java)
            pauseReceiver.action = PauseActionReceiver.ACTION_RESUME_NOW
            sendBroadcast(pauseReceiver)
            finish()
        }
    }
}
