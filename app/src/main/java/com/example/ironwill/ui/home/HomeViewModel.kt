package com.example.ironwill.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.ironwill.data.WorkoutRepository

class HomeViewModel : ViewModel() {

    // بيبدأ بقيم صفرية تماماً لأي مستخدم جديد بدون أي سجل سابق
    var userName by mutableStateOf("Athlete")
    var weekOfBlock by mutableIntStateOf(1)
    var workoutsCompletedThisWeek by mutableIntStateOf(0)
    var weeklyWorkoutGoal by mutableIntStateOf(5)
    var activeStreakDays by mutableIntStateOf(0)
    var hasWorkedOutToday by mutableStateOf(false)

    // روتينات جاهزة كاقتراحات يقدر يبدأ بيها أو يدوس Start Empty Workout
    val savedRoutines = mutableStateListOf(
        SavedRoutine(
            id = "push",
            title = "Push",
            muscles = "Chest · Delts · Tris",
            isNextUp = true,
            defaultExercises = listOf(
                ExerciseEntry(1, "Bench Press", 20f, 10),
                ExerciseEntry(2, "Incline Dumbbell Press", 12f, 10),
                ExerciseEntry(3, "Lateral Raises", 6f, 12)
            )
        ),
        SavedRoutine(
            id = "pull",
            title = "Pull",
            muscles = "Back · Rear Delts · Bis",
            isNextUp = false,
            defaultExercises = listOf(
                ExerciseEntry(4, "Lat Pulldown", 30f, 10),
                ExerciseEntry(5, "Barbell Row", 20f, 10),
                ExerciseEntry(6, "Bicep Curls", 8f, 12)
            )
        ),
        SavedRoutine(
            id = "legs",
            title = "Legs",
            muscles = "Quads · Hams · Calves",
            isNextUp = false,
            defaultExercises = listOf(
                ExerciseEntry(7, "Back Squat", 30f, 10),
                ExerciseEntry(8, "Romanian Deadlift", 25f, 10),
                ExerciseEntry(9, "Leg Extension", 20f, 12)
            )
        )
    )

    // قائمة التمارين السابقة فاضية تماماً في البداية
    val recentWorkouts = mutableStateListOf<WorkoutSession>()

    // إجمالي الأوزان بيبدأ من 0 تلقائياً ويزيد مع كل تمرين
    val totalVolumeKg: Int
        get() = recentWorkouts.sumOf { it.totalVolumeKg }

    var isWorkoutDialogOpen by mutableStateOf(false)
    var activeWorkoutTitle by mutableStateOf("Push Hypertrophy")
    var activeWorkoutDuration by mutableStateOf("45")
    val activeExercises = mutableStateListOf<ExerciseEntry>()

    fun startEmptyWorkout() {
        activeWorkoutTitle = "Custom Workout"
        activeWorkoutDuration = "45"
        activeExercises.clear()
        isWorkoutDialogOpen = true
    }

    fun startFromRoutine(routine: SavedRoutine) {
        activeWorkoutTitle = "${routine.title} Day"
        activeWorkoutDuration = "50"
        activeExercises.clear()
        activeExercises.addAll(routine.defaultExercises.map {
            it.copy(id = System.nanoTime())
        })
        isWorkoutDialogOpen = true
    }

    fun addExerciseToActiveSession(name: String, weight: Float, reps: Int, isPr: Boolean) {
        if (name.isBlank() || weight <= 0f || reps <= 0) return
        activeExercises.add(
            ExerciseEntry(
                id = System.nanoTime(),
                name = name.trim(),
                weightKg = weight,
                reps = reps,
                isPr = isPr
            )
        )
    }

    fun removeExerciseFromActiveSession(exerciseId: Long) {
        activeExercises.removeAll { it.id == exerciseId }
    }

    fun finishAndSaveWorkout() {
        if (activeExercises.isEmpty()) return

        val duration = activeWorkoutDuration.toIntOrNull()?.coerceAtLeast(1) ?: 45
        val newSession = WorkoutSession(
            id = System.currentTimeMillis(),
            title = activeWorkoutTitle.ifBlank { "Workout Session" },
            timeAgo = "Just now",
            durationMin = duration,
            exercises = activeExercises.toList()
        )

        recentWorkouts.add(0, newSession)
        WorkoutRepository.add(newSession)

        workoutsCompletedThisWeek += 1
        if (!hasWorkedOutToday) {
            activeStreakDays += 1
            hasWorkedOutToday = true
        }

        isWorkoutDialogOpen = false
        activeExercises.clear()
    }

    fun updateWeeklyGoal(newGoal: Int) {
        if (newGoal in 1..14) {
            weeklyWorkoutGoal = newGoal
        }
    }
}