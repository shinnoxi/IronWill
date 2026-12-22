package com.example.ironwill.domain.repository

import android.content.Context
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val authState: Flow<AuthState>
    val currentUser: User?
    suspend fun signInWithEmail(email: String, password: String): Result<User>
    suspend fun signUpWithEmail(email: String, password: String, fullName: String? = null): Result<User>
    suspend fun resendVerificationEmail(email: String): Result<Unit>
    suspend fun verifyEmailOtp(email: String, code: String): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun updatePassword(newPassword: String): Result<Unit>
    suspend fun signInWithGoogle(context: Context): Result<User>
    suspend fun signOut(): Result<Unit>
}
