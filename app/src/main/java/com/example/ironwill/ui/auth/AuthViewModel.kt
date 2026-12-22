package com.example.ironwill.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.data.worker.WorkoutSyncWorker
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.repository.AuthRepository
import com.example.ironwill.domain.usecase.ObserveAuthStateUseCase
import com.example.ironwill.domain.usecase.ResendVerificationEmailUseCase
import com.example.ironwill.domain.usecase.ResetPasswordUseCase
import com.example.ironwill.domain.usecase.SignInWithEmailUseCase
import com.example.ironwill.domain.usecase.SignInWithGoogleUseCase
import com.example.ironwill.domain.usecase.SignOutUseCase
import com.example.ironwill.domain.usecase.SignUpWithEmailUseCase
import com.example.ironwill.domain.usecase.VerifyEmailOtpUseCase
import com.example.ironwill.ui.home.ActiveWorkoutManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val signInWithEmailUseCase: SignInWithEmailUseCase,
    private val signUpWithEmailUseCase: SignUpWithEmailUseCase,
    private val resendVerificationEmailUseCase: ResendVerificationEmailUseCase,
    private val verifyEmailOtpUseCase: VerifyEmailOtpUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val observeAuthStateUseCase: ObserveAuthStateUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _verifyEmailUiState = MutableStateFlow(VerifyEmailUiState())
    val verifyEmailUiState: StateFlow<VerifyEmailUiState> = _verifyEmailUiState.asStateFlow()

    val authState: StateFlow<AuthState> = observeAuthStateUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AuthState.Loading)

    fun signIn(email: String, password: String, context: Context? = null) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = signInWithEmailUseCase(email, password)
            result.fold(
                onSuccess = {
                    context?.let { WorkoutSyncWorker.enqueue(it) }
                    _uiState.value = AuthUiState.Success()
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(error.message ?: "Authentication failed")
                }
            )
        }
    }

    fun signUp(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = signUpWithEmailUseCase(email, password, fullName)
            result.fold(
                onSuccess = { user ->
                    if (user.id.isNotBlank() || authState.value is AuthState.Authenticated) {
                        _uiState.value = AuthUiState.Success()
                    } else {
                        _verifyEmailUiState.value = VerifyEmailUiState()
                        _uiState.value = AuthUiState.PendingVerification(email.trim())
                    }
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(error.message ?: "Sign up failed")
                }
            )
        }
    }

    fun resendVerificationEmail(email: String) {
        if (_verifyEmailUiState.value.cooldownSeconds > 0 || _verifyEmailUiState.value.isBusy) return

        viewModelScope.launch {
            _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                isResending = true,
                errorMessage = null,
                feedbackMessage = null
            )

            val result = resendVerificationEmailUseCase(email)
            result.fold(
                onSuccess = {
                    _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                        isResending = false,
                        feedbackMessage = "Verification email sent successfully!",
                        cooldownSeconds = 60
                    )
                    startCooldownTimer()
                },
                onFailure = { error ->
                    _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                        isResending = false,
                        errorMessage = error.message ?: "Failed to resend verification email."
                    )
                }
            )
        }
    }

    private fun startCooldownTimer() {
        viewModelScope.launch {
            while (_verifyEmailUiState.value.cooldownSeconds > 0) {
                delay(1000L)
                _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                    cooldownSeconds = _verifyEmailUiState.value.cooldownSeconds - 1
                )
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = signInWithGoogleUseCase(context)
            result.fold(
                onSuccess = {
                    WorkoutSyncWorker.enqueue(context)
                    _uiState.value = AuthUiState.Success()
                },
                onFailure = { error ->
                    if (error.message?.contains("cancelled", ignoreCase = true) == true) {
                        _uiState.value = AuthUiState.Idle
                    } else {
                        _uiState.value = AuthUiState.Error(error.message ?: "Google Sign-In failed")
                    }
                }
            )
        }
    }

    fun verifyEmailOtp(email: String, code: String, onVerified: () -> Unit) {
        if (_verifyEmailUiState.value.isBusy) return
        viewModelScope.launch {
            _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                isVerifying = true,
                errorMessage = null,
                feedbackMessage = null
            )
            verifyEmailOtpUseCase(email, code).fold(
                onSuccess = {
                    _verifyEmailUiState.value = _verifyEmailUiState.value.copy(isVerifying = false)
                    onVerified()
                },
                onFailure = { error ->
                    _verifyEmailUiState.value = _verifyEmailUiState.value.copy(
                        isVerifying = false,
                        errorMessage = error.message ?: "Invalid or expired verification code."
                    )
                }
            )
        }
    }

    fun resetPassword(email: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = resetPasswordUseCase(email)
            onResult(result)
        }
    }

    fun signOut() {
        ActiveWorkoutManager.clear()
        viewModelScope.launch {
            signOutUseCase()
        }
    }

    fun resetUiState() {
        _uiState.value = AuthUiState.Idle
    }

    companion object {
        fun provideFactory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(
                        signInWithEmailUseCase = SignInWithEmailUseCase(authRepository),
                        signUpWithEmailUseCase = SignUpWithEmailUseCase(authRepository),
                        resendVerificationEmailUseCase = ResendVerificationEmailUseCase(authRepository),
                        verifyEmailOtpUseCase = VerifyEmailOtpUseCase(authRepository),
                        resetPasswordUseCase = ResetPasswordUseCase(authRepository),
                        signInWithGoogleUseCase = SignInWithGoogleUseCase(authRepository),
                        signOutUseCase = SignOutUseCase(authRepository),
                        observeAuthStateUseCase = ObserveAuthStateUseCase(authRepository)
                    ) as T
                }
            }
    }
}
