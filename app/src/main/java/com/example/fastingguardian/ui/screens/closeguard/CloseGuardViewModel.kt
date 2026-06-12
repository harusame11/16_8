package com.example.fastingguardian.ui.screens.closeguard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.FastingState
import com.example.fastingguardian.util.GuardServiceController
import com.example.fastingguardian.util.TimeCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime

data class CloseGuardUiState(
    val isFasting: Boolean = true,
    val timeUntilEating: String = "",
    val todayDuration: String = "",
    val closeRequested: Boolean = false
)

class CloseGuardViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(CloseGuardUiState())
    val uiState: StateFlow<CloseGuardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            val eatingStart = TimeCalculator.parseTime(settings.eatingStartTime)
            val eatingEnd = TimeCalculator.parseTime(settings.eatingEndTime)
            val currentTime = LocalTime.now()
            val fastingState = TimeCalculator.calculateFastingState(currentTime, eatingStart, eatingEnd)
            val remaining = TimeCalculator.calculateTimeRemaining(currentTime, eatingStart, eatingEnd, fastingState)

            _uiState.value = CloseGuardUiState(
                isFasting = fastingState == FastingState.FASTING,
                timeUntilEating = TimeCalculator.formatTimeRemaining(remaining),
                todayDuration = "计算中..." // TODO: 基于 GuardEvent 计算今日已坚持时长
            )
        }
    }

    fun requestClose() {
        viewModelScope.launch {
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOP_REQUESTED,
                source = "close_guard_screen",
                fastingState = _uiState.value.isFasting
            )
            _uiState.value = _uiState.value.copy(closeRequested = true)
        }
    }

    fun confirmClose(supervisorPasswordUsed: Boolean = false, cooldownCompleted: Boolean = true) {
        viewModelScope.launch {
            app.guardRepository.setGuardEnabled(false)
            GuardServiceController.stop(app)
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOPPED,
                source = "close_guard_screen",
                fastingState = _uiState.value.isFasting,
                supervisorPasswordUsed = supervisorPasswordUsed,
                cooldownCompleted = cooldownCompleted,
                reason = if (_uiState.value.isFasting) "禁食期间主动关闭" else "进食期间关闭"
            )
        }
    }

    fun cancelClose() {
        viewModelScope.launch {
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOP_CANCELLED,
                source = "close_guard_screen",
                reason = "用户放弃关闭"
            )
        }
    }
}
