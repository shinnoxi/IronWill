package com.example.ironwill.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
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
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.util.UUID

class AuthRepositoryImpl(
    private val auth: Auth = SupabaseClientProvider.client.auth
) : AuthRepository {

    override val authState: Flow<AuthState> = auth.sessionStatus.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> {
                val userInfo = status.session.user
                AuthState.Authenticated(extractUserFromMetadata(userInfo))
            }
            is SessionStatus.Initializing -> AuthState.Loading
            else -> AuthState.Unauthenticated
        }
    }

    override val currentUser: User?
        get() {
            val userInfo = auth.currentUserOrNull() ?: return null
            return extractUserFromMetadata(userInfo)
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

    override suspend fun verifyEmailOtp(email: String, code: String): Result<Unit> {
        return try {
            val sanitizedCode = code.replace(" ", "").replace("-", "").replace("\n", "").replace("\r", "").trim()
            auth.verifyEmailOtp(
                type = OtpType.Email.SIGNUP,
                email = email.trim(),
                token = sanitizedCode
            )
            // Sign out after confirming so the user logs in explicitly on the Login screen
            try {
                auth.signOut()
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            auth.resetPasswordForEmail(
                email = email.trim(),
                redirectUrl = "ironwill://reset-password"
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(mapAuthException(e))
        }
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            auth.updateUser {
                password = newPassword
            }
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
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = MessageDigest.getInstance("SHA-256")
                .digest(rawNonce.toByteArray())
                .joinToString("") { "%02x".format(it) }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .setNonce(hashedNonce)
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
                    this.nonce = rawNonce
                }

                val user = currentUser ?: return Result.failure(IllegalStateException("User profile not found after Google Sign-In"))
                Result.success(user)
            } else {
                Result.failure(IllegalArgumentException("Unsupported credential type received from Google."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Google Sign-In was cancelled."))
        } catch (e: NoCredentialException) {
            Result.failure(
                IllegalStateException("No Google account found on this device. Please sign in to a Google account in device Settings and try again.")
            )
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException(e.message ?: "Google Sign-In failed. Check your Google Web Client ID and SHA-1 configuration.")
            )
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

    private fun extractUserFromMetadata(userInfo: UserInfo?): User {
        if (userInfo == null) return User(id = "", email = "")
        val metadata = userInfo.userMetadata
        val name = metadata?.get("full_name")?.toString()?.replace("\"", "")
            ?: metadata?.get("name")?.toString()?.replace("\"", "")
        val avatar = metadata?.get("avatar_url")?.toString()?.replace("\"", "")
            ?: metadata?.get("picture")?.toString()?.replace("\"", "")

        return User(
            id = userInfo.id,
            email = userInfo.email ?: "",
            fullName = name?.takeIf { it.isNotBlank() && it != "null" },
            avatarUrl = avatar?.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    private fun mapAuthException(e: Exception): Exception {
        val raw = e.message.orEmpty()
        val message = raw.lowercase()
        return when {
            message.contains("otp_expired") || message.contains("token_expired") || message.contains("expired") || message.contains("invalid token") ->
                IllegalArgumentException("Verification code has expired or is invalid. Please request a new one.")
            message.contains("no_authorization") || message.contains("valid bearer token") ->
                IllegalStateException("Your reset link session is missing or expired. Please request a new link.")
            message.contains("invalid login credentials") || message.contains("email not confirmed") ->
                IllegalArgumentException("Invalid email/password or email is not confirmed.")
            message.contains("user already registered") ->
                IllegalArgumentException("An account with this email already exists.")
            message.contains("email rate limit") || message.contains("over_email_send_rate_limit") ->
                IllegalStateException("Email send limit reached on Supabase. Please wait or configure custom SMTP in Supabase.")
            message.contains("security purposes") || message.contains("once every") ->
                IllegalStateException("For security purposes, you can only request this once every 60 seconds.")
            message.contains("rate limit") ->
                IllegalStateException("Too many requests. Please wait a moment and try again.")
            message.contains("network") || message.contains("connect") ->
                IllegalStateException("Network error. Please check your connection.")
            message.contains("error sending confirmation email") ->
                IllegalStateException("Could not send verification email. Please check Supabase SMTP settings.")
            else -> {
                // Never expose raw HTTP URLs or request headers to users
                val cleanMessage = raw
                    .substringBefore("\nURL:")
                    .substringBefore(" URL:")
                    .trim()
                    .takeIf { it.isNotBlank() && !it.contains("Headers:") && !it.contains("Http Method:") }
                Exception(cleanMessage ?: "Authentication operation failed. Please try again.")
            }
        }
    }

    private fun String?.isNull_or_blank_safe(): Boolean = this == null || this.trim().isEmpty()
}
