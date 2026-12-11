package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BcbRatesRepository
import com.example.data.DataStoreSimulatorStorage
import com.example.data.InMemorySimulatorStorage
import com.example.data.NetworkBcbRatesRepository
import com.example.data.SimulatorStorage
import com.example.data.StoredScenario
import com.example.data.ThemeMode
import com.example.domain.BcbRatesSyncUseCase
import com.example.domain.BcbSyncOutcome
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationFormValidator
import com.simulajuros.shared.SimulationPreset
import com.simulajuros.shared.SimulationResult
import com.simulajuros.shared.YearMonthValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class SimulatorViewModel(
    private val storage: SimulatorStorage = InMemorySimulatorStorage(),
    private val bcbRepository: BcbRatesRepository = NetworkBcbRatesRepository(),
    private val autoFetchBcbOnInit: Boolean = true,
    private val bcbRatesSyncUseCase: BcbRatesSyncUseCase = BcbRatesSyncUseCase(bcbRepository, storage)
) : ViewModel() {

    private val _uiState = MutableStateFlow(SimulatorUiState())
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    private var nextScenarioId = 1L

    init {
        viewModelScope.launch {
            val saved = storage.data.first()
            val loadedPinned = saved.pinnedScenarios.map { stored ->
                PinnedScenario(
                    id = stored.id,
                    label = stored.label,
                    result = CompoundInterestEngine.simulate(
                        stored.input,
                        referenceIpcaAnnual = saved.cachedBcbRates?.ipca12mAnnual
                    )
                )
            }
            nextScenarioId = (loadedPinned.maxOfOrNull { it.id } ?: 0L) + 1L

            _uiState.update { current ->
                val baseStart = if (saved.startYear != null && saved.startMonth != null) {
                    YearMonthValue(saved.startYear, saved.startMonth.coerceIn(1, 12))
                } else {
                    current.startDate
                }
                val initialStatus = if (saved.cachedBcbRates != null) {
                    BcbRatesStatus.Ready(saved.cachedBcbRates)
                } else {
                    BcbRatesStatus.Loading
                }
                val withSaved = current.copy(
                    themeMode = saved.themeMode,
                    pinnedScenarios = loadedPinned,
                    bcbRatesStatus = initialStatus,
                    investmentType = saved.investmentType,
                    cdiMultiplierText = saved.cdiMultiplierText,
                    ipcaRealSpreadText = saved.ipcaRealSpreadText,
                    custodyFeeText = saved.custodyFeeText,
                    startDate = baseStart
                )
                if (saved.initialCapitalText != null &&
                    saved.monthlyContributionText != null &&
                    saved.annualRateText != null &&
                    saved.monthsText != null
                ) {
                    val m = saved.monthsText.toIntOrNull()?.coerceIn(1, 600) ?: 24
                    val restored = withSaved.copy(
                        initialCapitalText = saved.initialCapitalText,
                        monthlyContributionText = saved.monthlyContributionText,
                        annualRateText = saved.annualRateText,
                        monthsText = saved.monthsText,
                        endDate = baseStart.plusMonths(m),
                        selectedPresetId = null
                    )
                    recalculate(restored, persist = false)
                } else {
                    recalculate(withSaved, persist = false)
                }
            }

            if (autoFetchBcbOnInit) {
                refreshBcbRates()
            }
        }
    }

    fun refreshBcbRates() {
        val currentCached = _uiState.value.activeBcbRates
        _uiState.update { it.copy(bcbRatesStatus = BcbRatesStatus.Loading) }
        viewModelScope.launch {
            when (val outcome = bcbRatesSyncUseCase.syncLatestRates(currentCached)) {
                is BcbSyncOutcome.Success -> {
                    _uiState.update { state ->
                        val updated = state.copy(bcbRatesStatus = BcbRatesStatus.Ready(outcome.snapshot))
                        recalculate(updated, persist = false)
                    }
                }
                is BcbSyncOutcome.Failure -> {
                    _uiState.update { state ->
                        val errorStatus = BcbRatesStatus.Error(
                            message = outcome.message,
                            cachedSnapshot = outcome.cachedSnapshot
                        )
                        recalculate(state.copy(bcbRatesStatus = errorStatus), persist = false)
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setInfoDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showInfoDialog = visible) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { storage.saveThemeMode(mode) }
    }

    fun selectInvestmentType(type: InvestmentType) {
        _uiState.update { state ->
            recalculate(state.copy(investmentType = type, selectedPresetId = null))
        }
    }

    fun onCdiMultiplierChanged(value: String) {
        _uiState.update { state ->
            recalculate(state.copy(cdiMultiplierText = value, selectedPresetId = null))
        }
    }

    fun onIpcaSpreadChanged(value: String) {
        _uiState.update { state ->
            recalculate(state.copy(ipcaRealSpreadText = value, selectedPresetId = null))
        }
    }

    fun onCustodyFeeChanged(value: String) {
        _uiState.update { state ->
            recalculate(state.copy(custodyFeeText = value, selectedPresetId = null))
        }
    }

    fun selectPeriodInputMode(mode: PeriodInputMode) {
        _uiState.update { it.copy(periodInputMode = mode, dateRangeError = null) }
    }

    fun onStartDateChanged(newStart: YearMonthValue) {
        _uiState.update { state ->
            val sync = SimulationFormValidator.syncStartDate(
                newStart = newStart,
                currentEnd = state.endDate,
                currentMonthsText = state.monthsText,
                fallbackMonths = state.result.input.months,
                isCalendarRangeMode = state.periodInputMode == PeriodInputMode.CALENDAR_RANGE
            )
            recalculate(
                state.copy(
                    startDate = sync.startDate,
                    endDate = sync.endDate,
                    monthsText = sync.monthsText,
                    dateRangeError = sync.dateRangeError,
                    selectedPresetId = null
                )
            )
        }
    }

    fun onEndDateChanged(newEnd: YearMonthValue) {
        _uiState.update { state ->
            val sync = SimulationFormValidator.syncEndDate(
                startDate = state.startDate,
                newEnd = newEnd,
                currentMonthsText = state.monthsText
            )
            recalculate(
                state.copy(
                    endDate = sync.endDate,
                    monthsText = sync.monthsText,
                    dateRangeError = sync.dateRangeError,
                    selectedPresetId = null
                )
            )
        }
    }

    fun onInitialCapitalChanged(value: String) {
        _uiState.update { state ->
            recalculate(state.copy(initialCapitalText = value, selectedPresetId = null))
        }
    }

    fun onMonthlyContributionChanged(value: String) {
        _uiState.update { state ->
            recalculate(state.copy(monthlyContributionText = value, selectedPresetId = null))
        }
    }

    fun applyGoalTarget(targetAmount: Double) {
        val state = _uiState.value
        val capital = BrazilianFormatters.parseDecimalInput(state.initialCapitalText)
            ?: state.result.input.initialCapital
        val required = CompoundInterestEngine.calculateRequiredMonthlyContribution(
            targetAmount = targetAmount,
            initialCapital = capital,
            annualRatePercent = state.result.input.annualRatePercent,
            months = state.result.input.months,
            custodyFeeAnnualPercent = state.result.input.custodyFeeAnnualPercent
        )
        onMonthlyContributionChanged(formatNumberForInput(required))
    }

    fun onAnnualRateChanged(value: String) {
        _uiState.update { state ->
            recalculate(
                state.copy(
                    annualRateText = value,
                    investmentType = InvestmentType.PERSONALIZADO,
                    selectedPresetId = null
                )
            )
        }
    }

    fun onMonthsChanged(value: String) {
        _uiState.update { state ->
            val sync = SimulationFormValidator.syncMonthsInput(
                rawValue = value,
                startDate = state.startDate,
                currentEnd = state.endDate
            )
            recalculate(
                state.copy(
                    monthsText = sync.monthsText,
                    endDate = sync.endDate,
                    dateRangeError = sync.dateRangeError,
                    selectedPresetId = null
                )
            )
        }
    }

    fun selectMonthsQuick(months: Int) {
        _uiState.update { state ->
            recalculate(
                state.copy(
                    monthsText = months.toString(),
                    endDate = state.startDate.plusMonths(months),
                    dateRangeError = null,
                    selectedPresetId = null
                )
            )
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
                String.format(Locale.US, "%.2f", next).replace('.', ',')
            }
            recalculate(
                state.copy(
                    annualRateText = formatted,
                    investmentType = InvestmentType.PERSONALIZADO,
                    selectedPresetId = null
                )
            )
        }
    }

    fun applyPreset(preset: SimulationPreset) {
        _uiState.update { state ->
            val input = preset.input
            val start = state.startDate
            val updated = state.copy(
                initialCapitalText = formatNumberForInput(input.initialCapital),
                monthlyContributionText = formatNumberForInput(input.monthlyContribution),
                annualRateText = formatNumberForInput(input.annualRatePercent),
                monthsText = input.months.toString(),
                custodyFeeText = formatNumberForInput(input.custodyFeeAnnualPercent),
                endDate = start.plusMonths(input.months),
                investmentType = input.investmentType,
                cdiMultiplierText = formatNumberForInput(input.cdiMultiplierPercent),
                ipcaRealSpreadText = formatNumberForInput(input.ipcaRealSpreadPercent),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
                custodyFeeError = null,
                dateRangeError = null,
                multiplierError = null,
                selectedPresetId = preset.id,
                inspectedMonthIndex = null
            )
            recalculate(updated)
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
            val durationShort = if (current.input.months >= 12 && current.input.months % 12 == 0) {
                val anos = current.input.months / 12
                "$anos ${if (anos == 1) "ano" else "anos"}"
            } else {
                "${current.input.months}m"
            }
            val label = "${current.input.investmentType.displayName} · ${BrazilianFormatters.percent2(current.input.annualRatePercent)} a.a. · $durationShort"
            val pinned = PinnedScenario(
                id = nextScenarioId++,
                label = label,
                result = current
            )
            added = true
            val list = (state.pinnedScenarios + pinned).takeLast(4)
            persistPinnedAsync(list)
            state.copy(pinnedScenarios = list)
        }
        return added
    }

    fun loadPinnedScenario(scenario: PinnedScenario) {
        val input = scenario.result.input
        _uiState.update { state ->
            val updated = state.copy(
                initialCapitalText = formatNumberForInput(input.initialCapital),
                monthlyContributionText = formatNumberForInput(input.monthlyContribution),
                annualRateText = formatNumberForInput(input.annualRatePercent),
                monthsText = input.months.toString(),
                custodyFeeText = formatNumberForInput(input.custodyFeeAnnualPercent),
                startDate = input.startDate,
                endDate = input.endDate,
                investmentType = input.investmentType,
                cdiMultiplierText = formatNumberForInput(input.cdiMultiplierPercent),
                ipcaRealSpreadText = formatNumberForInput(input.ipcaRealSpreadPercent),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
                custodyFeeError = null,
                dateRangeError = null,
                multiplierError = null,
                selectedPresetId = null,
                inspectedMonthIndex = null,
                result = scenario.result,
                selectedTab = AppTab.SIMULATOR
            )
            persistInputsAsync(updated)
            updated
        }
    }

    fun removePinnedScenario(id: Long) {
        _uiState.update { state ->
            val updated = state.pinnedScenarios.filterNot { it.id == id }
            persistPinnedAsync(updated)
            state.copy(pinnedScenarios = updated)
        }
    }

    fun clearPinnedScenarios() {
        _uiState.update { state ->
            persistPinnedAsync(emptyList())
            state.copy(pinnedScenarios = emptyList())
        }
    }

    private fun recalculate(state: SimulatorUiState, persist: Boolean = true): SimulatorUiState {
        val validation = SimulationFormValidator.validate(
            initialCapitalText = state.initialCapitalText,
            monthlyContributionText = state.monthlyContributionText,
            annualRateText = state.annualRateText,
            monthsText = state.monthsText,
            custodyFeeText = state.custodyFeeText,
            cdiMultiplierText = state.cdiMultiplierText,
            ipcaRealSpreadText = state.ipcaRealSpreadText,
            startDate = state.startDate,
            dateRangeError = state.dateRangeError,
            investmentType = state.investmentType,
            bcbRates = state.activeBcbRates
        )

        val derivedRate = validation.effectiveAnnualRate
        val effectiveRateText = if (derivedRate != null && state.investmentType != InvestmentType.PERSONALIZADO) {
            formatNumberForInput(derivedRate)
        } else {
            state.annualRateText
        }

        val validatedInput = validation.validatedInput
        val newResult = if (validatedInput != null) {
            CompoundInterestEngine.simulate(
                input = validatedInput,
                referenceIpcaAnnual = state.activeBcbRates?.ipca12mAnnual,
                isEstimatedRateFallback = validation.isEstimatedFallback
            )
        } else {
            state.result
        }

        val nextState = state.copy(
            annualRateText = effectiveRateText,
            capitalError = validation.capitalError,
            contributionError = validation.contributionError,
            rateError = validation.rateError,
            monthsError = validation.monthsError,
            custodyFeeError = validation.custodyFeeError,
            multiplierError = validation.multiplierError,
            result = newResult,
            inspectedMonthIndex = state.inspectedMonthIndex?.let { idx ->
                if (idx in newResult.rows.indices) idx else null
            }
        )

        if (validation.validatedInput != null && persist) {
            persistInputsAsync(nextState)
        }

        return nextState
    }

    private fun persistInputsAsync(state: SimulatorUiState) {
        viewModelScope.launch {
            storage.saveLastInputs(
                initialCapitalText = state.initialCapitalText,
                monthlyContributionText = state.monthlyContributionText,
                annualRateText = state.annualRateText,
                monthsText = state.monthsText,
                custodyFeeText = state.custodyFeeText,
                startDate = state.startDate,
                investmentType = state.investmentType,
                cdiMultiplierText = state.cdiMultiplierText,
                ipcaRealSpreadText = state.ipcaRealSpreadText
            )
        }
    }

    private fun persistPinnedAsync(scenarios: List<PinnedScenario>) {
        viewModelScope.launch {
            storage.savePinnedScenarios(
                scenarios.map {
                    StoredScenario(
                        id = it.id,
                        label = it.label,
                        input = it.result.input
                    )
                }
            )
        }
    }

    private fun formatNumberForInput(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).replace('.', ',')
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SimulatorViewModel(
                        storage = DataStoreSimulatorStorage(context.applicationContext),
                        bcbRepository = NetworkBcbRatesRepository(),
                        autoFetchBcbOnInit = true
                    ) as T
                }
            }
    }
}
