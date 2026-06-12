package com.example.fastingguardian.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "monitored_app",
    indices = [Index(value = ["package_name"], unique = true)]
)
data class MonitoredAppEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "package_name")
    val packageName: String,

    @ColumnInfo(name = "app_name")
    val appName: String,

    @ColumnInfo(name = "category")
    val category: String = "custom",

    @ColumnInfo(name = "risk_level")
    val riskLevel: RiskLevel = RiskLevel.MEDIUM,

    @ColumnInfo(name = "enabled")
    val enabled: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

enum class RiskLevel {
    HIGH,   // 外卖、零食、快餐
    MEDIUM, // 电商、内容种草平台
    LOW     // 用户自定义观察类
}
