package com.example.ironwill.domain.model

data class Exercise(
    val id: String,
    val name: String,
    val category: String,
    val level: String,
    val equipment: String?,
    val instructions: List<String>,
    val imagePaths: List<String>,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val isCustom: Boolean
)
