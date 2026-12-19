package com.example.ironwill.domain.repository

import com.example.ironwill.domain.model.UserSettings
import com.example.ironwill.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    suspend fun updateWeightUnit(unit: WeightUnit)
    suspend fun updateDefaultRestTimer(seconds: Int)
    suspend fun updateNotificationsEnabled(enabled: Boolean)
}
