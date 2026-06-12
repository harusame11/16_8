package com.example.fastingguardian.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fastingguardian.data.local.db.entity.GuardEventEntity
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import kotlinx.coroutines.flow.Flow

@Dao
interface GuardEventDao {

    @Query("SELECT * FROM guard_event ORDER BY event_time DESC")
    fun getAll(): Flow<List<GuardEventEntity>>

    @Query("SELECT * FROM guard_event WHERE event_time >= :startOfDay AND event_time < :endOfDay ORDER BY event_time DESC")
    fun getTodayEvents(startOfDay: Long, endOfDay: Long): Flow<List<GuardEventEntity>>

    @Query("SELECT COUNT(*) FROM guard_event WHERE event_time >= :startOfDay AND event_time < :endOfDay AND event_type = :type")
    suspend fun getTodayEventCountByType(startOfDay: Long, endOfDay: Long, type: GuardEventType): Int

    @Query("SELECT * FROM guard_event WHERE event_time >= :startOfDay AND event_time < :endOfDay AND event_type = 'GUARD_STARTED' ORDER BY event_time ASC LIMIT 1")
    suspend fun getTodayFirstStart(startOfDay: Long, endOfDay: Long): GuardEventEntity?

    @Insert
    suspend fun insert(entity: GuardEventEntity): Long

    @Query("DELETE FROM guard_event WHERE event_time < :before")
    suspend fun deleteOlderThan(before: Long)
}
