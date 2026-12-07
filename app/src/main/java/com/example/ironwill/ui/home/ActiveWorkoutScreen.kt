package com.example.ironwill.ui.home

data class ExerciseEntry(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val weightKg: Float,
    val reps: Int,
    val isPr: Boolean = false
) {
    val totalVolume: Float get() = weightKg * reps
}

data class WorkoutSession(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val timeAgo: String,
    val durationMin: Int,
    val exercises: List<ExerciseEntry>,
    val customHighlightText: String? = null,
    val rpeText: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalVolumeKg: Int
        get() = exercises.sumOf { (it.weightKg * it.reps).toDouble() }.toInt()

    val highlightExercise: ExerciseEntry?
        get() = exercises.firstOrNull { it.isPr } ?: exercises.maxByOrNull { it.weightKg }
}

data class SavedRoutine(
    val id: String,
    val title: String,
    val muscles: String,
    val isNextUp: Boolean = false,
    val defaultExercises: List<ExerciseEntry>
)