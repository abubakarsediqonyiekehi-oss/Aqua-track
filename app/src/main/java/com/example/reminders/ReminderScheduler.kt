package com.example.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.model.HydrationSettings
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val appContext = context.applicationContext

    fun syncSchedule(settings: HydrationSettings) {
        val workManager = WorkManager.getInstance(appContext)
        if (!settings.remindersEnabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val intervalMinutes = settings.reminderIntervalMinutes.coerceIn(15L, 480L)
        val request = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            intervalMinutes,
            TimeUnit.MINUTES
        )
            .setInitialDelay(intervalMinutes, TimeUnit.MINUTES)
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelAll() {
        WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun sendTestNotification(): Boolean {
        val snapshot = ReminderPreferencesStore(appContext).readSnapshot()
        return NotificationHelper.postHydrationReminder(
            context = appContext,
            todayIntakeMl = snapshot.todayIntakeMl,
            dailyGoalMl = snapshot.dailyGoalMl,
            unit = snapshot.preferredUnit,
            isTest = true
        )
    }

    private companion object {
        const val UNIQUE_WORK_NAME = "aquatrack_hydration_reminder"
        const val WORK_TAG = "hydration_reminder_tag"
    }
}
