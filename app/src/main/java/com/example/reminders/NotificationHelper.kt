package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.HydrationFormatters
import com.example.model.VolumeUnit

object NotificationHelper {
    const val CHANNEL_ID = "hydration_reminders"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_QUICK_LOG_ML = "extra_quick_log_ml"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.notification_channel_name)
            val descriptionText = context.getString(R.string.notification_channel_desc)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postHydrationReminder(
        context: Context,
        todayIntakeMl: Long,
        dailyGoalMl: Long,
        unit: VolumeUnit,
        isTest: Boolean = false
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickLogIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_QUICK_LOG_ML, 250L)
        }
        val quickLogPendingIntent = PendingIntent.getActivity(
            context,
            1,
            quickLogIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingMl = (dailyGoalMl - todayIntakeMl).coerceAtLeast(0L)
        val title = if (isTest) {
            "AquaTrack Reminder Preview"
        } else {
            "Time for a refreshing sip"
        }
        val body = if (remainingMl > 0L) {
            "You're at ${HydrationFormatters.formatVolume(todayIntakeMl, unit)} of ${
                HydrationFormatters.formatVolume(dailyGoalMl, unit)
            }. ${HydrationFormatters.formatVolume(remainingMl, unit)} left today!"
        } else {
            "You've reached your ${HydrationFormatters.formatVolume(dailyGoalMl, unit)} goal today — keep sipping to stay energized!"
        }

        val quickActionLabel = if (unit == VolumeUnit.OZ) "+8 fl oz" else "+250 ml"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_water_drop_notif,
                "Log $quickActionLabel",
                quickLogPendingIntent
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
