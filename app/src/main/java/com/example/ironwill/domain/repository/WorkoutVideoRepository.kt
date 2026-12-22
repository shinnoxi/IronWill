package com.example.ironwill.domain.repository

import com.example.ironwill.domain.model.WorkoutVideo
import kotlinx.coroutines.flow.Flow

interface WorkoutVideoRepository {
    fun observeVideos(ownerUserId: String?): Flow<List<WorkoutVideo>>
    suspend fun insertVideo(video: WorkoutVideo)
    suspend fun deleteVideoById(id: String)
}
