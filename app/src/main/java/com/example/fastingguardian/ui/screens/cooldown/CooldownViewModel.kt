package com.example.fastingguardian.ui.screens.cooldown

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.GuardServiceController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class CooldownUiState(
    val totalSeconds: Int = 60,
    val remainingSeconds: Int = 60,
    val progress: Float = 0f,
    val isCompleted: Boolean = false,
    val requiresSupervisorPassword: Boolean = false,
    val encouragementText: String = "",
    val todayProgressText: String = "",
    val cooldownEventId: Long = 0
)

class CooldownViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(CooldownUiState())
    val uiState: StateFlow<CooldownUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    private val encouragementTexts = listOf(
        "你不是不能吃，而是在训练自己延迟满足。",
        "先喝一杯水，再做决定。",
        "冲动通常会很快下降。",
        "离进食窗口还有一段时间，再坚持一下。",
        "今天已经坚持了这么久，不要前功尽弃。"
    )

    init {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            val cooldownSeconds = settings.cooldownSeconds
            val textIndex = (0 until encouragementTexts.size).random()

            _uiState.value = _uiState.value.copy(
                totalSeconds = cooldownSeconds,
                remainingSeconds = cooldownSeconds,
                encouragementText = encouragementTexts[textIndex],
                requiresSupervisorPassword = settings.supervisorPasswordEnabled
            )

            // 记录冷静期开始
            val eventId = app.guardRepository.startCooldown(cooldownSeconds)
            _uiState.value = _uiState.value.copy(cooldownEventId = eventId)

            startCountdown()
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            val totalSeconds = _uiState.value.totalSeconds
            for (remaining in totalSeconds downTo 0) {
                _uiState.value = _uiState.value.copy(
                    remainingSeconds = remaining,
                    progress = (totalSeconds - remaining).toFloat() / totalSeconds.toFloat()
                )
                if (remaining > 0) {
                    delay(1000L)
                }
            }
            _uiState.value = _uiState.value.copy(isCompleted = true)
        }
    }

    fun abandonCooldown() {
        viewModelScope.launch {
            if (_uiState.value.cooldownEventId > 0) {
                app.guardRepository.cancelCooldown(_uiState.value.cooldownEventId)
            }
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOP_CANCELLED,
                source = "cooldown_screen",
                reason = "冷静期中放弃关闭"
            )
            countdownJob?.cancel()
        }
    }

    fun completeCooldown() {
        viewModelScope.launch {
            if (_uiState.value.cooldownEventId > 0) {
                app.guardRepository.completeCooldown(
                    _uiState.value.cooldownEventId,
                    if (_uiState.value.requiresSupervisorPassword) "awaiting_password" else "guard_closed"
                )
            }
        }
    }

    fun finalizeClose() {
        viewModelScope.launch {
            app.guardRepository.setGuardEnabled(false)
            GuardServiceController.stop(app)
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOPPED,
                source = "cooldown_completed",
                cooldownCompleted = true
            )
        }
    }
}
