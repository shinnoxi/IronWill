package com.example.ironwill.domain.usecase

import com.example.ironwill.domain.repository.SyncRepository

class SyncPendingWorkoutsUseCase(private val syncRepository: SyncRepository) {
    suspend operator fun invoke(): Result<Int> = syncRepository.syncPendingWorkouts()
}
