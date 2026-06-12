package com.example.fastingguardian.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.fastingguardian.data.local.db.entity.RiskEventEntity
import com.example.fastingguardian.data.local.db.entity.UserAction
import kotlinx.coroutines.flow.Flow

@Dao
interface RiskEventDao {

    @Query("SELECT * FROM risk_event ORDER BY event_time DESC")
    fun getAll(): Flow<List<RiskEventEntity>>

    @Query("SELECT * FROM risk_event WHERE event_time >= :startOfDay AND event_time < :endOfDay ORDER BY event_time DESC")
    fun getTodayEvents(startOfDay: Long, endOfDay: Long): Flow<List<RiskEventEntity>>

    @Query("SELECT COUNT(*) FROM risk_event WHERE event_time >= :startOfDay AND event_time < :endOfDay")
    suspend fun getTodayCount(startOfDay: Long, endOfDay: Long): Int

    @Query("SELECT COUNT(*) FROM risk_event WHERE event_time >= :startOfDay AND event_time < :endOfDay AND warning_shown = 1")
    suspend fun getTodayWarningCount(startOfDay: Long, endOfDay: Long): Int

    @Insert
    suspend fun insert(entity: RiskEventEntity): Long

    @Query("UPDATE risk_event SET user_action = :action, note = :note WHERE id = :eventId")
    suspend fun updateActionById(eventId: Long, action: UserAction, note: String?)

    @Query(
        """
        UPDATE risk_event
        SET user_action = :action, note = :note
        WHERE id = (
            SELECT id FROM risk_event
            WHERE app_name = :appName
            ORDER BY event_time DESC
            LIMIT 1
        )
        """
    )
    suspend fun updateLatestActionByAppName(
        appName: String,
        action: UserAction,
        note: String?
    )

    @Query(
        """
        UPDATE risk_event
        SET user_action = :action, note = :note
        WHERE id = (
            SELECT id FROM risk_event
            ORDER BY event_time DESC
            LIMIT 1
        )
        """
    )
    suspend fun updateLatestAction(action: UserAction, note: String?)

    @Query("DELETE FROM risk_event WHERE event_time < :before")
    suspend fun deleteOlderThan(before: Long)
}
