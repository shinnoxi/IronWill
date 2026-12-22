package com.example.ironwill.domain.model

data class User(
    val id: String,
    val email: String,
    val fullName: String? = null,
    val avatarUrl: String? = null
) {
    val displayName: String
        get() = fullName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").takeIf { it.isNotBlank() }
            ?: "Athlete"
}
