package com.affirmations

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar
import kotlin.random.Random

object AffirmationManager {

    private const val PREFS_NAME = "affirmation_prefs"
    private const val KEY_PAUSE_END = "temp_pause_end"
    private const val KEY_LAST_AFFIRMATION = "last_affirmation_time"
    private const val KEY_NEXT_AFFIRMATION = "next_affirmation_time"
    private const val KEY_REMINDERS_ENABLED = "reminders_enabled"

    private var prefs: SharedPreferences? = null
    private var affirmations: Array<String> = emptyArray()

    fun init(context: Context) {
        val appContext = context.applicationContext
        prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        affirmations = appContext.resources.openRawResource(R.raw.affirmations)
            .bufferedReader()
            .use { it.readLines().filter { line -> line.isNotBlank() }.toTypedArray() }
    }

    fun getAffirmationText(id: Int): String? {
        return try {
            affirmations.getOrNull(id)
        } catch (_: Exception) {
            null
        }
    }

    fun getNextAffirmation(): String {
        val preferences = prefs ?: return "Tap start to begin"
        if (affirmations.isEmpty()) return "All is Well."

        val now = System.currentTimeMillis()

        val pauseUntil = getPauseUntil()
        if (pauseUntil > now) {
            return "⏸️ Reminders paused\nResume in: ${formatRemainingTime(pauseUntil)}"
        }

        if (isNightTime(now)) {
            return "🌙 Bedtime Mode Active\nStay calm. Rest well.\nTomorrow, fresh affirmations await."
        }

        val todayKey = getTodayKey()
        val used = preferences.getStringSet(todayKey, emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        if (used.size >= affirmations.size) {
            used.clear()
        }

        val available = affirmations.indices
            .filter { it.toString() !in used }

        val selectedIndex = available.random(Random)
        used.add(selectedIndex.toString())

        preferences.edit()
            .putStringSet(todayKey, used)
            .apply()

        return affirmations[selectedIndex]
    }

    fun saveLastAffirmationTime(time: Long = System.currentTimeMillis()) {
        prefs?.edit()?.putLong(KEY_LAST_AFFIRMATION, time)?.apply()
    }

    fun getLastAffirmationTime(): Long {
        return prefs?.getLong(KEY_LAST_AFFIRMATION, 0L) ?: 0L
    }

    fun saveNextAffirmationTime(time: Long) {
        prefs?.edit()?.putLong(KEY_NEXT_AFFIRMATION, time)?.apply()
    }

    fun getNextAffirmationTime(): Long {
        return prefs?.getLong(KEY_NEXT_AFFIRMATION, 0L) ?: 0L
    }

    fun clearNextAffirmationTime() {
        prefs?.edit()?.remove(KEY_NEXT_AFFIRMATION)?.apply()
    }

    fun setRemindersEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_REMINDERS_ENABLED, enabled)?.apply()
    }

    fun areRemindersEnabled(): Boolean {
        val preferences = prefs ?: return false

        if (preferences.contains(KEY_REMINDERS_ENABLED)) {
            return preferences.getBoolean(KEY_REMINDERS_ENABLED, false)
        }

        // Upgrade compatibility: recognise reminders enabled in older versions.
        return getNextAffirmationTime() > System.currentTimeMillis()
    }

    private fun getTodayKey(): String {
        val calendar = Calendar.getInstance()
        return "used_${calendar.get(Calendar.YEAR)}_${calendar.get(Calendar.MONTH)}_${calendar.get(Calendar.DAY_OF_MONTH)}"
    }

    fun pauseForDay() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        setPauseUntil(calendar.timeInMillis)
    }

    fun pauseForHours(hours: Int) {
        setPauseUntil(
            System.currentTimeMillis() + hours.coerceAtLeast(1) * 60 * 60 * 1000L
        )
    }

    fun pauseUntilMorning() {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 7)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        setPauseUntil(calendar.timeInMillis)
    }

    private fun setPauseUntil(time: Long) {
        prefs?.edit()?.putLong(KEY_PAUSE_END, time)?.apply()
    }

    fun resumeNow() {
        prefs?.edit()?.remove(KEY_PAUSE_END)?.apply()
    }

    fun getPauseUntil(): Long {
        return prefs?.getLong(KEY_PAUSE_END, 0L) ?: 0L
    }

    fun isCurrentlyPaused(): Boolean {
        return getPauseUntil() > System.currentTimeMillis()
    }

    fun isNightTime(now: Long = System.currentTimeMillis()): Boolean {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 7
    }

    fun getNextBedtimeEnd(now: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, 7)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        return calendar.timeInMillis
    }

    private fun formatRemainingTime(endTime: Long): String {
        val remaining = (endTime - System.currentTimeMillis()).coerceAtLeast(0)
        val hours = remaining / 3_600_000
        val minutes = (remaining % 3_600_000) / 60_000

        return when {
            hours > 0 -> "$hours hours $minutes minutes"
            minutes > 0 -> "$minutes minutes"
            else -> "less than a minute"
        }
    }
}
