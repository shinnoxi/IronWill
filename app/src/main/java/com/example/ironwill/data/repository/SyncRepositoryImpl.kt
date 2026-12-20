package com.example.ironwill.data.repository

import com.example.ironwill.data.local.WorkoutDao
import com.example.ironwill.data.mapper.toSupabaseSessionDto
import com.example.ironwill.data.mapper.toSupabaseSetDtos
import com.example.ironwill.domain.repository.AuthRepository
import com.example.ironwill.domain.repository.SyncRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

class SyncRepositoryImpl(
    private val supabaseClient: SupabaseClient,
    private val workoutDao: WorkoutDao,
    private val authRepository: AuthRepository
) : SyncRepository {

    override suspend fun syncPendingWorkouts(): Result<Int> {
        val currentUserId = authRepository.currentUser?.id
        if (currentUserId.isNullOrBlank()) {
            // Signed out: do nothing and exit gracefully without retrying
            return Result.success(0)
        }

        return try {
            val pendingSessions = workoutDao.getPendingSessionsForUser(currentUserId)
            var syncedCount = 0

            for (sessionWithSets in pendingSessions) {
                val sessionDto = sessionWithSets.toSupabaseSessionDto()
                val setDtos = sessionWithSets.toSupabaseSetDtos()

                // Upsert session row first, then associated set rows
                supabaseClient.from("workout_sessions").upsert(sessionDto)
                if (setDtos.isNotEmpty()) {
                    supabaseClient.from("workout_sets").upsert(setDtos)
                }

                // Mark local session as SYNCED only after remote Postgrest upsert succeeds
                workoutDao.updateSyncStatus(sessionWithSets.session.id, "SYNCED")
                syncedCount++
            }

            Result.success(syncedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
