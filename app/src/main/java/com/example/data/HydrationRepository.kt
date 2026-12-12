package com.example.data

import com.example.data.local.HydrationDao
import com.example.data.local.HydrationSettingsEntity
import com.example.data.local.WaterIntakeEntity
import com.example.model.BeverageType
import com.example.model.HydrationSettings
import com.example.model.VolumeUnit
import com.example.model.WaterIntakeLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HydrationRepository(private val dao: HydrationDao) {

    fun observeSettings(): Flow<HydrationSettings> =
        dao.observeSettings().map { entity ->
            entity?.toDomain() ?: HydrationSettings()
        }

    fun observeIntakeLogs(): Flow<List<WaterIntakeLog>> =
        dao.observeIntakeLogs().map { list ->
            list.map { it.toDomain() }
        }

    suspend fun ensureSettingsExist(): Result<Unit> = try {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(HydrationSettingsEntity())
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveSettings(
        dailyGoalMl: Long,
        remindersEnabled: Boolean,
        reminderIntervalMinutes: Long,
        activeStartMinutes: Long,
        activeEndMinutes: Long,
        pauseWhenGoalMet: Boolean,
        preferredUnit: VolumeUnit
    ): Result<Unit> = try {
        require(dailyGoalMl in 500L..10000L) { "Daily goal must be between 500 and 10,000 ml" }
        require(reminderIntervalMinutes in 15L..480L) { "Reminder interval must be 15 to 480 min" }
        require(activeStartMinutes in 0L..1439L) { "Invalid start time" }
        require(activeEndMinutes in 0L..1439L) { "Invalid end time" }

        dao.upsertSettings(
            HydrationSettingsEntity(
                id = HydrationSettingsEntity.SINGLETON_ID,
                dailyGoalMl = dailyGoalMl,
                remindersEnabled = remindersEnabled,
                reminderIntervalMinutes = reminderIntervalMinutes,
                activeStartMinutes = activeStartMinutes,
                activeEndMinutes = activeEndMinutes,
                pauseWhenGoalMet = pauseWhenGoalMet,
                preferredUnit = preferredUnit.name
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addIntakeLog(
        amountMl: Long,
        beverageType: BeverageType,
        dateKey: String,
        loggedAtMillis: Long,
        note: String? = null
    ): Result<Unit> = try {
        require(amountMl in 1L..5000L) { "Amount must be between 1 and 5,000 ml" }
        require(dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date key" }
        require(loggedAtMillis >= 0L) { "Timestamp must be non-negative" }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(100)

        dao.insertLog(
            WaterIntakeEntity(
                amountMl = amountMl,
                beverageType = beverageType.name,
                dateKey = dateKey,
                loggedAtMillis = loggedAtMillis,
                note = cleanNote
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateIntakeLog(
        logId: String,
        amountMl: Long,
        beverageType: BeverageType,
        note: String?
    ): Result<Unit> = try {
        val numericId = logId.toLongOrNull() ?: error("Invalid log ID")
        require(amountMl in 1L..5000L) { "Amount must be between 1 and 5,000 ml" }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(100)

        dao.updateLog(
            id = numericId,
            amountMl = amountMl,
            beverageType = beverageType.name,
            note = cleanNote
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteIntakeLog(logId: String): Result<Unit> = try {
        val numericId = logId.toLongOrNull() ?: error("Invalid log ID")
        dao.deleteLogById(numericId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
