package com.example.ironwill.data.repository

import com.example.ironwill.data.local.WorkoutVideoDao
import com.example.ironwill.data.local.WorkoutVideoEntity
import com.example.ironwill.domain.model.WorkoutVideo
import com.example.ironwill.domain.repository.WorkoutVideoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutVideoRepositoryImpl(
    private val dao: WorkoutVideoDao
) : WorkoutVideoRepository {

    override fun observeVideos(ownerUserId: String?): Flow<List<WorkoutVideo>> {
        val source = if (ownerUserId.isNullOrBlank()) {
            dao.observeAllVideos()
        } else {
            dao.observeVideosForUser(ownerUserId)
        }
        return source.map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun insertVideo(video: WorkoutVideo) {
        dao.insertVideo(video.toEntity())
    }

    override suspend fun deleteVideoById(id: String) {
        dao.deleteVideoById(id)
    }

    private fun WorkoutVideoEntity.toDomain(): WorkoutVideo = WorkoutVideo(
        id = id,
        exerciseName = exerciseName,
        videoUri = videoUri,
        createdAt = createdAt,
        ownerUserId = ownerUserId
    )

    private fun WorkoutVideo.toEntity(): WorkoutVideoEntity = WorkoutVideoEntity(
        id = id,
        exerciseName = exerciseName,
        videoUri = videoUri,
        createdAt = createdAt,
        ownerUserId = ownerUserId
    )
}
