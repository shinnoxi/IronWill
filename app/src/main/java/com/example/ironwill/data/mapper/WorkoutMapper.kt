package com.example.ironwill.data.mapper

import com.example.ironwill.data.local.WorkoutSessionEntity
import com.example.ironwill.data.local.WorkoutSessionWithSets
import com.example.ironwill.data.local.WorkoutSetEntity
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.domain.model.WorkoutSet

fun WorkoutSessionWithSets.toDomain(): WorkoutSession {
    val domainSets = sets.map { setEntity ->
        WorkoutSet(
            id = setEntity.id,
            exerciseId = setEntity.exerciseId,
            exerciseName = setEntity.exerciseName,
            setNumber = setEntity.setNumber,
            weightKg = setEntity.weightKg,
            reps = setEntity.reps,
            isPr = setEntity.isPr,
            createdAt = setEntity.createdAt
        )
    }

    return WorkoutSession(
        id = session.id,
        title = session.title,
        startedAt = session.startedAt,
        durationMin = session.durationMin,
        sets = domainSets,
        customHighlightText = session.customHighlightText,
        rpeText = session.rpeText,
        ownerUserId = session.ownerUserId,
        syncStatus = session.syncStatus,
        updatedAt = session.updatedAt
    )
}

fun WorkoutSession.toEntities(): Pair<WorkoutSessionEntity, List<WorkoutSetEntity>> {
    val sessionEntity = WorkoutSessionEntity(
        id = id,
        title = title,
        startedAt = startedAt,
        durationMin = durationMin,
        customHighlightText = customHighlightText,
        rpeText = rpeText,
        ownerUserId = ownerUserId,
        syncStatus = syncStatus,
        updatedAt = updatedAt
    )

    val setEntities = sets.map { set ->
        WorkoutSetEntity(
            id = set.id,
            sessionId = id,
            exerciseId = set.exerciseId,
            exerciseName = set.exerciseName,
            setNumber = set.setNumber,
            weightKg = set.weightKg,
            reps = set.reps,
            isPr = set.isPr,
            createdAt = set.createdAt
        )
    }

    return Pair(sessionEntity, setEntities)
}
