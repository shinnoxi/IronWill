package com.example.ironwill.data.local

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ExerciseAssetImporter {
    suspend fun importIfNeeded(context: Context, database: AppDatabase, dao: ExerciseDao) {
        withContext(Dispatchers.IO) {
            // Why: Avoid re-importing if data already exists in database
            if (dao.getExerciseCount() > 0) return@withContext

            try {
                val jsonString = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
                val json = Json { ignoreUnknownKeys = true }
                val dtos = json.decodeFromString<List<ExerciseDto>>(jsonString)

                database.withTransaction {
                    for (dto in dtos) {
                        val entity = ExerciseEntity(
                            id = dto.id,
                            name = dto.name,
                            category = dto.category,
                            level = dto.level,
                            equipment = dto.equipment,
                            instructionsJson = json.encodeToString(dto.instructions),
                            imagesJson = json.encodeToString(dto.images),
                            isCustom = false
                        )
                        dao.insertExercise(entity)

                        val muscles = mutableListOf<ExerciseMuscleEntity>()
                        dto.primaryMuscles.forEach { muscle ->
                            muscles.add(ExerciseMuscleEntity(exerciseId = dto.id, muscle = muscle.lowercase(), isPrimary = true))
                        }
                        dto.secondaryMuscles.forEach { muscle ->
                            muscles.add(ExerciseMuscleEntity(exerciseId = dto.id, muscle = muscle.lowercase(), isPrimary = false))
                        }
                        if (muscles.isNotEmpty()) {
                            dao.insertMuscles(muscles)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
