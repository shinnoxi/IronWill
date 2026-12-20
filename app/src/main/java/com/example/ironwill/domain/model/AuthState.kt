package com.example.ironwill.domain.model

sealed interface AuthState {
    data object Unauthenticated : AuthState
    data class Authenticated(val user: User) : AuthState
    data object Loading : AuthState
}
