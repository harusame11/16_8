package com.example.fastingguardian.ui.screens.supervisorpassword

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.GuardServiceController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SupervisorPasswordUiState(
    val isSettingUp: Boolean = false,
    val errorCount: Int = 0,
    val isLocked: Boolean = false,
    val lockMinutes: Int = 0,
    val passwordVerified: Boolean = false
)

class SupervisorPasswordViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(SupervisorPasswordUiState())
    val uiState: StateFlow<SupervisorPasswordUiState> = _uiState.asStateFlow()

    // MVP 简化实现：密码存储在 DataStore 中
    // 生产环境应使用加密存储（如 EncryptedSharedPreferences）

    init {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            _uiState.value = _uiState.value.copy(
                isSettingUp = !settings.supervisorPasswordEnabled
            )
        }
    }

    fun submitPassword(password: String) {
        viewModelScope.launch {
            if (_uiState.value.isSettingUp) {
                // 首次设置密码
                // TODO: 实际存储密码哈希值
                app.guardRepository.setSupervisorPasswordEnabled(true)
                _uiState.value = _uiState.value.copy(
                    isSettingUp = false,
                    passwordVerified = true
                )
            } else {
                // 验证密码
                // TODO: 实际验证密码哈希值
                val success = true // 占位实现
                if (success) {
                    _uiState.value = _uiState.value.copy(
                        passwordVerified = true,
                        errorCount = 0
                    )
                } else {
                    val newCount = _uiState.value.errorCount + 1
                    if (newCount >= 5) {
                        lockForMinutes(30)
                    } else if (newCount >= 3) {
                        lockForMinutes(5)
                    }
                    _uiState.value = _uiState.value.copy(errorCount = newCount)
                }
            }
        }
    }

    private suspend fun lockForMinutes(minutes: Int) {
        _uiState.value = _uiState.value.copy(isLocked = true, lockMinutes = minutes)
        delay(minutes * 60 * 1000L)
        _uiState.value = _uiState.value.copy(isLocked = false, lockMinutes = 0, errorCount = 0)
    }

    fun finalizeGuardCloseAfterVerification() {
        viewModelScope.launch {
            app.guardRepository.setGuardEnabled(false)
            GuardServiceController.stop(app)
            app.guardRepository.recordGuardEvent(
                eventType = GuardEventType.GUARD_STOPPED,
                source = "supervisor_password",
                supervisorPasswordUsed = true,
                cooldownCompleted = true
            )
        }
    }
}
