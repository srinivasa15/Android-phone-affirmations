package com.affirmations

import android.content.Context
import android.content.SharedPreferences
import com.affirmations.model.AffirmationModel
import com.affirmations.storage.AffirmationStorage

/**
 * Enhanced Affirmation Manager
 * Works on any Android 7.0+ device
 * Combines default affirmations with user-added ones
 */
object EnhancedAffirmationManager {

    private const val PREFS_NAME = "enhanced_affirmation_prefs"
    private const val KEY_LAST_SHOWN = "last_shown_affirmation"
    private const val KEY_HOUR_USED = "hour_used_" // Key prefix

    private var context: Context? = null
    private var prefs: SharedPreferences? = null
    private var storage: AffirmationStorage? = null

    // Default 53 affirmations
    private val DEFAULT_AFFIRMATIONS = listOf(
        "All is Well.",
        "Stay Calm. Keep Smiling.",
        "Keep Going.",
        "I trust my abilities.",
        "I am good enough.",
        "I grow and improve every day.",
        "My potential is limitless.",
        "I am doing my best, and that is enough.",
        "I release fear and self-doubt.",
        "I handle uncertainty with ease.",
        "My thoughts are peaceful and calm.",
        "I let go of what no longer serves me.",
        "I am safe and grounded.",
        "I attract good opportunities.",
        "Things always work out for me.",
        "I am worthy of joy and success.",
        "I welcome abundance into my life.",
        "Today brings fresh possibilities.",
        "My body is strong, healthy, and energized.",
        "Every breath fills me with calm and vitality.",
        "I nourish my body and mind with care.",
        "I feel rested, balanced, and alive.",
        "Healing and strength flow through me.",
        "I attract kind, supportive, and genuine people.",
        "My relationships are built on trust and respect.",
        "I give and receive love effortlessly.",
        "I am surrounded by people who uplift me.",
        "I communicate with warmth and clarity.",
        "Opportunities flow naturally to my career.",
        "My hard work is recognized and rewarded.",
        "I bring value and confidence to everything I do.",
        "I am growing into the leader I want to be.",
        "Right doors open for me at the right time.",
        "Money flows to me easily and consistently.",
        "I am a magnet for financial abundance.",
        "I make smart, confident financial choices.",
        "Wealth and stability are my new normal.",
        "I am open to unexpected income and blessings.",
        "One step closer. Keep moving.",
        "Discipline today, freedom tomorrow.",
        "Don't stop until you're proud.",
        "Small progress is still progress.",
        "Focus on the next right action.",
        "I am stronger than my excuses.",
        "Hard days build stronger versions of me.",
        "Comfort zones don't build empires.",
        "Stay patient, stay hungry, stay consistent.",
        "Every effort counts—keep showing up.",
        "Action cures anxiety. Start now.",
        "I don't wish for it; I work for it.",
        "Future me is thanking me right now.",
        "Lock in. Make today count.",
        "Consistency beats intensity every time."
    )

    fun init(context: Context) {
        this.context = context.applicationContext
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        this.storage = AffirmationStorage.getInstance(context)
    }

    /** Get current affirmation (combines default + user-added) */
    fun getCurrentAffirmation(): String {
        if (context == null) return "Affirmation here..."

        val allAffirmations = getAllAffirmations()
        val hourKey = getCurrentHourKey()

        // Get already used in current hour
        val usedInHour = prefs?.getStringSet(hourKey, emptySet()) ?: emptySet()

        // Find unused affirmation
        val unused = allAffirmations.filter { it !in usedInHour }

        return if (unused.isEmpty()) {
            // Reset for next hour
            prefs?.edit()?.remove(hourKey)?.apply()
            allAffirmations.randomOrNull() ?: "Keep going!"
        } else {
            // Pick random from unused
            val selected = unused.randomOrNull() ?: allAffirmations.first()
            // Mark as used
            prefs?.edit()?.putStringSet(hourKey, (usedInHour + selected).toSet())?.apply()
            selected
        }
    }

    /** Get all affirmations (default + user-added) */
    private fun getAllAffirmations(): List<String> {
        val userAdded = storage?.getAllAffirmations()?.map { it.text } ?: emptyList()
        val combined = DEFAULT_AFFIRMATIONS + userAdded
        val unique = combined.distinct()
        return unique.ifEmpty { DEFAULT_AFFIRMATIONS }
    }

    private fun getCurrentHourKey(): String {
        val calendar = java.util.Calendar.getInstance()
        return "${KEY_HOUR_USED}${calendar.get(java.util.Calendar.YEAR)}_${calendar.get(java.util.Calendar.MONTH)}_${calendar.get(java.util.Calendar.DAY_OF_MONTH)}_${calendar.get(java.util.Calendar.HOUR_OF_DAY)}"
    }

    /** Check if bedtime mode is active (10 PM - 7 AM) */
    fun isBedtimeMode(): Boolean {
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 7
    }

    /** Check if currently paused */
    fun isPaused(): Boolean {
        val now = System.currentTimeMillis()
        val pauseUntil = prefs?.getLong("temp_pause_end", 0) ?: 0
        return pauseUntil > now
    }

    /** Start a new cycle */
    fun resetToday() {
        prefs?.edit()?.clear()?.apply()
    }

    /** Get user affirmations count */
    fun getUserAffirmationCount(): Int {
        return storage?.getCustomCount() ?: 0
    }
}