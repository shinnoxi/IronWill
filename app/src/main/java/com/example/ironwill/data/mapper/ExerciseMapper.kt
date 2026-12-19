package com.example.ironwill.data.mapper

import com.example.ironwill.data.local.ExerciseEntity
import com.example.ironwill.data.local.ExerciseMuscleEntity
import com.example.ironwill.data.local.ExerciseWithMuscles
import com.example.ironwill.domain.model.Exercise
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun ExerciseWithMuscles.toDomain(): Exercise {
    val instructionsList = try {
        Json.decodeFromString<List<String>>(exercise.instructionsJson)
    } catch (_: Exception) {
        emptyList()
    }

    val imagesList = try {
        Json.decodeFromString<List<String>>(exercise.imagesJson)
    } catch (_: Exception) {
        emptyList()
    }

    val primary = muscles.filter { it.isPrimary }.map { it.muscle }
    val secondary = muscles.filter { !it.isPrimary }.map { it.muscle }

    return Exercise(
        id = exercise.id,
        name = exercise.name,
        category = exercise.category,
        level = exercise.level,
        equipment = exercise.equipment,
        instructions = instructionsList,
        imagePaths = imagesList,
        primaryMuscles = primary,
        secondaryMuscles = secondary,
        isCustom = exercise.isCustom
    )
}

fun Exercise.toEntity(): Pair<ExerciseEntity, List<ExerciseMuscleEntity>> {
    val entity = ExerciseEntity(
        id = id,
        name = name,
        category = category,
        level = level,
        equipment = equipment,
        instructionsJson = Json.encodeToString(instructions),
        imagesJson = Json.encodeToString(imagePaths),
        isCustom = isCustom
    )

    val muscles = mutableListOf<ExerciseMuscleEntity>()
    primaryMuscles.forEach { muscle ->
        muscles.add(ExerciseMuscleEntity(exerciseId = id, muscle = muscle.lowercase(), isPrimary = true))
    }
    secondaryMuscles.forEach { muscle ->
        muscles.add(ExerciseMuscleEntity(exerciseId = id, muscle = muscle.lowercase(), isPrimary = false))
    }

    return Pair(entity, muscles)
}
