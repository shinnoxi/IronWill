package com.example.ironwill.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutVideoDao {
    @Query("SELECT * FROM workout_videos ORDER BY createdAt DESC")
    fun observeAllVideos(): Flow<List<WorkoutVideoEntity>>

    @Query("SELECT * FROM workout_videos WHERE ownerUserId = :ownerUserId OR ownerUserId IS NULL ORDER BY createdAt DESC")
    fun observeVideosForUser(ownerUserId: String): Flow<List<WorkoutVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: WorkoutVideoEntity)

    @Query("DELETE FROM workout_videos WHERE id = :id")
    suspend fun deleteVideoById(id: String)
}
