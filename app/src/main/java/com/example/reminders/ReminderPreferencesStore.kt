package com.example.reminders

import android.content.Context
import android.content.SharedPreferences
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.VolumeUnit

data class LocalReminderSnapshot(
    val remindersEnabled: Boolean,
    val intervalMinutes: Long,
    val activeStartMinutes: Int,
    val activeEndMinutes: Int,
    val pauseWhenGoalMet: Boolean,
    val dailyGoalMl: Long,
    val todayIntakeMl: Long,
    val todayDateKey: String,
    val preferredUnit: VolumeUnit
)

class ReminderPreferencesStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveSettings(settings: HydrationSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.remindersEnabled)
            .putLong(KEY_INTERVAL_MIN, settings.reminderIntervalMinutes)
            .putInt(KEY_START_MIN, settings.activeStartMinutes.toInt())
            .putInt(KEY_END_MIN, settings.activeEndMinutes.toInt())
            .putBoolean(KEY_PAUSE_GOAL, settings.pauseWhenGoalMet)
            .putLong(KEY_DAILY_GOAL_ML, settings.dailyGoalMl)
            .putString(KEY_UNIT, settings.preferredUnit)
            .apply()
    }

    fun saveTodayProgress(dateKey: String, todayIntakeMl: Long) {
        prefs.edit()
            .putString(KEY_TODAY_DATE, dateKey)
            .putLong(KEY_TODAY_INTAKE_ML, todayIntakeMl)
            .apply()
    }

    fun readSnapshot(): LocalReminderSnapshot {
        val todayKey = HydrationFormatters.todayDateKey()
        val storedDate = prefs.getString(KEY_TODAY_DATE, todayKey) ?: todayKey
        val intake = if (storedDate == todayKey) prefs.getLong(KEY_TODAY_INTAKE_ML, 0L) else 0L
        return LocalReminderSnapshot(
            remindersEnabled = prefs.getBoolean(KEY_ENABLED, true),
            intervalMinutes = prefs.getLong(KEY_INTERVAL_MIN, HydrationSettings.DEFAULT_INTERVAL_MINUTES),
            activeStartMinutes = prefs.getInt(KEY_START_MIN, HydrationSettings.DEFAULT_ACTIVE_START_MINUTES.toInt()),
            activeEndMinutes = prefs.getInt(KEY_END_MIN, HydrationSettings.DEFAULT_ACTIVE_END_MINUTES.toInt()),
            pauseWhenGoalMet = prefs.getBoolean(KEY_PAUSE_GOAL, true),
            dailyGoalMl = prefs.getLong(KEY_DAILY_GOAL_ML, HydrationSettings.DEFAULT_DAILY_GOAL_ML),
            todayIntakeMl = intake,
            todayDateKey = todayKey,
            preferredUnit = VolumeUnit.fromRaw(prefs.getString(KEY_UNIT, VolumeUnit.ML.name))
        )
    }

    private companion object {
        const val PREFS_NAME = "aquatrack_reminder_prefs"
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_INTERVAL_MIN = "interval_minutes"
        const val KEY_START_MIN = "active_start_minutes"
        const val KEY_END_MIN = "active_end_minutes"
        const val KEY_PAUSE_GOAL = "pause_when_goal_met"
        const val KEY_DAILY_GOAL_ML = "daily_goal_ml"
        const val KEY_TODAY_INTAKE_ML = "today_intake_ml"
        const val KEY_TODAY_DATE = "today_date_key"
        const val KEY_UNIT = "preferred_unit"
    }
}
