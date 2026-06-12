package com.example.fastingguardian.data.repository

import com.example.fastingguardian.data.local.datastore.UserPreferences
import com.example.fastingguardian.data.local.datastore.UserSettingsData
import com.example.fastingguardian.data.local.db.dao.CooldownEventDao
import com.example.fastingguardian.data.local.db.dao.GuardEventDao
import com.example.fastingguardian.data.local.db.entity.CooldownEventEntity
import com.example.fastingguardian.data.local.db.entity.GuardEventEntity
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.TimeCalculator
import kotlinx.coroutines.flow.Flow

class GuardRepository(
    private val guardEventDao: GuardEventDao,
    private val cooldownEventDao: CooldownEventDao,
    private val userPreferences: UserPreferences
) {

    // ---- User Settings (DataStore) ----

    val settingsFlow: Flow<UserSettingsData> = userPreferences.settingsFlow

    suspend fun setEatingTimes(startTime: String, endTime: String) {
        userPreferences.setEatingTimes(startTime, endTime)
    }

    suspend fun setFastingMode(mode: String) {
        userPreferences.setFastingMode(mode)
    }

    suspend fun setGuardEnabled(enabled: Boolean) {
        userPreferences.setGuardEnabled(enabled)
    }

    suspend fun setCooldownSeconds(seconds: Int) {
        userPreferences.setCooldownSeconds(seconds)
    }

    suspend fun setSupervisorPasswordEnabled(enabled: Boolean) {
        userPreferences.setSupervisorPasswordEnabled(enabled)
    }

    suspend fun setNotificationEnabled(enabled: Boolean) {
        userPreferences.setNotificationEnabled(enabled)
    }

    suspend fun setFirstLaunch(completed: Boolean) {
        userPreferences.setFirstLaunch(completed)
    }

    suspend fun setPermissionDenied(denied: Boolean) {
        userPreferences.setPermissionDenied(denied)
    }

    // ---- Guard Events ----

    fun getTodayGuardEvents(): Flow<List<GuardEventEntity>> {
        val (start, end) = TimeCalculator.getTodayRange()
        return guardEventDao.getTodayEvents(start, end)
    }

    suspend fun recordGuardEvent(
        eventType: GuardEventType,
        source: String = "app",
        fastingState: Boolean = true,
        reason: String? = null,
        supervisorPasswordUsed: Boolean = false,
        cooldownCompleted: Boolean = false
    ): Long {
        return guardEventDao.insert(
            GuardEventEntity(
                eventType = eventType,
                source = source,
                fastingState = fastingState,
                reason = reason,
                supervisorPasswordUsed = supervisorPasswordUsed,
                cooldownCompleted = cooldownCompleted
            )
        )
    }

    suspend fun getTodayStopCount(): Int {
        val (start, end) = TimeCalculator.getTodayRange()
        return guardEventDao.getTodayEventCountByType(start, end, GuardEventType.GUARD_STOPPED)
    }

    suspend fun getTodayStopRequestCount(): Int {
        val (start, end) = TimeCalculator.getTodayRange()
        return guardEventDao.getTodayEventCountByType(start, end, GuardEventType.GUARD_STOP_REQUESTED)
    }

    suspend fun getTodayStopCancelledCount(): Int {
        val (start, end) = TimeCalculator.getTodayRange()
        return guardEventDao.getTodayEventCountByType(start, end, GuardEventType.GUARD_STOP_CANCELLED)
    }

    suspend fun getTodayFirstStartTime(): GuardEventEntity? {
        val (start, end) = TimeCalculator.getTodayRange()
        return guardEventDao.getTodayFirstStart(start, end)
    }

    // ---- Cooldown Events ----

    suspend fun startCooldown(durationSeconds: Int): Long {
        return cooldownEventDao.insert(
            CooldownEventEntity(
                startTime = System.currentTimeMillis(),
                durationSeconds = durationSeconds
            )
        )
    }

    suspend fun completeCooldown(eventId: Long, result: String) {
        cooldownEventDao.updateResult(
            id = eventId,
            endTime = System.currentTimeMillis(),
            completed = true,
            cancelled = false,
            result = result
        )
    }

    suspend fun cancelCooldown(eventId: Long) {
        cooldownEventDao.updateResult(
            id = eventId,
            endTime = System.currentTimeMillis(),
            completed = false,
            cancelled = true,
            result = "guard_kept"
        )
    }
}
