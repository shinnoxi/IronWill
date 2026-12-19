package com.example.ironwill.data.local

import android.content.Context
import com.example.ironwill.data.repository.ExerciseRepositoryImpl
import com.example.ironwill.domain.repository.ExerciseRepository

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getDatabase(context)
    val exerciseDao: ExerciseDao = database.exerciseDao()
    val exerciseRepository: ExerciseRepository = ExerciseRepositoryImpl(context, database, exerciseDao)
}
