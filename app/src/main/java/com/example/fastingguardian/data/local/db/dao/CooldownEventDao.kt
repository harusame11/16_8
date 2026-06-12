package com.example.fastingguardian.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fastingguardian.data.local.db.entity.CooldownEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CooldownEventDao {

    @Query("SELECT * FROM cooldown_event ORDER BY start_time DESC")
    fun getAll(): Flow<List<CooldownEventEntity>>

    @Query("SELECT * FROM cooldown_event WHERE start_time >= :startOfDay AND start_time < :endOfDay ORDER BY start_time DESC")
    fun getTodayEvents(startOfDay: Long, endOfDay: Long): Flow<List<CooldownEventEntity>>

    @Insert
    suspend fun insert(entity: CooldownEventEntity): Long

    @Query("UPDATE cooldown_event SET end_time = :endTime, completed = :completed, cancelled = :cancelled, result = :result WHERE id = :id")
    suspend fun updateResult(id: Long, endTime: Long, completed: Boolean, cancelled: Boolean, result: String)
}
