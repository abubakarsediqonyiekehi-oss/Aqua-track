package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HydrationDao {
    @Query("SELECT * FROM hydration_settings WHERE id = ${HydrationSettingsEntity.SINGLETON_ID} LIMIT 1")
    fun observeSettings(): Flow<HydrationSettingsEntity?>

    @Query("SELECT * FROM hydration_settings WHERE id = ${HydrationSettingsEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getSettingsOnce(): HydrationSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: HydrationSettingsEntity)

    @Query("SELECT * FROM water_intake_logs ORDER BY loggedAtMillis DESC")
    fun observeIntakeLogs(): Flow<List<WaterIntakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterIntakeEntity)

    @Query("UPDATE water_intake_logs SET amountMl = :amountMl, beverageType = :beverageType, note = :note WHERE id = :id")
    suspend fun updateLog(id: Long, amountMl: Long, beverageType: String, note: String?)

    @Query("DELETE FROM water_intake_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)
}
