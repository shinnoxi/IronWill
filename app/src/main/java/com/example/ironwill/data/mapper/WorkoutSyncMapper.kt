package com.example.ironwill.data.mapper

import com.example.ironwill.data.local.WorkoutSessionWithSets
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSessionDto
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSetDto
import java.time.Instant

fun WorkoutSessionWithSets.toSupabaseSessionDto(): SupabaseWorkoutSessionDto {
    val updatedAtMs = if (session.updatedAt > 0) session.updatedAt else session.startedAt
    return SupabaseWorkoutSessionDto(
        id = session.id,
        title = session.title,
        startedAt = Instant.ofEpochMilli(session.startedAt).toString(),
        durationMin = session.durationMin,
        customHighlightText = session.customHighlightText,
        rpeText = session.rpeText,
        updatedAt = Instant.ofEpochMilli(updatedAtMs).toString()
    )
}

fun WorkoutSessionWithSets.toSupabaseSetDtos(): List<SupabaseWorkoutSetDto> {
    val updatedAtMs = if (session.updatedAt > 0) session.updatedAt else session.startedAt
    val sessionUpdatedAtIso = Instant.ofEpochMilli(updatedAtMs).toString()
    return sets.map { set ->
        val createdAtMs = if (set.createdAt > 0) set.createdAt else session.startedAt
        SupabaseWorkoutSetDto(
            id = set.id,
            sessionId = set.sessionId,
            exerciseId = set.exerciseId,
            exerciseName = set.exerciseName,
            setNumber = set.setNumber,
            weightKg = set.weightKg.toDouble(),
            reps = set.reps,
            isPr = set.isPr,
            createdAt = Instant.ofEpochMilli(createdAtMs).toString(),
            updatedAt = sessionUpdatedAtIso
        )
    }
}
