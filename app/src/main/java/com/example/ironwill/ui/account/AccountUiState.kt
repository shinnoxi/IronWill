package com.example.ironwill.ui.account

import com.example.ironwill.domain.model.UserSettings

data class AccountUiState(
    val userDisplayName: String = "Athlete",
    val userEmail: String = "",
    val userAvatarUrl: String? = null,
    val userSettings: UserSettings = UserSettings(),
    val workoutVideos: List<WorkoutVideoUi> = emptyList(),
    val isLoading: Boolean = false
)
