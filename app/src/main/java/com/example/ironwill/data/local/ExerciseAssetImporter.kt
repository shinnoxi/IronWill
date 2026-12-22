package com.example.ironwill.data.local

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class ExerciseDto(
    val id: String,
    val name: String,
    val force: String? = null,
    val level: String,
    val mechanic: String? = null,
    val equipment: String? = null,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val category: String,
    val images: List<String> = emptyList()
)

object ExerciseAssetImporter {
    suspend fun importIfNeeded(context: Context, database: AppDatabase, dao: ExerciseDao) {
        withContext(Dispatchers.IO) {
            try {
                val jsonString = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
                val json = Json { ignoreUnknownKeys = true }
                val dtos = json.decodeFromString<List<ExerciseDto>>(jsonString)

                // Ensure all 887 exercises from assets/exercises.json are fully imported into Room DB
                if (dao.getExerciseCount() >= dtos.size) return@withContext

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
