package com.example.sleepaid.preferences

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// Helper class to store only the data we need (we can't save Android Icons to disk easily)
data class BlockedAppConfig(
    val packageName: String,
    val isBlocked: Boolean,
    val blockStartHour: Int,
    val blockStartMinute: Int,
    val blockEndHour: Int,
    val blockEndMinute: Int
)

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sleep_aid_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // Key used to store the JSON string of our list
    private val BLOCKED_APPS_KEY = "blocked_apps_list"
    private val MASTER_TOGGLE_KEY = "master_toggle_enabled"

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(MASTER_TOGGLE_KEY, enabled).apply()
    }

    fun isServiceEnabled(): Boolean {
        return prefs.getBoolean(MASTER_TOGGLE_KEY, true) // ON by default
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
