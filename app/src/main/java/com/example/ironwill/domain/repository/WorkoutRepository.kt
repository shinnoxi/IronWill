package com.example.ironwill.domain.repository

import com.example.ironwill.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun observeAllSessions(): Flow<List<WorkoutSession>>
    suspend fun getSessionById(id: String): WorkoutSession?
    suspend fun insertSession(session: WorkoutSession)
    suspend fun deleteSession(id: String)
}
