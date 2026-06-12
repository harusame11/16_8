package com.example.fastingguardian.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.GuardEventType
import com.example.fastingguardian.util.GuardServiceController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SettingsUiState(
    val guardEnabled: Boolean = false,
    val cooldownSeconds: Int = 60,
    val supervisorPasswordEnabled: Boolean = false,
    val notificationEnabled: Boolean = true
)

class SettingsViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            app.guardRepository.settingsFlow.collect { settings ->
                _uiState.value = SettingsUiState(
                    guardEnabled = settings.guardEnabled,
                    cooldownSeconds = settings.cooldownSeconds,
                    supervisorPasswordEnabled = settings.supervisorPasswordEnabled,
                    notificationEnabled = settings.notificationEnabled
                )
            }
        }
    }

    fun toggleGuardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            app.guardRepository.setGuardEnabled(enabled)
            if (enabled) {
                app.monitoredAppRepository.ensureDefaultApps()
                GuardServiceController.start(app)
                app.guardRepository.recordGuardEvent(
                    eventType = GuardEventType.GUARD_STARTED,
                    source = "settings"
                )
            } else {
                GuardServiceController.stop(app)
                app.guardRepository.recordGuardEvent(
                    eventType = GuardEventType.GUARD_STOP_REQUESTED,
                    source = "settings"
                )
            }
        }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            app.guardRepository.setNotificationEnabled(enabled)
        }
    }

    fun setCooldownSeconds(seconds: Int) {
        viewModelScope.launch {
            app.guardRepository.setCooldownSeconds(seconds)
        }
    }
}
