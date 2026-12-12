package com.example.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.model.HydrationFormatters
import java.util.Calendar

class HydrationReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val store = ReminderPreferencesStore(applicationContext)
        val snapshot = store.readSnapshot()

        if (!snapshot.remindersEnabled) {
            return Result.success()
        }

        val calendar = Calendar.getInstance()
        val nowMinutes =
            calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)

        val withinWindow = HydrationFormatters.isWithinActiveHours(
            nowMinutes = nowMinutes,
            startMinutes = snapshot.activeStartMinutes,
            endMinutes = snapshot.activeEndMinutes
        )
        if (!withinWindow) {
            return Result.success()
        }

        if (snapshot.pauseWhenGoalMet && snapshot.todayIntakeMl >= snapshot.dailyGoalMl) {
            return Result.success()
        }

        NotificationHelper.postHydrationReminder(
            context = applicationContext,
            todayIntakeMl = snapshot.todayIntakeMl,
            dailyGoalMl = snapshot.dailyGoalMl,
            unit = snapshot.preferredUnit,
            isTest = false
        )

        return Result.success()
    }
}
