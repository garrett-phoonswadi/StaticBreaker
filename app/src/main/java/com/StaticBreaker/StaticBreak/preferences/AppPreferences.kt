package com.StaticBreaker.StaticBreak.preferences

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// Helper class to store only the data we need (we can't save Android Icons to disk easily)
data class Schedule(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)

data class BlockedAppConfig(
    val packageName: String,
    val isBlocked: Boolean,
    val schedules: List<Schedule> = emptyList() // Use a list of schedules instead of a single one
)

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sleep_aid_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // Key used to store the JSON string of our list
    private val BLOCKED_APPS_KEY = "blocked_apps_list"
    private val MASTER_TOGGLE_KEY = "master_toggle_enabled"
    private val STRICT_MODE_KEY = "strict_mode_enabled"
    private val STRICT_MODE_WARNING_SUPPRESSED_KEY = "strict_mode_warning_suppressed"

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(MASTER_TOGGLE_KEY, enabled).apply()
    }

    fun isServiceEnabled(): Boolean {
        return prefs.getBoolean(MASTER_TOGGLE_KEY, true) // ON by default
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(STRICT_MODE_KEY, enabled).apply()
    }

    fun isStrictModeEnabled(): Boolean {
        return prefs.getBoolean(STRICT_MODE_KEY, false)
    }

    fun setStrictModeWarningSuppressed(suppressed: Boolean) {
        prefs.edit().putBoolean(STRICT_MODE_WARNING_SUPPRESSED_KEY, suppressed).apply()
    }

    fun isStrictModeWarningSuppressed(): Boolean {
        return prefs.getBoolean(STRICT_MODE_WARNING_SUPPRESSED_KEY, false)
    }

    fun saveAppConfigs(configs: List<BlockedAppConfig>) {
        val jsonString = gson.toJson(configs)
        prefs.edit().putString(BLOCKED_APPS_KEY, jsonString).apply()
    }

    fun getAppConfigs(): List<BlockedAppConfig> {
        val jsonString = prefs.getString(BLOCKED_APPS_KEY, null) ?: return emptyList()
        val type = object : TypeToken<List<BlockedAppConfig>>() {}.type
        return gson.fromJson(jsonString, type)
    }
}
