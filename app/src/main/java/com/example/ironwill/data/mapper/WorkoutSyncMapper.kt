package com.example.ironwill.data.mapper

import com.example.ironwill.data.local.WorkoutSessionEntity
import com.example.ironwill.data.local.WorkoutSessionWithSets
import com.example.ironwill.data.local.WorkoutSetEntity
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSessionDto
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSetDto
import java.time.Instant

fun WorkoutSessionWithSets.toSupabaseSessionDto(
    userId: String? = session.ownerUserId
): SupabaseWorkoutSessionDto {
    val updatedAtMs = if (session.updatedAt > 0) session.updatedAt else session.startedAt
    return SupabaseWorkoutSessionDto(
        id = session.id,
        userId = userId,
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

fun SupabaseWorkoutSessionDto.toLocalSessionEntity(ownerUserId: String): WorkoutSessionEntity {
    val startedAtMs = parseIsoMillis(startedAt) ?: System.currentTimeMillis()
    val updatedAtMs = parseIsoMillis(updatedAt) ?: startedAtMs
    return WorkoutSessionEntity(
        id = id,
        title = title,
        startedAt = startedAtMs,
        durationMin = durationMin,
        customHighlightText = customHighlightText,
        rpeText = rpeText,
        ownerUserId = userId ?: ownerUserId,
        syncStatus = "SYNCED",
        updatedAt = updatedAtMs
    )
}

fun SupabaseWorkoutSetDto.toLocalSetEntity(): WorkoutSetEntity {
    val createdAtMs = parseIsoMillis(createdAt) ?: System.currentTimeMillis()
    return WorkoutSetEntity(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        setNumber = setNumber,
        weightKg = weightKg.toFloat(),
        reps = reps,
        isPr = isPr,
        createdAt = createdAtMs
    )
}

private fun parseIsoMillis(iso: String): Long? {
    return try {
        Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        null
    }
}
