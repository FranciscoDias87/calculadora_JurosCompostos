package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.BrazilianFormatters
import com.example.domain.CompoundInterestEngine
import com.example.domain.SimulationInput
import com.example.domain.SimulationPreset
import com.example.domain.SimulationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class AppTab {
    SIMULATOR,
    SCHEDULE,
    COMPARE
}

data class PinnedScenario(
    val id: Long,
    val label: String,
    val result: SimulationResult
)

data class SimulatorUiState(
    val initialCapitalText: String = "5000",
    val monthlyContributionText: String = "500",
    val annualRateText: String = "12",
    val monthsText: String = "24",
    val capitalError: String? = null,
    val contributionError: String? = null,
    val rateError: String? = null,
    val monthsError: String? = null,
    val selectedPresetId: String? = "reserva",
    val result: SimulationResult = CompoundInterestEngine.simulate(
        CompoundInterestEngine.presets.first().input
    ),
    val inspectedMonthIndex: Int? = null,
    val showAnnualMilestonesOnly: Boolean = false,
    val pinnedScenarios: List<PinnedScenario> = emptyList(),
    val selectedTab: AppTab = AppTab.SIMULATOR,
    val showInfoDialog: Boolean = false
)

class SimulatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SimulatorUiState())
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    private var nextScenarioId = 1L

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setInfoDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showInfoDialog = visible) }
    }

    fun onInitialCapitalChanged(value: String) {
        _uiState.update { state ->
            val updated = state.copy(initialCapitalText = value, selectedPresetId = null)
            recalculate(updated)
        }
    }

    fun onMonthlyContributionChanged(value: String) {
        _uiState.update { state ->
            val updated = state.copy(monthlyContributionText = value, selectedPresetId = null)
            recalculate(updated)
        }
    }

    fun onAnnualRateChanged(value: String) {
        _uiState.update { state ->
            val updated = state.copy(annualRateText = value, selectedPresetId = null)
            recalculate(updated)
        }
    }

    fun onMonthsChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }
        _uiState.update { state ->
            val updated = state.copy(monthsText = digitsOnly, selectedPresetId = null)
            recalculate(updated)
        }
    }

    fun selectMonthsQuick(months: Int) {
        _uiState.update { state ->
            val updated = state.copy(monthsText = months.toString(), selectedPresetId = null)
            recalculate(updated)
        }
    }

    fun adjustAnnualRate(delta: Double) {
        _uiState.update { state ->
            val current = BrazilianFormatters.parseDecimalInput(state.annualRateText)
                ?: state.result.input.annualRatePercent
            val next = (current + delta).coerceIn(0.0, 500.0)
            val formatted = if (next % 1.0 == 0.0) {
                next.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", next).replace('.', ',')
            }
            recalculate(state.copy(annualRateText = formatted, selectedPresetId = null))
        }
    }

    fun applyPreset(preset: SimulationPreset) {
        _uiState.update { state ->
            val input = preset.input
            val updated = state.copy(
                initialCapitalText = formatNumberForInput(input.initialCapital),
                monthlyContributionText = formatNumberForInput(input.monthlyContribution),
                annualRateText = formatNumberForInput(input.annualRatePercent),
                monthsText = input.months.toString(),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
                selectedPresetId = preset.id,
                inspectedMonthIndex = null
            )
            updated.copy(result = CompoundInterestEngine.simulate(input))
        }
    }

    fun resetToDefault() {
        applyPreset(CompoundInterestEngine.presets.first())
    }

    fun inspectMonth(index: Int?) {
        _uiState.update { it.copy(inspectedMonthIndex = index) }
    }

    fun toggleAnnualMilestonesOnly(annualOnly: Boolean) {
        _uiState.update { it.copy(showAnnualMilestonesOnly = annualOnly) }
    }

    fun pinCurrentScenario(): Boolean {
        var added = false
        _uiState.update { state ->
            val current = state.result
            val alreadyExists = state.pinnedScenarios.any { it.result.input == current.input }
            if (alreadyExists && state.pinnedScenarios.isNotEmpty()) {
                return@update state
            }
            val label = "Cenário ${nextScenarioId}"
            val pinned = PinnedScenario(
                id = nextScenarioId++,
                label = label,
                result = current
            )
            added = true
            val list = (state.pinnedScenarios + pinned).takeLast(4)
            state.copy(pinnedScenarios = list)
        }
        return added
    }

    fun loadPinnedScenario(scenario: PinnedScenario) {
        val input = scenario.result.input
        _uiState.update { state ->
            state.copy(
                initialCapitalText = formatNumberForInput(input.initialCapital),
                monthlyContributionText = formatNumberForInput(input.monthlyContribution),
                annualRateText = formatNumberForInput(input.annualRatePercent),
                monthsText = input.months.toString(),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
                selectedPresetId = null,
                inspectedMonthIndex = null,
                result = scenario.result,
                selectedTab = AppTab.SIMULATOR
            )
        }
    }

    fun removePinnedScenario(id: Long) {
        _uiState.update { state ->
            state.copy(pinnedScenarios = state.pinnedScenarios.filterNot { it.id == id })
        }
    }

    fun clearPinnedScenarios() {
        _uiState.update { it.copy(pinnedScenarios = emptyList()) }
    }

    private fun recalculate(state: SimulatorUiState): SimulatorUiState {
        val capital = BrazilianFormatters.parseDecimalInput(state.initialCapitalText)
        val contribution = BrazilianFormatters.parseDecimalInput(state.monthlyContributionText)
        val annualRate = BrazilianFormatters.parseDecimalInput(state.annualRateText)
        val months = state.monthsText.toIntOrNull()

        val capitalError = if (capital == null || capital < 0.0) "Valor inválido" else null
        val contributionError = if (contribution == null || contribution < 0.0) "Valor inválido" else null
        val rateError = if (annualRate == null || annualRate < 0.0 || annualRate > 500.0) {
            "Entre 0% e 500%"
        } else null
        val monthsError = if (months == null || months !in 1..600) {
            "Entre 1 e 600 meses"
        } else null

        val allValid = capitalError == null &&
            contributionError == null &&
            rateError == null &&
            monthsError == null

        val newResult = if (allValid) {
            CompoundInterestEngine.simulate(
                SimulationInput(
                    initialCapital = capital!!,
                    monthlyContribution = contribution!!,
                    annualRatePercent = annualRate!!,
                    months = months!!
                )
            )
        } else {
            state.result
        }

        val clampedInspect = state.inspectedMonthIndex?.let { idx ->
            if (idx in newResult.rows.indices) idx else null
        }

        return state.copy(
            capitalError = capitalError,
            contributionError = contributionError,
            rateError = rateError,
            monthsError = monthsError,
            result = newResult,
            inspectedMonthIndex = clampedInspect
        )
    }

    private fun formatNumberForInput(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).replace('.', ',')
        }
    }
}
