package com.example.ironwill.domain.model

data class WorkoutSet(
    val id: String,
    val exerciseId: String?,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Float,
    val reps: Int,
    val isPr: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val totalVolume: Float get() = weightKg * reps
}

data class WorkoutSession(
    val id: String,
    val title: String,
    val startedAt: Long,
    val durationMin: Int,
    val sets: List<WorkoutSet>,
    val customHighlightText: String? = null,
    val rpeText: String? = null,
    val ownerUserId: String? = null,
    val syncStatus: String = "PENDING",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalVolumeKg: Int
        get() = sets.sumOf { (it.weightKg * it.reps).toDouble() }.toInt()

    val exercisesCount: Int
        get() = sets.map { it.exerciseName }.distinct().size

    val highlightSet: WorkoutSet?
        get() = sets.firstOrNull { it.isPr } ?: sets.maxByOrNull { it.weightKg }
}
