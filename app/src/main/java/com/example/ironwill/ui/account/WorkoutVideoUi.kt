package com.example.ironwill.ui.account

data class WorkoutVideoUi(
    val id: String,
    val exerciseName: String,
    val dateFormatted: String,
    val videoUri: String = "",
    val thumbnailRes: Int? = null
)
