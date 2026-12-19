package com.example.ironwill.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "exercise_muscles",
    primaryKeys = ["exerciseId", "muscle", "isPrimary"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("muscle"), Index("exerciseId")]
)
data class ExerciseMuscleEntity(
    val exerciseId: String,
    val muscle: String,
    val isPrimary: Boolean
)
