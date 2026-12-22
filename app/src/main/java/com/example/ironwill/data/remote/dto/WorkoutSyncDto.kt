package com.example.ironwill.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseWorkoutSessionDto(
    val id: String,
    @SerialName("user_id") val userId: String? = null,
    val title: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("duration_min") val durationMin: Int,
    @SerialName("custom_highlight_text") val customHighlightText: String? = null,
    @SerialName("rpe_text") val rpeText: String? = null,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class SupabaseWorkoutSetDto(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("exercise_id") val exerciseId: String? = null,
    @SerialName("exercise_name") val exerciseName: String,
    @SerialName("set_number") val setNumber: Int,
    @SerialName("weight_kg") val weightKg: Double,
    val reps: Int,
    @SerialName("is_pr") val isPr: Boolean,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)
