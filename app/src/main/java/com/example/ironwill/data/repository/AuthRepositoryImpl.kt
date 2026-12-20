package com.example.ironwill.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.ironwill.BuildConfig
import com.example.ironwill.data.remote.SupabaseClientProvider
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.model.User
import com.example.ironwill.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepositoryImpl(
    private val auth: Auth = SupabaseClientProvider.client.auth
) : AuthRepository {

    override val authState: Flow<AuthState> = auth.sessionStatus.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> {
                val userInfo = status.session.user
                AuthState.Authenticated(
                    User(
                        id = userInfo?.id ?: "",
                        email = userInfo?.email ?: "",
                        fullName = userInfo?.userMetadata?.get("full_name")?.toString()?.replace("\"", "")
                    )
                )
            }
            is SessionStatus.Initializing -> AuthState.Loading
            else -> AuthState.Unauthenticated
        }
    }

    override val currentUser: User?
        get() {
            val userInfo = auth.currentUserOrNull() ?: return null
            return User(
                id = userInfo.id,
                email = userInfo.email ?: "",
                fullName = userInfo.userMetadata?.get("full_name")?.toString()?.replace("\"", "")
            )
        }

    override suspend fun signInWithEmail(email: String, password: String): Result<User> {
        return try {
            auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            val user = currentUser ?: return Result.failure(IllegalStateException("User profile not found after sign in"))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String, fullName: String?): Result<User> {
        return try {
            auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                if (!fullName.isNull_or_blank_safe()) {
                    data = buildJsonObject {
                        put("full_name", fullName)
                    }
                }
            }
            val user = currentUser ?: User(id = "", email = email.trim(), fullName = fullName)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun resendVerificationEmail(email: String): Result<Unit> {
        return try {
            auth.resendEmail(OtpType.Email.SIGNUP, email.trim())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun signInWithGoogle(context: Context): Result<User> {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (clientId.isBlank() || clientId == "your_google_web_client_id_here") {
            return Result.failure(
                IllegalStateException("Google Web Client ID is not configured. Please set GOOGLE_WEB_CLIENT_ID in local.properties.")
            )
        }

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(context = context, request = request)
            val credential = result.credential

            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                auth.signInWith(IDToken) {
                    this.idToken = idToken
                    this.provider = Google
                }

                val user = currentUser ?: return Result.failure(IllegalStateException("User profile not found after Google Sign-In"))
                Result.success(user)
            } else {
                Result.failure(IllegalArgumentException("Unsupported credential type received from Google."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Google Sign-In was cancelled."))
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapAuthException(e: Exception): Exception {
        val message = e.message?.lowercase() ?: ""
        return when {
            message.contains("invalid login credentials") || message.contains("email not confirmed") ->
                IllegalArgumentException("Invalid email/password or email is not confirmed.")
            message.contains("user already registered") ->
                IllegalArgumentException("An account with this email already exists.")
            message.contains("rate limit") || message.contains("security purposes") || message.contains("seconds") ->
                IllegalStateException("For security purposes, you can only request this once every 60 seconds.")
            message.contains("network") || message.contains("connect") ->
                IllegalStateException("Network error. Please check your connection.")
            else -> Exception(e.message ?: "Authentication operation failed. Please try again.")
        }
    }

    private fun String?.isNull_or_blank_safe(): Boolean = this == null || this.trim().isEmpty()
}
