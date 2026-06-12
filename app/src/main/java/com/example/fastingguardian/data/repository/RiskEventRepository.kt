package com.example.fastingguardian.data.repository

import com.example.fastingguardian.data.local.db.dao.RiskEventDao
import com.example.fastingguardian.data.local.db.entity.RiskEventEntity
import com.example.fastingguardian.data.local.db.entity.RiskLevel
import com.example.fastingguardian.data.local.db.entity.UserAction
import com.example.fastingguardian.util.TimeCalculator
import kotlinx.coroutines.flow.Flow

class RiskEventRepository(private val dao: RiskEventDao) {

    fun getAll(): Flow<List<RiskEventEntity>> = dao.getAll()

    fun getTodayEvents(): Flow<List<RiskEventEntity>> {
        val (start, end) = TimeCalculator.getTodayRange()
        return dao.getTodayEvents(start, end)
    }

    suspend fun getTodayCount(): Int {
        val (start, end) = TimeCalculator.getTodayRange()
        return dao.getTodayCount(start, end)
    }

    suspend fun getTodayWarningCount(): Int {
        val (start, end) = TimeCalculator.getTodayRange()
        return dao.getTodayWarningCount(start, end)
    }

    suspend fun recordWarning(
        packageName: String,
        appName: String,
        riskLevel: RiskLevel,
        fastingState: Boolean,
        warningShown: Boolean = true
    ): Long {
        return dao.insert(
            RiskEventEntity(
                packageName = packageName,
                appName = appName,
                riskLevel = riskLevel,
                fastingState = fastingState,
                warningShown = warningShown,
                userAction = UserAction.UNKNOWN
            )
        )
    }

    suspend fun updateUserAction(eventId: Long, action: UserAction, note: String? = null) {
        dao.updateActionById(eventId, action, note)
    }

    suspend fun updateLatestUserActionByAppName(
        appName: String,
        action: UserAction,
        note: String? = null
    ) {
        dao.updateLatestActionByAppName(appName, action, note)
    }

    suspend fun updateLatestUserAction(action: UserAction, note: String? = null) {
        dao.updateLatestAction(action, note)
    }

    suspend fun recordCraving(packageName: String, appName: String): Long {
        return dao.insert(
            RiskEventEntity(
                packageName = packageName,
                appName = appName,
                riskLevel = RiskLevel.HIGH,
                fastingState = true,
                warningShown = true,
                userAction = UserAction.RECORDED_CRAVING,
                note = "用户自认冲动事件"
            )
        )
    }

    suspend fun deleteOldRecords(beforeTimestamp: Long) {
        dao.deleteOlderThan(beforeTimestamp)
    }
}
