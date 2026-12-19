package com.example.ironwill.data

import com.example.ironwill.domain.model.WorkoutSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Calendar

object WorkoutDateUtils {

    fun formatTimeAgo(createdAt: Long): String {
        val now = System.currentTimeMillis()
        val diffMs = now - createdAt
        val diffMin = diffMs / (1000 * 60)
        val diffHours = diffMin / 60
        val diffDays = diffHours / 24

        return when {
            diffMin < 2 -> "Just now"
            diffMin < 60 -> "$diffMin min ago"
            diffHours < 24 -> "$diffHours hr ago"
            diffDays == 1L -> "Yesterday"
            diffDays < 7L -> "$diffDays days ago"
            else -> {
                val date = Instant.ofEpochMilli(createdAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                date.toString()
            }
        }
    }

    fun calculateWeeklyWorkouts(sessions: List<WorkoutSession>): Int {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        return sessions.count { session ->
            val sessionDate = Instant.ofEpochMilli(session.startedAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            sessionDate in monday..sunday
        }
    }

    fun calculateStreak(sessions: List<WorkoutSession>): Int {
        if (sessions.isEmpty()) return 0
        val workoutDates = sessions.map {
            Instant.ofEpochMilli(it.startedAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        }.distinct().sortedDescending()

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)

        var streak = 0
        var expectedDate: LocalDate? = null

        for (date in workoutDates) {
            if (expectedDate == null) {
                if (date == today || date == yesterday) {
                    streak = 1
                    expectedDate = date.minusDays(1)
                } else {
                    break
                }
            } else {
                if (date == expectedDate) {
                    streak++
                    expectedDate = date.minusDays(1)
                } else if (date.isBefore(expectedDate)) {
                    break
                }
            }
        }
        return streak
    }

    fun getDynamicGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
