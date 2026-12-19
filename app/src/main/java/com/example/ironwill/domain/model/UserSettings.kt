package com.example.ironwill.domain.model

enum class WeightUnit { KG, LBS }

data class UserSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val defaultRestTimerSeconds: Int = 90,
    val isNotificationsEnabled: Boolean = true
)
