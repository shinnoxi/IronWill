package com.example.ironwill.domain.model

data class User(
    val id: String,
    val email: String,
    val fullName: String? = null
)
