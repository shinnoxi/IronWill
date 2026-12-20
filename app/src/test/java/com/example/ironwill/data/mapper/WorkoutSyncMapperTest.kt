package com.example.ironwill.data.mapper

import com.example.ironwill.data.local.WorkoutSessionEntity
import com.example.ironwill.data.local.WorkoutSessionWithSets
import com.example.ironwill.data.local.WorkoutSetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.Instant

class WorkoutSyncMapperTest {

    @Test
    fun `toSupabaseSessionDto maps session entity to DTO with ISO-8601 timestamps`() {
        val now = 1700000000000L
        val sessionEntity = WorkoutSessionEntity(
            id = "session-123",
            title = "Chest & Triceps",
            startedAt = now,
            durationMin = 45,
            customHighlightText = "New PR!",
            rpeText = "RPE 8",
            ownerUserId = "user-abc",
            syncStatus = "PENDING",
            updatedAt = now
        )

        val setEntity = WorkoutSetEntity(
            id = "set-1",
            sessionId = "session-123",
            exerciseId = "ex-bench",
            exerciseName = "Bench Press",
            setNumber = 1,
            weightKg = 80.0f,
            reps = 10,
            isPr = true,
            createdAt = now
        )

        val sessionWithSets = WorkoutSessionWithSets(
            session = sessionEntity,
            sets = listOf(setEntity)
        )

        val sessionDto = sessionWithSets.toSupabaseSessionDto()
        val setDtos = sessionWithSets.toSupabaseSetDtos()

        assertEquals("session-123", sessionDto.id)
        assertEquals("Chest & Triceps", sessionDto.title)
        assertEquals(45, sessionDto.durationMin)
        assertEquals("New PR!", sessionDto.customHighlightText)
        assertEquals("RPE 8", sessionDto.rpeText)
        assertEquals(Instant.ofEpochMilli(now).toString(), sessionDto.startedAt)

        assertEquals(1, setDtos.size)
        val setDto = setDtos.first()
        assertEquals("set-1", setDto.id)
        assertEquals("session-123", setDto.sessionId)
        assertEquals("ex-bench", setDto.exerciseId)
        assertEquals("Bench Press", setDto.exerciseName)
        assertEquals(1, setDto.setNumber)
        assertEquals(80.0, setDto.weightKg, 0.001)
        assertEquals(10, setDto.reps)
        assertEquals(true, setDto.isPr)
        assertNotNull(setDto.createdAt)
    }
}
