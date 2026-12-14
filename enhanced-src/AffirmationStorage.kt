package com.affirmations.storage

import android.content.Context
import android.content.SharedPreferences
import com.affirmations.model.AffirmationModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONArray
import org.json.JSONObject

/**
 * Dynamic Affirmation Storage
 * Supports add, edit, delete, import, export
 * Works on any Android 7.0+ device
 */
class AffirmationStorage private constructor(context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: AffirmationStorage? = null

        private const val PREFS_NAME = "affirmations_data"
        private const val KEY_CUSTOM_AFFIRMATIONS = "custom_affirmations"
        private const val KEY_DELETED_IDS = "deleted_affirmation_ids"
        private const val KEY_ORDER = "affirmation_order"
        private const val KEY_USER_SETTINGS = "user_settings"

        fun getInstance(context: Context): AffirmationStorage {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AffirmationStorage(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson: Gson = Gson()

    /** Add new affirmation */
    fun addAffirmation(affirmation: AffirmationModel): Boolean {
        try {
            val existing = getAllAffirmations()
            if (existing.any { it.text.lowercase() == affirmation.text.lowercase() }) {
                return false // Already exists
            }
            val updated = existing.toMutableList()
            updated.add(affirmation)
            saveAllAffirmations(updated)
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /** Edit existing affirmation */
    fun editAffirmation(oldText: String, newText: String): Boolean {
        try {
            val affirmations = getAllAffirmations()
            val index = affirmations.indexOfFirst { it.text == oldText }
            if (index == -1) return false

            affirmations[index].text = newText
            saveAllAffirmations(affirmations)
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /** Delete affirmation */
    fun deleteAffirmation(affirmation: AffirmationModel): Boolean {
        try {
            val affirmations = getAllAffirmations()
            val result = affirmations.removeIf { it.text == affirmation.text }
            if (result) {
                saveAllAffirmations(affirmations)
            }
            return result
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /** Get all affirmations (custom + default) */
    fun getAllAffirmations(): List<AffirmationModel> {
        val json = prefs.getString(KEY_CUSTOM_AFFIRMATIONS, "[]") ?: "[]"
        val type = object : TypeToken<List<AffirmationModel>>() {}.type
        return try {
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    /** Save all affirmations */
    private fun saveAllAffirmations(affirmations: List<AffirmationModel>) {
        val json = gson.toJson(affirmations)
        prefs.edit().putString(KEY_CUSTOM_AFFIRMATIONS, json).apply()
    }

    /** Import from JSON string */
    fun importAffirmations(jsonInput: String): Int {
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            val imported: List<String> = gson.fromJson(jsonInput, type)
            val current = getAllAffirmations().toMutableList()
            var count = 0

            for (text in imported) {
                if (text.isNotBlank() && !current.any { it.text == text }) {
                    current.add(AffirmationModel(text))
                    count++
                }
            }
            saveAllAffirmations(current)
            count
        } catch (e: Exception) {
            0
        }
    }

    /** Export all affirmations as JSON */
    fun exportAffirmationsJson(): String {
        return try {
            gson.toJson(getAllAffirmations())
        } catch (e: Exception) {
            "[]"
        }
    }

    /** Export as plain text (one per line) */
    fun exportAffirmationsPlainText(): String {
        return getAllAffirmations()
            .joinToString("\n") { it.text }
    }

    /** Import from plain text */
    fun importFromPlainText(text: String): Int {
        return try {
            val lines = text.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val current = getAllAffirmations().toMutableList()
            var count = 0

            for (line in lines) {
                if (!current.any { it.text == line }) {
                    current.add(AffirmationModel(line))
                    count++
                }
            }
            saveAllAffirmations(current)
            count
        } catch (e: Exception) {
            0
        }
    }

    /** Clear all custom affirmations */
    fun clearAllCustom() {
        prefs.edit()
            .putString(KEY_CUSTOM_AFFIRMATIONS, "[]")
            .apply()
    }

    /** Get count of custom affirmations */
    fun getCustomCount(): Int {
        return getAllAffirmations().size
    }

    /** Check if affirmation exists */
    fun contains(affirmation: String): Boolean {
        return getAllAffirmations().any { it.text == affirmation }
    }
}