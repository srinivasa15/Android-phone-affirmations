package com.affirmations

import android.content.Context
import android.content.SharedPreferences

object AffirmationManager {

    private const val PREFS_NAME = "affirmation_prefs"
    private const val KEY_USED_TODAY = "used_today"
    private const val KEY_USED_HOUR = "used_hour"
    private const val KEYTEMP_PAUSE_END = "temp_pause_end"

    private val ALL_AFFIRMATIONS = intArrayOf(
        R.string.affirmation_1,
        R.string.affirmation_2,
        R.string.affirmation_3,
        R.string.affirmation_4,
        R.string.affirmation_5,
        R.string.affirmation_6,
        R.string.affirmation_7,
        R.string.affirmation_8,
        R.string.affirmation_9,
        R.string.affirmation_10,
        R.string.affirmation_11,
        R.string.affirmation_12,
        R.string.affirmation_13,
        R.string.affirmation_14,
        R.string.affirmation_15,
        R.string.affirmation_16,
        R.string.affirmation_17,
        R.string.affirmation_18,
        R.string.affirmation_19,
        R.string.affirmation_20,
        R.string.affirmation_21,
        R.string.affirmation_22,
        R.string.affirmation_23,
        R.string.affirmation_24,
        R.string.affirmation_25,
        R.string.affirmation_26,
        R.string.affirmation_27,
        R.string.affirmation_28,
        R.string.affirmation_29,
        R.string.affirmation_30,
        R.string.affirmation_31,
        R.string.affirmation_32,
        R.string.affirmation_33,
        R.string.affirmation_34,
        R.string.affirmation_35,
        R.string.affirmation_36,
        R.string.affirmation_37,
        R.string.affirmation_38,
        R.string.affirmation_39,
        R.string.affirmation_40,
        R.string.affirmation_41,
        R.string.affirmation_42,
        R.string.affirmation_43,
        R.string.affirmation_44,
        R.string.affirmation_45,
        R.string.affirmation_46,
        R.string.affirmation_47,
        R.string.affirmation_48,
        R.string.affirmation_49,
        R.string.affirmation_50,
        R.string.affirmation_51,
        R.string.affirmation_52,
        R.string.affirmation_53
    )

    private var context: Context? = null
    private var prefs: SharedPreferences? = null

    fun init(c: Context) {
        context = c
        prefs = c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getAffirmationText(id: Int): String? {
        return context?.getString(id)
    }

    fun getNextAffirmation(): String {
        if (context == null || prefs == null) return "Tap start to begin"

        val now = System.currentTimeMillis()
        val tonightEnd = getTonightMidnight(now, 7) // 7 AM next day

        // Check if directly paused
        val pauseUntil = prefs?.getLong(KEYTEMP_PAUSE_END, 0) ?: 0
        if (pauseUntil > now) {
            val pauseDuration = (pauseUntil - now) / (1000 * 60 * 60 * 24)
            return "⏸️ Paused for ${pauseDuration} day${if (pauseDuration > 1) "s" else ""}\n" +
                   "Resume in: ${formatRemainingTime(pauseUntil)}"
        }

        // Check if in bedtime mode (10 PM to 7 AM)
        val isBedtimeMode = isNightTime(now)
        if (isBedtimeMode) {
            return "🌙 Bedtime Mode Active\n" +
                   "Stay calm. Rest well. \n" +
                   "Tomorrow, fresh affirmations await."
        }

        // Check if day-paused
        val todayKey = getTodayKey()
        val usedToday = prefs?.getStringSet(todayKey, emptySet()) ?: emptySet()
        val usedTodayCount = usedToday.size

        if (usedTodayCount >= ALL_AFFIRMATIONS.size) {
            // Reset for tomorrow
            prefs?.edit()?.putStringSet(todayKey, emptySet())?.apply()
            return getUniquelyRandomAffirmation(now)
        }

        // Get uniquely random affirmation (no duplicates within the same hour)
        return getUniquelyRandomAffirmation(now)
    }

    private fun getUniquelyRandomAffirmation(now: Long): String {
        val randomAffirmation = getRandomAffirmation()

        // Try to find an unused one
        val attempts = 0
        var usedAffirmationId = -1

        for (i in 1..10) {
            randomAffirmation.shuffle()
            usedAffirmationId = getRandomAffirmation().nextInt(ALL_AFFIRMATIONS.size)

            val todayKey = getTodayKey()
            val usedToday = prefs?.getStringSet(todayKey, emptySet()) ?: emptySet()

            if (!usedToday.contains(usedAffirmationId)) {
                break
            }
        }

        val finalId = randomAffirmation.nextInt(ALL_AFFIRMATIONS.size)
        val usedToday = prefs?.getStringSet(getTodayKey(), emptySet()) ?: emptySet()

        if (!usedToday.contains(finalId)) {
            addToUsed(finalId)
            return getAffirmationText(ALL_AFFIRMATIONS[finalId]) ?: "All is Well."
        }

        addToUsed(finalId)
        return getAffirmationText(ALL_AFFIRMATIONS[finalId]) ?: "All is Well."
    }

    private fun getRandomAffirmation(): java.util.Random {
        return java.util.Random()
    }

    private fun getTodayKey(): String {
        val calendar = java.util.Calendar.getInstance()
        return "used_${calendar.get(java.util.Calendar.YEAR)}_${calendar.get(java.util.Calendar.MONTH)}_${calendar.get(java.util.Calendar.DAY_OF_MONTH)}"
    }

    private fun addToUsed(affirmationId: Int) {
        val todayKey = getTodayKey()
        val currentUsed = prefs?.getStringSet(todayKey, emptySet())?.toMutableSet() ?: mutableSetOf()
        currentUsed.add(affirmationId)
        prefs?.edit()?.putStringSet(todayKey, currentUsed)?.apply()
    }

    private fun isNightTime(now: Long): Boolean {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = now
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = calendar.get(java.util.Calendar.MINUTE)
        return if (hour >= 22 || hour < 7) {
            // Between 10 PM and 7 AM (inclusive)
            true
        } else {
            false
        }
    }

    private fun getTonightMidnight(now: Long, startHour: Int): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(java.util.Calendar.HOUR_OF_DAY, startHour)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun formatRemainingTime(endTime: Long): String {
        val now = System.currentTimeMillis()
        val remainingMs = endTime - now

        when {
            remainingMs < 0 -> return "now"
            remainingMs < 60_000 -> return "${(remainingMs / 1000).toInt()} seconds"
            remainingMs < 60_000 * 60 -> return "${(remainingMs / 1000 / 60).toInt()} minutes"
            remainingMs < 60_000 * 60 * 24 -> return "${(remainingMs / 1000 / 60 / 60).toInt()} hours"
            else -> return "${(remainingMs / 1000 / 60 / 60 / 24).toInt()} days"
        }
    }

    // Pause functions
    fun pauseForDay() {
        val now = System.currentTimeMillis()
        prefs?.edit()?.putLong(KEYTEMP_PAUSE_END, tomorrowMidnight(now))?.apply()
    }

    fun pauseForHours(hours: Int) {
        val now = System.currentTimeMillis()
        prefs?.edit()?.putLong(KEYTEMP_PAUSE_END, now + (hours * 60 * 60 * 1000L))?.apply()
    }

    fun resumeNow() {
        prefs?.edit()?.remove(KEYTEMP_PAUSE_END)?.apply()
    }

    private fun tomorrowMidnight(now: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    fun isCurrentlyPaused(): Boolean {
        val now = System.currentTimeMillis()
        val pauseUntil = prefs?.getLong(KEYTEMP_PAUSE_END, 0) ?: 0
        return pauseUntil > now
    }
}
