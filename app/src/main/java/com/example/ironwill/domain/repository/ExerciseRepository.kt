package com.example.ironwill.domain.repository

import com.example.ironwill.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun observeAllExercises(): Flow<List<Exercise>>
    fun searchAndFilterExercises(query: String, hasMuscle: Boolean, muscles: List<String>): Flow<List<Exercise>>
    suspend fun getExerciseById(id: String): Exercise?
    suspend fun insertCustomExercise(exercise: Exercise)
}
