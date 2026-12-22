package com.example.ironwill.data.repository

import com.example.ironwill.data.local.WorkoutDao
import com.example.ironwill.data.mapper.toLocalSessionEntity
import com.example.ironwill.data.mapper.toLocalSetEntity
import com.example.ironwill.data.mapper.toSupabaseSessionDto
import com.example.ironwill.data.mapper.toSupabaseSetDtos
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSessionDto
import com.example.ironwill.data.remote.dto.SupabaseWorkoutSetDto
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
            // 1. Push local pending sessions to Supabase
            val pendingSessions = workoutDao.getPendingSessionsForUser(currentUserId)
            var syncedCount = 0

            for (sessionWithSets in pendingSessions) {
                val sessionDto = sessionWithSets.toSupabaseSessionDto(userId = currentUserId)
                val setDtos = sessionWithSets.toSupabaseSetDtos()

                supabaseClient.from("workout_sessions").upsert(sessionDto)
                if (setDtos.isNotEmpty()) {
                    supabaseClient.from("workout_sets").upsert(setDtos)
                }

                workoutDao.updateSyncStatus(sessionWithSets.session.id, "SYNCED")
                syncedCount++
            }

            // 2. Pull remote sessions & sets for this user into local Room cache
            pullRemoteWorkouts(currentUserId)

            Result.success(syncedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun pullRemoteWorkouts(currentUserId: String) {
        val remoteSessions = supabaseClient
            .from("workout_sessions")
            .select {
                filter {
                    eq("user_id", currentUserId)
                }
            }
            .decodeList<SupabaseWorkoutSessionDto>()

        if (remoteSessions.isEmpty()) return

        val remoteSessionIds = remoteSessions.map { it.id }
        val remoteSets = supabaseClient
            .from("workout_sets")
            .select {
                filter {
                    isIn("session_id", remoteSessionIds)
                }
            }
            .decodeList<SupabaseWorkoutSetDto>()
            .groupBy { it.sessionId }

        for (remoteSession in remoteSessions) {
            val existingLocal = workoutDao.getSessionById(remoteSession.id)
            if (existingLocal != null && existingLocal.session.syncStatus == "PENDING") {
                continue
            }
            val localEntity = remoteSession.toLocalSessionEntity(currentUserId)
            if (existingLocal == null || localEntity.updatedAt > existingLocal.session.updatedAt) {
                workoutDao.insertSession(localEntity)
                val sets = remoteSets[remoteSession.id]?.map { it.toLocalSetEntity() }.orEmpty()
                if (sets.isNotEmpty()) {
                    workoutDao.insertSets(sets)
                }
            }
        }
    }
}
