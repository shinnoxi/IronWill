package com.example.ironwill.ui.account

import com.example.ironwill.domain.model.UserSettings

data class AccountUiState(
    val userDisplayName: String = "Alex Morgan",
    val userEmail: String = "alex.morgan@example.com",
    val userSettings: UserSettings = UserSettings(),
    val workoutVideos: List<WorkoutVideoUi> = emptyList(),
    val isLoading: Boolean = false
)
