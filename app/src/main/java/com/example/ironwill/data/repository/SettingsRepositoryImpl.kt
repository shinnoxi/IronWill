package com.example.ironwill.data.repository

import android.content.Context
import com.example.ironwill.domain.model.UserSettings
import com.example.ironwill.domain.model.WeightUnit
import com.example.ironwill.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepositoryImpl(context: Context) : SettingsRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    private val settingsFlow: Flow<UserSettings> = _settings.asStateFlow()

    override fun observeSettings(): Flow<UserSettings> = settingsFlow

    override suspend fun updateWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_WEIGHT_UNIT, unit.name).apply()
        _settings.update { it.copy(weightUnit = unit) }
    }

    override suspend fun updateDefaultRestTimer(seconds: Int) {
        prefs.edit().putInt(KEY_REST_TIMER, seconds).apply()
        _settings.update { it.copy(defaultRestTimerSeconds = seconds) }
    }

    override suspend fun updateNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
        _settings.update { it.copy(isNotificationsEnabled = enabled) }
    }

    private fun loadSettings(): UserSettings {
        val unitName = prefs.getString(KEY_WEIGHT_UNIT, WeightUnit.KG.name)
        val weightUnit = WeightUnit.entries.firstOrNull { it.name == unitName } ?: WeightUnit.KG
        val restSeconds = prefs.getInt(KEY_REST_TIMER, 90)
        val notifications = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        return UserSettings(
            weightUnit = weightUnit,
            defaultRestTimerSeconds = restSeconds,
            isNotificationsEnabled = notifications
        )
    }

    private companion object {
        const val PREFS_NAME = "ironwill_settings"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_REST_TIMER = "default_rest_timer_seconds"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
    }
}
