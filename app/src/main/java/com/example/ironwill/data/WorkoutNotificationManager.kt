package com.example.ironwill.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.ironwill.MainActivity

/**
 * Manages ongoing system notifications for active workouts and rest timers.
 * Why: Keeps the user informed of workout duration and rest countdown even outside the app.
 */
object WorkoutNotificationManager {
    private const val CHANNEL_ID = "ironwill_workout_channel"
    private const val NOTIFICATION_ID = 1001

    fun showWorkoutNotification(context: Context, title: String, elapsedStr: String, restInfo: String?) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel for Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Active Workout & Rest Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows ongoing workout duration and rest timer status"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap intent to bring user back to the app / workout screen
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (!restInfo.isNullOrBlank()) {
            "Elapsed: $elapsedStr | Rest: $restInfo"
        } else {
            "Workout in progress • Elapsed: $elapsedStr"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
