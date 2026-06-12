package com.example.fastingguardian.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.FastingState
import com.example.fastingguardian.util.GuardServiceController
import com.example.fastingguardian.util.PermissionHelper
import com.example.fastingguardian.util.TimeCalculator
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class HomeUiState(
    val fastingState: FastingState = FastingState.FASTING,
    val eatingWindowText: String = "12:00 - 20:00",
    val timeRemainingMillis: Long = 0,
    val timeRemainingText: String = "",
    val guardEnabled: Boolean = false,
    val serviceRunning: Boolean = false,
    val hasUsageStatsPermission: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val todayRiskCount: Int = 0,
    val todayCloseCount: Int = 0,
    val todayGuardHours: Float = 0f,
    val todayGoalCompleted: Boolean = false,
    val isLoading: Boolean = true
)

class HomeViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            refreshState()
            while (true) {
                delay(1000L)
                refreshState(showLoading = false)
            }
        }
    }

    private suspend fun refreshState(showLoading: Boolean = true) {
        if (showLoading) {
            _uiState.value = _uiState.value.copy(isLoading = true)
        }

        val settings = app.guardRepository.settingsFlow.first()
        val hasPermission = PermissionHelper.hasUsageStatsPermission(app)
        val hasOverlayPermission = PermissionHelper.canDrawOverlays(app)
        val hasAccessibilityPermission =
            PermissionHelper.hasAccessibilityServicePermission(app)
        val eatingStart = TimeCalculator.parseTime(settings.eatingStartTime)
        val eatingEnd = TimeCalculator.parseTime(settings.eatingEndTime)
        val currentTime = LocalTime.now()
        val fastingState = TimeCalculator.calculateFastingState(currentTime, eatingStart, eatingEnd)
        val timeRemaining = TimeCalculator.calculateTimeRemaining(
            currentTime,
            eatingStart,
            eatingEnd,
            fastingState
        )
        val riskCount = app.riskEventRepository.getTodayWarningCount()
        val closeCount = app.guardRepository.getTodayStopCount()

        if (
            settings.guardEnabled &&
            hasPermission &&
            hasOverlayPermission &&
            !GuardServiceController.isRunning()
        ) {
            app.monitoredAppRepository.ensureDefaultApps()
            GuardServiceController.start(app)
        }

        _uiState.value = _uiState.value.copy(
            fastingState = fastingState,
            eatingWindowText = "${settings.eatingStartTime} - ${settings.eatingEndTime}",
            timeRemainingMillis = timeRemaining,
            timeRemainingText = TimeCalculator.formatTimeRemaining(timeRemaining),
            guardEnabled = settings.guardEnabled,
            serviceRunning = GuardServiceController.isRunning(),
            hasUsageStatsPermission = hasPermission,
            hasOverlayPermission = hasOverlayPermission,
            hasAccessibilityPermission = hasAccessibilityPermission,
            todayRiskCount = riskCount,
            todayCloseCount = closeCount,
            isLoading = false
        )
    }

    fun toggleGuard() {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            val newEnabled = !settings.guardEnabled
            app.guardRepository.setGuardEnabled(newEnabled)

            if (newEnabled) {
                app.monitoredAppRepository.ensureDefaultApps()
                GuardServiceController.start(app)
                app.guardRepository.recordGuardEvent(GuardEventType.GUARD_STARTED)
            } else {
                GuardServiceController.stop(app)
                app.guardRepository.recordGuardEvent(
                    GuardEventType.GUARD_STOP_REQUESTED,
                    fastingState = _uiState.value.fastingState == FastingState.FASTING
                )
            }
            refreshState(showLoading = false)
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            refreshState(showLoading = false)
        }
    }
}
