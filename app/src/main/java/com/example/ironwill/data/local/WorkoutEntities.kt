package com.example.ironwill.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.ironwill.ui.home.ExerciseEntry
import com.example.ironwill.ui.home.WorkoutSession

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val durationMin: Int,
    val createdAt: Long,
    val customHighlightText: String? = null,
    val rpeText: String? = null
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: Long,
    val workoutId: Long,
    val name: String,
    val weightKg: Float,
    val reps: Int,
    val isPr: Boolean
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<WorkoutExerciseEntity>
) {
    fun toDomainModel(): WorkoutSession {
        val domainExercises = exercises.map { ex ->
            ExerciseEntry(
                id = ex.id,
                name = ex.name,
                weightKg = ex.weightKg,
                reps = ex.reps,
                isPr = ex.isPr
            )
        }
        val diffDays = ((System.currentTimeMillis() - workout.createdAt) / (1000 * 60 * 60 * 24)).toInt()
        val timeAgoStr = when {
            diffDays <= 0 -> "Today"
            diffDays == 1 -> "Yesterday"
            else -> "$diffDays d ago"
        }

        return WorkoutSession(
            id = workout.id,
            title = workout.title,
            timeAgo = timeAgoStr,
            durationMin = workout.durationMin,
            exercises = domainExercises,
            customHighlightText = workout.customHighlightText,
            rpeText = workout.rpeText,
            createdAt = workout.createdAt
        )
    }
}
