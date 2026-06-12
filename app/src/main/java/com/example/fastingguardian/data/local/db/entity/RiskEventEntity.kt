package com.example.fastingguardian.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "risk_event")
data class RiskEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "event_time")
    val eventTime: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "package_name")
    val packageName: String,

    @ColumnInfo(name = "app_name")
    val appName: String,

    @ColumnInfo(name = "risk_level")
    val riskLevel: RiskLevel = RiskLevel.MEDIUM,

    @ColumnInfo(name = "fasting_state")
    val fastingState: Boolean = true,

    @ColumnInfo(name = "warning_shown")
    val warningShown: Boolean = true,

    @ColumnInfo(name = "user_action")
    val userAction: UserAction = UserAction.UNKNOWN,

    @ColumnInfo(name = "note")
    val note: String? = null
)

enum class UserAction {
    IGNORED,
    ACKNOWLEDGED,
    OPENED_FASTING_PAGE,
    RECORDED_CRAVING,
    UNKNOWN
}
