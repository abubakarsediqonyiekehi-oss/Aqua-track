package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HydrationRepository
import com.example.model.BeverageType
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.UiState
import com.example.model.VolumeUnit
import com.example.model.WaterIntakeLog
import com.example.reminders.ReminderPreferencesStore
import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayHydrationSummary(
    val dateKey: String,
    val dayShortLabel: String,
    val fullDateLabel: String,
    val totalMl: Long,
    val goalMl: Long
)

class HydrationViewModel(
    private val repository: HydrationRepository,
    private val reminderScheduler: ReminderScheduler,
    private val reminderStore: ReminderPreferencesStore
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val settingsState: StateFlow<UiState<HydrationSettings>> =
        repository.observeSettings()
            .map<HydrationSettings, UiState<HydrationSettings>> { UiState.Success(it) }
            .onEach { state ->
                if (state is UiState.Success) {
                    reminderStore.saveSettings(state.data)
                    reminderScheduler.syncSchedule(state.data)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing hydration settings", error)
                emit(UiState.Error(error.localizedMessage ?: "Failed to load settings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val logsState: StateFlow<UiState<List<WaterIntakeLog>>> =
        repository.observeIntakeLogs()
            .map<List<WaterIntakeLog>, UiState<List<WaterIntakeLog>>> { UiState.Success(it) }
            .onEach { state ->
                if (state is UiState.Success) {
                    val todayKey = HydrationFormatters.todayDateKey()
                    val todayMl = state.data
                        .filter { it.dateKey == todayKey }
                        .sumOf { it.amountMl }
                    reminderStore.saveTodayProgress(todayKey, todayMl)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing intake logs", error)
                emit(UiState.Error(error.localizedMessage ?: "Failed to load water logs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureSettingsExist()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun logDrink(
        amountMl: Long,
        beverageType: BeverageType = BeverageType.WATER,
        note: String? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val dateKey = HydrationFormatters.todayDateKey(now)
            val result = repository.addIntakeLog(
                amountMl = amountMl,
                beverageType = beverageType,
                dateKey = dateKey,
                loggedAtMillis = now,
                note = note
            )
            result.onSuccess {
                val unit = (settingsState.value as? UiState.Success)?.data?.unitEnum ?: VolumeUnit.ML
                _snackbarMessage.value = "Added ${HydrationFormatters.formatVolume(amountMl, unit)}"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not save drink"
            }
        }
    }

    fun updateDrink(
        logId: String,
        amountMl: Long,
        beverageType: BeverageType,
        note: String?
    ) {
        viewModelScope.launch {
            val result = repository.updateIntakeLog(
                logId = logId,
                amountMl = amountMl,
                beverageType = beverageType,
                note = note
            )
            result.onSuccess {
                _snackbarMessage.value = "Entry updated"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update entry"
            }
        }
    }

    fun deleteDrink(logId: String) {
        viewModelScope.launch {
            val result = repository.deleteIntakeLog(logId)
            result.onSuccess {
                _snackbarMessage.value = "Entry removed"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not delete entry"
            }
        }
    }

    fun updateSettings(updated: HydrationSettings, feedback: String? = null) {
        reminderStore.saveSettings(updated)
        reminderScheduler.syncSchedule(updated)
        viewModelScope.launch {
            val result = repository.saveSettings(
                dailyGoalMl = updated.dailyGoalMl,
                remindersEnabled = updated.remindersEnabled,
                reminderIntervalMinutes = updated.reminderIntervalMinutes,
                activeStartMinutes = updated.activeStartMinutes,
                activeEndMinutes = updated.activeEndMinutes,
                pauseWhenGoalMet = updated.pauseWhenGoalMet,
                preferredUnit = updated.unitEnum
            )
            result.onSuccess {
                if (feedback != null) {
                    _snackbarMessage.value = feedback
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to save settings"
            }
        }
    }

    fun sendTestNotification() {
        val posted = reminderScheduler.sendTestNotification()
        _snackbarMessage.value = if (posted) {
            "Test reminder sent to your notification tray"
        } else {
            "Please grant notification permission first"
        }
    }

    fun buildLast7Days(logs: List<WaterIntakeLog>, goalMl: Long): List<DayHydrationSummary> {
        val groupedByDate = logs.groupBy { it.dateKey }
            .mapValues { entry -> entry.value.sumOf { it.amountMl } }

        val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormatter = SimpleDateFormat("EEE", Locale.US)
        val fullFormatter = SimpleDateFormat("EEE, MMM d", Locale.US)

        return (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val date: Date = cal.time
            val key = keyFormatter.format(date)
            DayHydrationSummary(
                dateKey = key,
                dayShortLabel = if (offset == 0) "Today" else dayFormatter.format(date),
                fullDateLabel = if (offset == 0) "Today" else fullFormatter.format(date),
                totalMl = groupedByDate[key] ?: 0L,
                goalMl = goalMl
            )
        }
    }

    fun calculateStreakDays(logs: List<WaterIntakeLog>, goalMl: Long): Int {
        val totalsByDate = logs.groupBy { it.dateKey }
            .mapValues { entry -> entry.value.sumOf { it.amountMl } }
        val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val todayKey = keyFormatter.format(cal.time)
        var streak = 0

        if ((totalsByDate[todayKey] ?: 0L) >= goalMl) {
            streak = 1
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        while (true) {
            val key = keyFormatter.format(cal.time)
            if ((totalsByDate[key] ?: 0L) >= goalMl) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    private companion object {
        const val TAG = "HydrationVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
