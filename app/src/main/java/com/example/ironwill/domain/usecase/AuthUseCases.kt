package com.example.ironwill.domain.usecase

import android.content.Context
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.model.User
import com.example.ironwill.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class SignInWithEmailUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<User> =
        repository.signInWithEmail(email, password)
}

class SignUpWithEmailUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String, fullName: String? = null): Result<User> =
        repository.signUpWithEmail(email, password, fullName)
}

class ResendVerificationEmailUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> =
        repository.resendVerificationEmail(email)
}

class VerifyEmailOtpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, code: String): Result<Unit> =
        repository.verifyEmailOtp(email, code)
}

class ResetPasswordUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> =
        repository.resetPassword(email)
}

class SignInWithGoogleUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(context: Context): Result<User> =
        repository.signInWithGoogle(context)
}

class SignOutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.signOut()
}

class ObserveAuthStateUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Flow<AuthState> = repository.authState
}
