package com.example.ironwill.data

import android.content.Context
import com.example.ironwill.data.local.IronWillDatabase
import com.example.ironwill.data.local.WorkoutDao
import com.example.ironwill.data.local.WorkoutEntity
import com.example.ironwill.data.local.WorkoutExerciseEntity
import com.example.ironwill.ui.home.ExerciseEntry
import com.example.ironwill.ui.home.WorkoutSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * مصدراً موحداً للحقيقة (Single Source of Truth) مدعوماً بقاعدة بيانات Room.
 */
object WorkoutRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var workoutDao: WorkoutDao? = null

    private val _fallbackSessions = MutableStateFlow<List<WorkoutSession>>(emptyList())

    val sessions: StateFlow<List<WorkoutSession>>
        get() = _sessionsFlow ?: _fallbackSessions.asStateFlow()

    private var _sessionsFlow: StateFlow<List<WorkoutSession>>? = null

    fun init(context: Context) {
        if (workoutDao != null) return
        val db = IronWillDatabase.getDatabase(context)
        workoutDao = db.workoutDao()

        _sessionsFlow = workoutDao!!.getAllWorkouts()
            .map { list -> list.map { it.toDomainModel() } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())
    }

    fun add(session: WorkoutSession) {
        val dao = workoutDao
        if (dao == null) {
            _fallbackSessions.value = listOf(session) + _fallbackSessions.value
            return
        }
        scope.launch {
            val workoutEntity = WorkoutEntity(
                id = session.id,
                title = session.title,
                durationMin = session.durationMin,
                createdAt = session.createdAt,
                customHighlightText = session.customHighlightText,
                rpeText = session.rpeText
            )
            dao.insertWorkout(workoutEntity)

            val exerciseEntities = session.exercises.map { ex ->
                WorkoutExerciseEntity(
                    id = ex.id,
                    workoutId = session.id,
                    name = ex.name,
                    weightKg = ex.weightKg,
                    reps = ex.reps,
                    isPr = ex.isPr
                )
            }
            dao.insertExercises(exerciseEntities)
        }
    }

    fun setAll(list: List<WorkoutSession>) {
        val dao = workoutDao
        if (dao == null) {
            _fallbackSessions.value = list
            return
        }
        scope.launch {
            dao.deleteAllWorkouts()
            list.forEach { add(it) }
        }
    }

    fun seedDemo() {
        val dao = workoutDao
        if (dao == null) return
        scope.launch {
            if (sessions.value.isNotEmpty()) return@launch
            val day = 24L * 60 * 60 * 1000
            val now = System.currentTimeMillis()
            val rnd = Random(7)
            val templates = listOf(
                "Push Day" to listOf("Bench Press" to 60f, "Incline Dumbbell Press" to 22f, "Lateral Raises" to 8f),
                "Pull Day" to listOf("Lat Pulldown" to 50f, "Barbell Row" to 50f, "Bicep Curls" to 12f),
                "Legs Day" to listOf("Back Squat" to 80f, "Romanian Deadlift" to 70f, "Leg Extension" to 40f)
            )
            val list = (0 until 90 step 2).map { back ->
                val (title, ex) = templates[(back / 2) % 3]
                val growth = 1f + (90 - back) / 300f
                WorkoutSession(
                    id = now - back * day,
                    createdAt = now - back * day,
                    title = title,
                    timeAgo = "$back d ago",
                    durationMin = 45 + rnd.nextInt(20),
                    exercises = ex.flatMapIndexed { i, (name, w) ->
                        List(3) { s -> ExerciseEntry(id = back * 100L + i * 10 + s, name = name, weightKg = w * growth, reps = 8 + rnd.nextInt(4)) }
                    }
                )
            }
            list.forEach { add(it) }
        }
    }
}
