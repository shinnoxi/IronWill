package com.example.ironwill.data.local

import android.content.Context
import com.example.ironwill.data.repository.ExerciseRepositoryImpl
import com.example.ironwill.data.repository.WorkoutRepositoryImpl
import com.example.ironwill.domain.repository.ExerciseRepository
import com.example.ironwill.domain.repository.WorkoutRepository

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getDatabase(context)
    val exerciseDao: ExerciseDao = database.exerciseDao()
    val workoutDao: WorkoutDao = database.workoutDao()

    val exerciseRepository: ExerciseRepository = ExerciseRepositoryImpl(context, database, exerciseDao)
    val workoutRepository: WorkoutRepository = WorkoutRepositoryImpl(database, workoutDao)
}
