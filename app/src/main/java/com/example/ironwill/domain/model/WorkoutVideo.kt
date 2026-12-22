package com.example.ironwill.domain.model

data class WorkoutVideo(
    val id: String,
    val exerciseName: String,
    val videoUri: String,
    val createdAt: Long,
    val ownerUserId: String?
)
