package com.example.fastingguardian.ui.screens.warningdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.data.local.db.entity.UserAction
import com.example.fastingguardian.util.FastingState
import com.example.fastingguardian.util.TimeCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime

data class WarningDetailUiState(
    val warningMessage: String = "",
    val timeRemaining: String = "",
    val encouragementText: String = ""
)

class WarningDetailViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(WarningDetailUiState())
    val uiState: StateFlow<WarningDetailUiState> = _uiState.asStateFlow()

    private val encouragementTexts = listOf(
        "每一次克制都是一次胜利。",
        "你不是在限制自己，而是在训练自己。",
        "延迟满足是最好的自律。",
        "今天的小坚持，就是明天的好习惯。"
    )

    init {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            val eatingStart = TimeCalculator.parseTime(settings.eatingStartTime)
            val eatingEnd = TimeCalculator.parseTime(settings.eatingEndTime)
            val currentTime = LocalTime.now()
            val fastingState = TimeCalculator.calculateFastingState(currentTime, eatingStart, eatingEnd)
            val remaining = TimeCalculator.calculateTimeRemaining(currentTime, eatingStart, eatingEnd, fastingState)

            _uiState.value = WarningDetailUiState(
                warningMessage = "当前处于禁食期，打开外卖或购物App可能导致冲动点餐。建议立即退出。",
                timeRemaining = TimeCalculator.formatTimeRemaining(remaining),
                encouragementText = encouragementTexts.random()
            )
        }
    }

    fun acknowledge() {
        // 记录已确认
        viewModelScope.launch {
            app.riskEventRepository.updateLatestUserAction(
                action = UserAction.ACKNOWLEDGED,
                note = "用户在提醒详情页确认"
            )
        }
    }
}
