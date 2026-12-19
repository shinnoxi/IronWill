package com.example.ironwill.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.ironwill.data.local.AppDatabase
import com.example.ironwill.data.local.ExerciseAssetImporter
import com.example.ironwill.data.local.ExerciseDao
import com.example.ironwill.data.mapper.toDomain
import com.example.ironwill.data.mapper.toEntity
import com.example.ironwill.domain.model.Exercise
import com.example.ironwill.domain.repository.ExerciseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ExerciseRepositoryImpl(
    private val context: Context,
    private val database: AppDatabase,
    private val dao: ExerciseDao
) : ExerciseRepository {

    init {
        // Why: Automatically populates exercises from assets on first launch off the main thread
        CoroutineScope(Dispatchers.IO).launch {
            ExerciseAssetImporter.importIfNeeded(context, database, dao)
        }
    }

    override fun observeAllExercises(): Flow<List<Exercise>> {
        return dao.observeAllExercises().map { list -> list.map { it.toDomain() } }
    }

    override fun searchAndFilterExercises(query: String, hasMuscle: Boolean, muscles: List<String>): Flow<List<Exercise>> {
        return dao.searchAndFilterExercises(query.trim(), hasMuscle, muscles).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getExerciseById(id: String): Exercise? {
        return dao.getExerciseById(id)?.toDomain()
    }

    override suspend fun insertCustomExercise(exercise: Exercise) {
        val (entity, muscles) = exercise.toEntity()
        database.withTransaction {
            dao.insertExercise(entity)
            if (muscles.isNotEmpty()) {
                dao.insertMuscles(muscles)
            }
        }
    }
}
