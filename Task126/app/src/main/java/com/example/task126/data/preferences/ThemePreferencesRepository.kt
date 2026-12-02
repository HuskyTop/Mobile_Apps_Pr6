package com.example.task126.data.preferences

import android.content.Context
import com.example.task126.data.model.AppThemeMode
import com.example.task126.data.model.SamplingIntervalOption

// Persists user theme choice and monitoring interval in SharedPreferences
class ThemePreferencesRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "device_resource_monitor_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_THEME_MODE = "selected_theme_mode"
        private const val KEY_SAMPLING_INTERVAL = "selected_sampling_interval"
    }

    fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(raw ?: AppThemeMode.SYSTEM.name)
        } catch (_: IllegalArgumentException) {
            AppThemeMode.SYSTEM
        }
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun loadSamplingInterval(): SamplingIntervalOption {
        val raw = prefs.getString(KEY_SAMPLING_INTERVAL, SamplingIntervalOption.NORMAL.name)
        return try {
            SamplingIntervalOption.valueOf(raw ?: SamplingIntervalOption.NORMAL.name)
        } catch (_: IllegalArgumentException) {
            SamplingIntervalOption.NORMAL
        }
    }

    fun saveSamplingInterval(option: SamplingIntervalOption) {
        prefs.edit().putString(KEY_SAMPLING_INTERVAL, option.name).apply()
    }
}