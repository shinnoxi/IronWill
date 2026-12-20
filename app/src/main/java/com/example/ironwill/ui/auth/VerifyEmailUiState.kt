package com.example.ironwill.ui.auth

data class VerifyEmailUiState(
    val isLoading: Boolean = false,
    val cooldownSeconds: Int = 0,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)
