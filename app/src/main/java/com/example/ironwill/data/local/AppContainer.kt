package com.example.ironwill.data.local

import android.content.Context
import com.example.ironwill.data.remote.SupabaseClientProvider
import com.example.ironwill.data.repository.AuthRepositoryImpl
import com.example.ironwill.data.repository.ExerciseRepositoryImpl
import com.example.ironwill.data.repository.SettingsRepositoryImpl
import com.example.ironwill.data.repository.SyncRepositoryImpl
import com.example.ironwill.data.repository.WorkoutRepositoryImpl
import com.example.ironwill.data.repository.WorkoutVideoRepositoryImpl
import com.example.ironwill.domain.repository.AuthRepository
import com.example.ironwill.domain.repository.ExerciseRepository
import com.example.ironwill.domain.repository.SettingsRepository
import com.example.ironwill.domain.repository.SyncRepository
import com.example.ironwill.domain.repository.WorkoutRepository
import com.example.ironwill.domain.repository.WorkoutVideoRepository
import com.example.ironwill.domain.usecase.SyncPendingWorkoutsUseCase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getDatabase(context)
    val exerciseDao: ExerciseDao = database.exerciseDao()
    val workoutDao: WorkoutDao = database.workoutDao()
    val workoutVideoDao: WorkoutVideoDao = database.workoutVideoDao()

    val supabaseClient: SupabaseClient = SupabaseClientProvider.client
    val exerciseRepository: ExerciseRepository = ExerciseRepositoryImpl(context, database, exerciseDao)
    val workoutRepository: WorkoutRepository = WorkoutRepositoryImpl(database, workoutDao)
    val workoutVideoRepository: WorkoutVideoRepository = WorkoutVideoRepositoryImpl(workoutVideoDao)
    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(context)
    val authRepository: AuthRepository = AuthRepositoryImpl(supabaseClient.auth)
    val syncRepository: SyncRepository = SyncRepositoryImpl(supabaseClient, workoutDao, authRepository)
    val syncPendingWorkoutsUseCase: SyncPendingWorkoutsUseCase = SyncPendingWorkoutsUseCase(syncRepository)
}
