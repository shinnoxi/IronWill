package com.example.ironwill.ui.auth

data class VerifyEmailUiState(
    val isVerifying: Boolean = false,
    val isResending: Boolean = false,
    val cooldownSeconds: Int = 0,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val isBusy: Boolean
        get() = isVerifying || isResending
}
