package com.example.ironwill.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ironwill.data.WorkoutDateUtils
import com.example.ironwill.domain.model.AuthState
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.domain.repository.AuthRepository
import com.example.ironwill.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseEntry(
    val id: Long = System.currentTimeMillis(),
    val exerciseId: String? = null,
    val name: String,
    val weightKg: Float,
    val reps: Int,
    val isPr: Boolean = false
)

data class SavedRoutine(
    val id: String,
    val title: String,
    val muscles: String,
    val isNextUp: Boolean = false,
    val defaultExercises: List<ExerciseEntry>
)

class HomeViewModel(
    private val workoutRepository: WorkoutRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    var userName by mutableStateOf("Athlete")
        private set

    var userAvatarUrl by mutableStateOf<String?>(null)
        private set

    var weekOfBlock by mutableIntStateOf(1)
    var weeklyWorkoutGoal by mutableIntStateOf(5)

    // Observe workouts reactively from domain repository via Flow
    val recentWorkouts: StateFlow<List<WorkoutSession>> = workoutRepository
        .observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val workoutsCompletedThisWeek: Int
        get() = WorkoutDateUtils.calculateWeeklyWorkouts(recentWorkouts.value)

    val activeStreakDays: Int
        get() = WorkoutDateUtils.calculateStreak(recentWorkouts.value)

    val totalVolumeKg: Int
        get() = recentWorkouts.value.sumOf { it.totalVolumeKg }

    val dynamicGreeting: String
        get() = "${WorkoutDateUtils.getDynamicGreeting()}, $userName"

    val savedRoutines = mutableStateListOf(
        SavedRoutine(
            id = "push",
            title = "Push",
            muscles = "Chest · Delts · Tris",
            isNextUp = true,
            defaultExercises = listOf(
                ExerciseEntry(1, null, "Bench Press", 20f, 10),
                ExerciseEntry(2, null, "Incline Dumbbell Press", 12f, 10),
                ExerciseEntry(3, null, "Lateral Raises", 6f, 12)
            )
        ),
        SavedRoutine(
            id = "pull",
            title = "Pull",
            muscles = "Back · Rear Delts · Bis",
            isNextUp = false,
            defaultExercises = listOf(
                ExerciseEntry(4, null, "Lat Pulldown", 30f, 10),
                ExerciseEntry(5, null, "Barbell Row", 20f, 10),
                ExerciseEntry(6, null, "Bicep Curls", 8f, 12)
            )
        ),
        SavedRoutine(
            id = "legs",
            title = "Legs",
            muscles = "Quads · Hams · Calves",
            isNextUp = false,
            defaultExercises = listOf(
                ExerciseEntry(7, null, "Back Squat", 30f, 10),
                ExerciseEntry(8, null, "Romanian Deadlift", 25f, 10),
                ExerciseEntry(9, null, "Leg Extension", 20f, 12)
            )
        )
    )

    init {
        observeUser()
    }

    private fun observeUser() {
        viewModelScope.launch {
            authRepository.authState.collect { authState ->
                when (authState) {
                    is AuthState.Authenticated -> {
                        userName = authState.user.displayName
                        userAvatarUrl = authState.user.avatarUrl
                    }
                    else -> {
                        userName = "Athlete"
                        userAvatarUrl = null
                    }
                }
            }
        }
    }

    fun startEmptyWorkout(onStart: () -> Unit) {
        ActiveWorkoutManager.startWorkout("Custom Workout")
        onStart()
    }

    fun startFromRoutine(routine: SavedRoutine, onStart: () -> Unit) {
        ActiveWorkoutManager.startWorkout("${routine.title} Day", routine.defaultExercises)
        onStart()
    }

    fun updateWeeklyGoal(newGoal: Int) {
        if (newGoal in 1..14) {
            weeklyWorkoutGoal = newGoal
        }
    }

    companion object {
        fun provideFactory(
            workoutRepository: WorkoutRepository,
            authRepository: AuthRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(workoutRepository, authRepository) as T
                }
            }
    }
}
