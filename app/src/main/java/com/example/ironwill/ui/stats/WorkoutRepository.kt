package com.example.ironwill.data

import com.example.ironwill.ui.home.ExerciseEntry
import com.example.ironwill.ui.home.WorkoutSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/**
 * مصدر واحد للتمارين: Home بيكتب فيه، و Stats بيقرأ منه.
 * دلوقتي in-memory، ولما تضيفي Firebase بتغيّري الجوه بس.
 */
object WorkoutRepository {
    private val _sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    val sessions: StateFlow<List<WorkoutSession>> = _sessions.asStateFlow()

    fun add(session: WorkoutSession) = _sessions.update { listOf(session) + it }

    fun setAll(list: List<WorkoutSession>) { _sessions.value = list }

    /** للتجربة بس: بيعمل ~3 شهور تمارين وهمية عشان تشوفي الرسم شغال. امسحي النداء قبل التسليم. */
    fun seedDemo() {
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
            val growth = 1f + (90 - back) / 300f          // تقدّم تدريجي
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
        _sessions.value = list
    }
}