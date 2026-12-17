package com.pocketwatch.app.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.pocketwatch.app.core.database.entity.ActivityLogRow
import com.pocketwatch.app.core.database.entity.ConsumptionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsumptionLogDao {

    @Query("SELECT * FROM consumption_logs WHERE mediaItemId = :mediaItemId ORDER BY consumedAt DESC")
    fun observeLogsForMedia(mediaItemId: Long): Flow<List<ConsumptionLogEntity>>

    @Transaction
    @Query("SELECT * FROM consumption_logs ORDER BY consumedAt DESC LIMIT :limit")
    fun observeRecentActivity(limit: Int): Flow<List<ActivityLogRow>>

    @Transaction
    @Query("SELECT * FROM consumption_logs ORDER BY consumedAt DESC")
    fun observeAllActivity(): Flow<List<ActivityLogRow>>

    @Query("SELECT * FROM consumption_logs")
    suspend fun getAllLogsOnce(): List<ConsumptionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ConsumptionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ConsumptionLogEntity>)

    @Delete
    suspend fun delete(log: ConsumptionLogEntity)

    @Query("DELETE FROM consumption_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM consumption_logs")
    suspend fun deleteAll()
}
