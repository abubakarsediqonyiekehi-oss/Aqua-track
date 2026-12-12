package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.HydrationSettings
import com.example.model.WaterIntakeLog

@Entity(tableName = "hydration_settings")
data class HydrationSettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val dailyGoalMl: Long = HydrationSettings.DEFAULT_DAILY_GOAL_ML,
    val remindersEnabled: Boolean = true,
    val reminderIntervalMinutes: Long = HydrationSettings.DEFAULT_INTERVAL_MINUTES,
    val activeStartMinutes: Long = HydrationSettings.DEFAULT_ACTIVE_START_MINUTES,
    val activeEndMinutes: Long = HydrationSettings.DEFAULT_ACTIVE_END_MINUTES,
    val pauseWhenGoalMet: Boolean = true,
    val preferredUnit: String = "ML"
) {
    fun toDomain(): HydrationSettings = HydrationSettings(
        dailyGoalMl = dailyGoalMl,
        remindersEnabled = remindersEnabled,
        reminderIntervalMinutes = reminderIntervalMinutes,
        activeStartMinutes = activeStartMinutes,
        activeEndMinutes = activeEndMinutes,
        pauseWhenGoalMet = pauseWhenGoalMet,
        preferredUnit = preferredUnit
    )

    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "water_intake_logs")
data class WaterIntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMl: Long,
    val beverageType: String,
    val dateKey: String,
    val loggedAtMillis: Long,
    val note: String? = null
) {
    fun toDomain(): WaterIntakeLog = WaterIntakeLog(
        id = id.toString(),
        amountMl = amountMl,
        beverageType = beverageType,
        dateKey = dateKey,
        loggedAtMillis = loggedAtMillis,
        note = note
    )
}
