package com.affirmations.receivers

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.affirmations.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class PauseModeBottomSheet : AppCompatActivity() {

    private var isShowing = false
    private var onComplete: (() -> Unit)? = null

    fun show(onComplete: (() -> Unit)? = null): PauseModeBottomSheet {
        this.onComplete = onComplete
        isShowing = true
        showPauseDialog()
        return this
    }

    private fun showPauseDialog() {
        val dialogBuilder = MaterialAlertDialogBuilder(this)
            .setTitle("Choose Pause Option")
            .setMessage("How long would you like to pause reminders?")

        // Create the layout with pause options
        val pauseOptions = arrayOf(
            "For the day",
            "For 2 hours",
            "For a while",
            "Bedtime mode (until 7 AM)",
            "Immediate resume"
        )

        dialogBuilder.setItems(pauseOptions) { _, which ->
            handlePauseOption(which)
        }

        val dialog = dialogBuilder.show()
        dialog.setCanceledOnTouchOutside(false)
        isShowing = true
    }

    private fun handlePauseOption(which: Int) {
        val context = this

        when (which) {
            0 -> { // For the day
                val pauseReceiver = Intent(context, PauseActionReceiver::class.java)
                pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_DAY
                context.sendBroadcast(pauseReceiver)
                dismissDialog()
            }
            1 -> { // For 2 hours
                val pauseReceiver = Intent(context, PauseActionReceiver::class.java)
                pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_HOURS
                pauseReceiver.putExtra("hours", 2)
                context.sendBroadcast(pauseReceiver)
                dismissDialog()
            }
            2 -> { // For a while (2 hours as well)
                val pauseReceiver = Intent(context, PauseActionReceiver::class.java)
                pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_FOR_WHILE
                context.sendBroadcast(pauseReceiver)
                dismissDialog()
            }
            3 -> { // Bedtime mode
                val pauseReceiver = Intent(context, PauseActionReceiver::class.java)
                pauseReceiver.action = PauseActionReceiver.ACTION_PAUSE_HOURS
                pauseReceiver.putExtra("hours", 11) // Until 7 AM (2 PM - 7 AM = 11 hours)
                context.sendBroadcast(pauseReceiver)
                dismissDialog()
            }
            4 -> { // Immediate resume
                val pauseReceiver = Intent(context, PauseActionReceiver::class.java)
                pauseReceiver.action = PauseActionReceiver.ACTION_RESUME_NOW
                context.sendBroadcast(pauseReceiver)
                dismissDialog()
            }
        }
    }

    private fun dismissDialog() {
        isShowing = false
        finish()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // If dialog is showing and user successfully pauses/resumes, close activity
        if (!hasFocus && isShowing) {
            // Window lost focus, check if we should close
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isShowing = false
    }
}
