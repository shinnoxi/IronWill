package com.example.ironwill.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_videos")
data class WorkoutVideoEntity(
    @PrimaryKey val id: String,
    val exerciseName: String,
    val videoUri: String,
    val createdAt: Long,
    val ownerUserId: String?
)
