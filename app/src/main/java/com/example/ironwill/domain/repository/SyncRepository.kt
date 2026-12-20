package com.example.ironwill.domain.repository

interface SyncRepository {
    suspend fun syncPendingWorkouts(): Result<Int>
}
