package com.example.fastingguardian.ui.screens.todayrecord

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.RiskEventEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class TodayRecordUiState(
    val riskEvents: List<RiskEventEntity> = emptyList(),
    val totalRiskEvents: Int = 0,
    val totalCloseEvents: Int = 0,
    val totalCancelled: Int = 0
)

class TodayRecordViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(TodayRecordUiState())
    val uiState: StateFlow<TodayRecordUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                app.riskEventRepository.getTodayEvents(),
                app.guardRepository.getTodayGuardEvents()
            ) { riskEvents, guardEvents ->
                TodayRecordUiState(
                    riskEvents = riskEvents,
                    totalRiskEvents = riskEvents.size,
                    totalCloseEvents = guardEvents.count {
                        it.eventType == com.example.fastingguardian.data.local.db.entity.GuardEventType.GUARD_STOPPED
                    },
                    totalCancelled = guardEvents.count {
                        it.eventType == com.example.fastingguardian.data.local.db.entity.GuardEventType.GUARD_STOP_CANCELLED
                    }
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}
