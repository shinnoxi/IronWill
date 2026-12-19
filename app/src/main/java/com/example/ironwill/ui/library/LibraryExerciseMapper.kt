package com.example.ironwill.ui.library

import com.example.ironwill.domain.model.Exercise

fun Exercise.toLibraryUi(): LibraryExerciseUi {
    return LibraryExerciseUi(
        id = id,
        name = name,
        primaryMuscle = primaryMuscles.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: category.replaceFirstChar { it.uppercase() },
        equipment = equipment?.replaceFirstChar { it.uppercase() } ?: "Bodyweight"
    )
}
