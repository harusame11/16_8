package com.example.fastingguardian.ui.screens.fastingplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fastingguardian.FastingGuardianApp
import com.example.fastingguardian.util.TimeCalculator
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class FastingPlanOption(
    val mode: String,
    val fastingHours: Long,
    val eatingHours: Long
)

data class FastingPlanUiState(
    val fastingMode: String = "16:8",
    val fastingStartTime: String = "20:00",
    val fastingEndTime: String = "12:00",
    val eatingStartTime: String = "12:00",
    val eatingEndTime: String = "20:00",
    val options: List<FastingPlanOption> = FastingPlanViewModel.DEFAULT_OPTIONS
)

class FastingPlanViewModel : ViewModel() {

    private val app = FastingGuardianApp.instance
    private val _uiState = MutableStateFlow(FastingPlanUiState())
    val uiState: StateFlow<FastingPlanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = app.guardRepository.settingsFlow.first()
            val option = optionFor(settings.fastingMode)
            val fastingStart = TimeCalculator.parseTime(settings.eatingEndTime)
            _uiState.value = buildState(
                option = option,
                fastingStart = fastingStart,
                eatingStartTime = settings.eatingStartTime,
                eatingEndTime = settings.eatingEndTime
            )
        }
    }

    fun setFastingMode(mode: String) {
        viewModelScope.launch {
            val option = optionFor(mode)
            val fastingStart = TimeCalculator.parseTime(_uiState.value.fastingStartTime)
            savePlan(option, fastingStart)
        }
    }

    fun setFastingStartTime(time: String) {
        viewModelScope.launch {
            val option = optionFor(_uiState.value.fastingMode)
            savePlan(option, TimeCalculator.parseTime(time))
        }
    }

    private suspend fun savePlan(option: FastingPlanOption, fastingStart: LocalTime) {
        val fastingEnd = fastingStart.plusHours(option.fastingHours)
        val eatingStart = formatTime(fastingEnd)
        val eatingEnd = formatTime(fastingStart)

        app.guardRepository.setFastingMode(option.mode)
        app.guardRepository.setEatingTimes(eatingStart, eatingEnd)
        _uiState.value = buildState(
            option = option,
            fastingStart = fastingStart,
            eatingStartTime = eatingStart,
            eatingEndTime = eatingEnd
        )
    }

    private fun buildState(
        option: FastingPlanOption,
        fastingStart: LocalTime,
        eatingStartTime: String,
        eatingEndTime: String
    ): FastingPlanUiState {
        return FastingPlanUiState(
            fastingMode = option.mode,
            fastingStartTime = formatTime(fastingStart),
            fastingEndTime = formatTime(fastingStart.plusHours(option.fastingHours)),
            eatingStartTime = eatingStartTime,
            eatingEndTime = eatingEndTime
        )
    }

    private fun optionFor(mode: String): FastingPlanOption {
        return DEFAULT_OPTIONS.firstOrNull { it.mode == mode } ?: DEFAULT_OPTIONS.first()
    }

    private fun formatTime(time: LocalTime): String = time.format(TIME_FORMATTER)

    companion object {
        val DEFAULT_OPTIONS = listOf(
            FastingPlanOption(mode = "16:8", fastingHours = 16, eatingHours = 8),
            FastingPlanOption(mode = "18:6", fastingHours = 18, eatingHours = 6),
            FastingPlanOption(mode = "20:4", fastingHours = 20, eatingHours = 4)
        )

        private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
    }
}
