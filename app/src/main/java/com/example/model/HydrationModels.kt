package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class BeverageType(val label: String) {
    WATER("Pure Water"),
    SPARKLING("Sparkling"),
    TEA("Herbal Tea"),
    INFUSED("Infused");

    companion object {
        fun fromRaw(raw: String?): BeverageType =
            entries.firstOrNull { it.name == raw } ?: WATER
    }
}

enum class VolumeUnit(val shortLabel: String) {
    ML("ml"),
    OZ("fl oz");

    companion object {
        fun fromRaw(raw: String?): VolumeUnit =
            entries.firstOrNull { it.name == raw } ?: ML
    }
}

data class HydrationSettings(
    val dailyGoalMl: Long = DEFAULT_DAILY_GOAL_ML,
    val remindersEnabled: Boolean = true,
    val reminderIntervalMinutes: Long = DEFAULT_INTERVAL_MINUTES,
    val activeStartMinutes: Long = DEFAULT_ACTIVE_START_MINUTES,
    val activeEndMinutes: Long = DEFAULT_ACTIVE_END_MINUTES,
    val pauseWhenGoalMet: Boolean = true,
    val preferredUnit: String = VolumeUnit.ML.name
) {
    val unitEnum: VolumeUnit
        get() = VolumeUnit.fromRaw(preferredUnit)

    companion object {
        const val DEFAULT_DAILY_GOAL_ML = 2500L
        const val DEFAULT_INTERVAL_MINUTES = 60L
        const val DEFAULT_ACTIVE_START_MINUTES = 8 * 60L // 08:00
        const val DEFAULT_ACTIVE_END_MINUTES = 22 * 60L  // 22:00
    }
}

data class WaterIntakeLog(
    val id: String = "",
    val amountMl: Long = 0L,
    val beverageType: String = BeverageType.WATER.name,
    val dateKey: String = "",
    val loggedAtMillis: Long = 0L,
    val note: String? = null
) {
    val beverageEnum: BeverageType
        get() = BeverageType.fromRaw(beverageType)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object HydrationFormatters {
    private const val ML_PER_FL_OZ = 29.5735

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(nowMillis))
    }

    fun formatVolume(amountMl: Long, unit: VolumeUnit): String {
        return when (unit) {
            VolumeUnit.ML -> "%,d ml".format(Locale.US, amountMl)
            VolumeUnit.OZ -> {
                val oz = (amountMl / ML_PER_FL_OZ).roundToInt()
                "$oz fl oz"
            }
        }
    }

    fun formatMinutesOfDay(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }

    fun formatIntervalLabel(minutes: Long): String {
        return when {
            minutes < 60L -> "$minutes min"
            minutes % 60L == 0L -> {
                val hrs = minutes / 60L
                if (hrs == 1L) "1 hour" else "$hrs hours"
            }
            else -> {
                val hrs = minutes / 60L
                val rem = minutes % 60L
                "${hrs}h ${rem}m"
            }
        }
    }

    fun formatTimeFromMillis(millis: Long): String {
        val formatter = SimpleDateFormat("h:mm a", Locale.US)
        return formatter.format(Date(millis))
    }

    fun isWithinActiveHours(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        return when {
            startMinutes == endMinutes -> true
            startMinutes < endMinutes -> nowMinutes in startMinutes..endMinutes
            else -> nowMinutes >= startMinutes || nowMinutes <= endMinutes
        }
    }
}
