package com.example.ironwill.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ExerciseWithMuscles(
    @Embedded val exercise: ExerciseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "exerciseId"
    )
    val muscles: List<ExerciseMuscleEntity>
)

@Dao
interface ExerciseDao {
    @Transaction
    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun observeAllExercises(): Flow<List<ExerciseWithMuscles>>

    @Transaction
    @Query("""
        SELECT DISTINCT e.* FROM exercises e 
        LEFT JOIN exercise_muscles m ON e.id = m.exerciseId 
        WHERE (:hasMuscle = 0 OR m.muscle IN (:muscles)) 
        AND (:query = '' OR e.name LIKE '%' || :query || '%') 
        ORDER BY e.name ASC
    """)
    fun searchAndFilterExercises(query: String, hasMuscle: Boolean, muscles: List<String>): Flow<List<ExerciseWithMuscles>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: String): ExerciseWithMuscles?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMuscles(muscles: List<ExerciseMuscleEntity>)

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getExerciseCount(): Int

    @Transaction
    suspend fun insertExerciseWithMuscles(exercise: ExerciseEntity, muscles: List<ExerciseMuscleEntity>) {
        insertExercise(exercise)
        if (muscles.isNotEmpty()) {
            insertMuscles(muscles)
        }
    }

    @Transaction
    suspend fun insertCustomExercise(exercise: ExerciseEntity, muscles: List<ExerciseMuscleEntity>) {
        insertExerciseWithMuscles(exercise, muscles)
    }
}
