package com.example.ironwill.data.fake

import com.example.ironwill.domain.model.UserSettings
import com.example.ironwill.domain.model.WeightUnit
import com.example.ironwill.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Fake in-memory implementation of SettingsRepository.
 * Why: Allows UI testing and development without requiring actual persistent storage.
 */
class FakeSettingsRepository : SettingsRepository {

    private val _settings = MutableStateFlow(UserSettings())
    private val settingsFlow: Flow<UserSettings> = _settings.asStateFlow()

    override fun observeSettings(): Flow<UserSettings> = settingsFlow

    override suspend fun updateWeightUnit(unit: WeightUnit) {
        _settings.update { it.copy(weightUnit = unit) }
    }

    override suspend fun updateDefaultRestTimer(seconds: Int) {
        _settings.update { it.copy(defaultRestTimerSeconds = seconds) }
    }

    override suspend fun updateNotificationsEnabled(enabled: Boolean) {
        _settings.update { it.copy(isNotificationsEnabled = enabled) }
    }
}
