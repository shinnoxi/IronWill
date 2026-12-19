package com.example.ironwill.ui.home

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveSet(
    val id: Long = System.nanoTime() + (0..1000).random(),
    val setNumber: Int,
    val previous: String = "—",
    val weightKg: String = "",
    val reps: String = "",
    val isDone: Boolean = false
)

data class ActiveExerciseModel(
    val id: Long = System.nanoTime() + (0..1000).random(),
    val name: String,
    val sets: List<ActiveSet> = listOf(ActiveSet(setNumber = 1))
)

object ActiveWorkoutManager {
    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _workoutTitle = MutableStateFlow("Workout Session")
    val workoutTitle: StateFlow<String> = _workoutTitle.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _exercises = MutableStateFlow<List<ActiveExerciseModel>>(emptyList())
    val exercises: StateFlow<List<ActiveExerciseModel>> = _exercises.asStateFlow()

    // Rest timer
    private val _restTimerActive = MutableStateFlow(false)
    val restTimerActive: StateFlow<Boolean> = _restTimerActive.asStateFlow()
    private val _restTimeRemaining = MutableStateFlow(0)
    val restTimeRemaining: StateFlow<Int> = _restTimeRemaining.asStateFlow()

    fun startWorkout(title: String, initialExercises: List<ExerciseEntry> = emptyList()) {
        _workoutTitle.value = title
        _elapsedSeconds.value = 0
        if (initialExercises.isNotEmpty()) {
            _exercises.value = initialExercises.mapIndexed { idx, ex ->
                ActiveExerciseModel(
                    id = System.nanoTime() + idx,
                    name = ex.name,
                    sets = listOf(
                        ActiveSet(
                            setNumber = 1,
                            weightKg = if (ex.weightKg > 0f) ex.weightKg.toString() else "",
                            reps = if (ex.reps > 0) ex.reps.toString() else ""
                        )
                    )
                )
            }
        } else {
            _exercises.value = emptyList()
        }
        _isActive.value = true
    }

    fun updateTitle(newTitle: String) {
        _workoutTitle.value = newTitle
    }

    fun addSet(exerciseId: Long) {
        _exercises.value = _exercises.value.map { ex ->
            if (ex.id == exerciseId) {
                val nextSetNum = ex.sets.size + 1
                val lastSet = ex.sets.lastOrNull()
                ex.copy(
                    sets = ex.sets + ActiveSet(
                        setNumber = nextSetNum,
                        weightKg = lastSet?.weightKg ?: "",
                        reps = lastSet?.reps ?: ""
                    )
                )
            } else ex
        }
    }

    fun updateSet(exerciseId: Long, setId: Long, weight: String, reps: String, isDone: Boolean) {
        _exercises.value = _exercises.value.map { ex ->
            if (ex.id == exerciseId) {
                val updatedSets = ex.sets.map { set ->
                    if (set.id == setId) {
                        set.copy(weightKg = weight, reps = reps, isDone = isDone)
                    } else set
                }
                ex.copy(sets = updatedSets)
            } else ex
        }
    }

    fun removeSet(exerciseId: Long, setId: Long) {
        _exercises.value = _exercises.value.map { ex ->
            if (ex.id == exerciseId) {
                val filtered = ex.sets.filter { it.id != setId }.mapIndexed { index, set ->
                    set.copy(setNumber = index + 1)
                }
                ex.copy(sets = filtered.ifEmpty { listOf(ActiveSet(setNumber = 1)) })
            } else ex
        }
    }

    fun addExercise(name: String) {
        addExercise(name, 1, 0)
    }

    fun addExercise(name: String, setsCount: Int, reps: Int) {
        if (name.isBlank()) return
        val count = setsCount.coerceIn(1, 20)
        val base = System.nanoTime()
        val sets = (1..count).map { n ->
            ActiveSet(
                id = base + n,
                setNumber = n,
                reps = if (reps > 0) reps.toString() else ""
            )
        }
        _exercises.value = _exercises.value + ActiveExerciseModel(
            name = name.trim(),
            sets = sets
        )
    }

    fun removeExercise(exerciseId: Long) {
        _exercises.value = _exercises.value.filter { it.id != exerciseId }
    }

    fun tickTimer() {
        if (_isActive.value) {
            _elapsedSeconds.value += 1
            if (_restTimerActive.value && _restTimeRemaining.value > 0) {
                _restTimeRemaining.value -= 1
                if (_restTimeRemaining.value <= 0) {
                    _restTimerActive.value = false
                }
            }
        }
    }

    fun startRestTimer(seconds: Int = 90) {
        _restTimeRemaining.value = seconds
        _restTimerActive.value = true
    }

    fun stopRestTimer() {
        _restTimerActive.value = false
        _restTimeRemaining.value = 0
    }

    fun clear() {
        _isActive.value = false
        _exercises.value = emptyList()
        _elapsedSeconds.value = 0
        stopRestTimer()
    }
}
