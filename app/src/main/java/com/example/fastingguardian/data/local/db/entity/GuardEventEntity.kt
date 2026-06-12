package com.example.fastingguardian.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "guard_event")
data class GuardEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "event_time")
    val eventTime: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "event_type")
    val eventType: GuardEventType,

    @ColumnInfo(name = "source")
    val source: String = "app",

    @ColumnInfo(name = "fasting_state")
    val fastingState: Boolean = true,

    @ColumnInfo(name = "reason")
    val reason: String? = null,

    @ColumnInfo(name = "supervisor_password_used")
    val supervisorPasswordUsed: Boolean = false,

    @ColumnInfo(name = "cooldown_completed")
    val cooldownCompleted: Boolean = false
)

enum class GuardEventType {
    GUARD_STARTED,
    GUARD_STOPPED,
    GUARD_STOP_REQUESTED,
    GUARD_STOP_CANCELLED,
    GUARD_RESTARTED,
    PERMISSION_MISSING,
    SERVICE_KILLED_SUSPECTED
}
