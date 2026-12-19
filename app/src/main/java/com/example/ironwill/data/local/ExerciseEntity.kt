package com.example.ironwill.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val level: String,
    val equipment: String?,
    val instructionsJson: String,
    val imagesJson: String,
    val isCustom: Boolean
)
