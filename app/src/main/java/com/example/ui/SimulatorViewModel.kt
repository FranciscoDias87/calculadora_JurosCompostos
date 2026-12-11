package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BcbRatesRepository
import com.example.data.BcbRatesSnapshot
import com.example.data.DataStoreSimulatorStorage
import com.example.data.InMemorySimulatorStorage
import com.example.data.NetworkBcbRatesRepository
import com.example.data.SimulatorStorage
import com.example.data.StoredScenario
import com.example.data.ThemeMode
import com.example.domain.BrazilianFormatters
import com.example.domain.CompoundInterestEngine
import com.example.domain.InvestmentType
import com.example.domain.SimulationInput
import com.example.domain.SimulationPreset
import com.example.domain.SimulationResult
import com.example.domain.YearMonthValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppTab {
    SIMULATOR,
    SCHEDULE,
    COMPARE
}

enum class PeriodInputMode {
    CALENDAR_RANGE,
    MONTH_COUNT
}

sealed interface BcbRatesStatus {
    data object Loading : BcbRatesStatus
    data class Ready(val snapshot: BcbRatesSnapshot) : BcbRatesStatus
    data class Error(
        val message: String,
        val cachedSnapshot: BcbRatesSnapshot? = null
    ) : BcbRatesStatus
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
    val startDate: YearMonthValue = YearMonthValue.current(),
    val endDate: YearMonthValue = YearMonthValue.current().plusMonths(24),
    val periodInputMode: PeriodInputMode = PeriodInputMode.CALENDAR_RANGE,
    val investmentType: InvestmentType = InvestmentType.CDB_CDI,
    val cdiMultiplierText: String = "100",
    val ipcaRealSpreadText: String = "6",
    val bcbRatesStatus: BcbRatesStatus = BcbRatesStatus.Loading,
    val capitalError: String? = null,
    val contributionError: String? = null,
    val rateError: String? = null,
    val monthsError: String? = null,
    val dateRangeError: String? = null,
    val multiplierError: String? = null,
    val selectedPresetId: String? = "reserva_cdb",
    val result: SimulationResult = CompoundInterestEngine.simulate(
        CompoundInterestEngine.presets.first().input
    ),
    val inspectedMonthIndex: Int? = null,
    val showAnnualMilestonesOnly: Boolean = false,
    val pinnedScenarios: List<PinnedScenario> = emptyList(),
    val selectedTab: AppTab = AppTab.SIMULATOR,
    val showInfoDialog: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val activeBcbRates: BcbRatesSnapshot?
        get() = when (bcbRatesStatus) {
            is BcbRatesStatus.Ready -> bcbRatesStatus.snapshot
            is BcbRatesStatus.Error -> bcbRatesStatus.cachedSnapshot
            BcbRatesStatus.Loading -> null
        }
}

class SimulatorViewModel(
    private val storage: SimulatorStorage = InMemorySimulatorStorage(),
    private val bcbRepository: BcbRatesRepository = NetworkBcbRatesRepository(),
    private val autoFetchBcbOnInit: Boolean = true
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
            val result = bcbRepository.fetchLatestRates()
            result.onSuccess { snapshot ->
                storage.saveBcbRatesCache(snapshot)
                _uiState.update { state ->
                    val updated = state.copy(bcbRatesStatus = BcbRatesStatus.Ready(snapshot))
                    recalculate(updated, persist = false)
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val errorStatus = BcbRatesStatus.Error(
                        message = err.localizedMessage ?: "Falha ao consultar Banco Central",
                        cachedSnapshot = currentCached
                    )
                    recalculate(state.copy(bcbRatesStatus = errorStatus), persist = false)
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

    fun selectPeriodInputMode(mode: PeriodInputMode) {
        _uiState.update { it.copy(periodInputMode = mode, dateRangeError = null) }
    }

    fun onStartDateChanged(newStart: YearMonthValue) {
        _uiState.update { state ->
            val currentMonths = state.monthsText.toIntOrNull()?.coerceIn(1, 600)
                ?: state.result.input.months
            val updated = if (state.periodInputMode == PeriodInputMode.CALENDAR_RANGE) {
                val diff = newStart.monthsUntil(state.endDate)
                if (diff in 1..600) {
                    state.copy(
                        startDate = newStart,
                        monthsText = diff.toString(),
                        dateRangeError = null,
                        selectedPresetId = null
                    )
                } else {
                    val autoEnd = newStart.plusMonths(currentMonths)
                    state.copy(
                        startDate = newStart,
                        endDate = autoEnd,
                        monthsText = currentMonths.toString(),
                        dateRangeError = null,
                        selectedPresetId = null
                    )
                }
            } else {
                state.copy(
                    startDate = newStart,
                    endDate = newStart.plusMonths(currentMonths),
                    dateRangeError = null,
                    selectedPresetId = null
                )
            }
            recalculate(updated)
        }
    }

    fun onEndDateChanged(newEnd: YearMonthValue) {
        _uiState.update { state ->
            val diff = state.startDate.monthsUntil(newEnd)
            val dateError = when {
                diff < 1 -> "O mês final deve ser posterior ao inicial"
                diff > 600 -> "Prazo máximo de 600 meses (50 anos)"
                else -> null
            }
            val updated = state.copy(
                endDate = newEnd,
                monthsText = if (dateError == null) diff.toString() else state.monthsText,
                dateRangeError = dateError,
                selectedPresetId = null
            )
            recalculate(updated)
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
        val digitsOnly = value.filter { it.isDigit() }
        _uiState.update { state ->
            val parsed = digitsOnly.toIntOrNull()
            val updatedEnd = if (parsed != null && parsed in 1..600) {
                state.startDate.plusMonths(parsed)
            } else {
                state.endDate
            }
            recalculate(
                state.copy(
                    monthsText = digitsOnly,
                    endDate = updatedEnd,
                    dateRangeError = null,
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
                endDate = start.plusMonths(input.months),
                investmentType = input.investmentType,
                cdiMultiplierText = formatNumberForInput(input.cdiMultiplierPercent),
                ipcaRealSpreadText = formatNumberForInput(input.ipcaRealSpreadPercent),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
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
                startDate = input.startDate,
                endDate = input.endDate,
                investmentType = input.investmentType,
                cdiMultiplierText = formatNumberForInput(input.cdiMultiplierPercent),
                ipcaRealSpreadText = formatNumberForInput(input.ipcaRealSpreadPercent),
                capitalError = null,
                contributionError = null,
                rateError = null,
                monthsError = null,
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
        val capital = BrazilianFormatters.parseDecimalInput(state.initialCapitalText)
        val contribution = BrazilianFormatters.parseDecimalInput(state.monthlyContributionText)
        val manualRate = BrazilianFormatters.parseDecimalInput(state.annualRateText)
        val months = state.monthsText.toIntOrNull()
        val cdiMult = BrazilianFormatters.parseDecimalInput(state.cdiMultiplierText)
        val ipcaSpread = BrazilianFormatters.parseDecimalInput(state.ipcaRealSpreadText)

        val capitalError = if (capital == null || capital < 0.0) "Valor inválido" else null
        val contributionError = if (contribution == null || contribution < 0.0) "Valor inválido" else null
        val monthsError = if (months == null || months !in 1..600) "Entre 1 e 600 meses" else null

        val multiplierError = when (state.investmentType) {
            InvestmentType.CDB_CDI, InvestmentType.LCI_LCA -> {
                if (cdiMult == null || cdiMult <= 0.0 || cdiMult > 500.0) "Entre 1% e 500% do CDI" else null
            }
            InvestmentType.TESOURO_IPCA -> {
                if (ipcaSpread == null || ipcaSpread < 0.0 || ipcaSpread > 50.0) "Entre 0% e 50% a.a." else null
            }
            else -> null
        }

        val bcbDerivedRate = CompoundInterestEngine.computeAnnualRateForProduct(
            type = state.investmentType,
            manualAnnualRate = manualRate ?: 0.0,
            cdiMultiplierPercent = cdiMult ?: 100.0,
            ipcaRealSpreadPercent = ipcaSpread ?: 6.0,
            bcbRates = state.activeBcbRates
        )

        val effectiveAnnualRate = bcbDerivedRate ?: manualRate
        val effectiveRateText = if (bcbDerivedRate != null && state.investmentType != InvestmentType.PERSONALIZADO) {
            formatNumberForInput(bcbDerivedRate)
        } else {
            state.annualRateText
        }

        val rateError = if (effectiveAnnualRate == null || effectiveAnnualRate < 0.0 || effectiveAnnualRate > 500.0) {
            "Entre 0% e 500%"
        } else null

        val allValid = capitalError == null &&
            contributionError == null &&
            rateError == null &&
            monthsError == null &&
            state.dateRangeError == null &&
            multiplierError == null

        val newResult = if (allValid) {
            CompoundInterestEngine.simulate(
                input = SimulationInput(
                    initialCapital = capital!!,
                    monthlyContribution = contribution!!,
                    annualRatePercent = effectiveAnnualRate!!,
                    months = months!!,
                    startDate = state.startDate,
                    investmentType = state.investmentType,
                    cdiMultiplierPercent = cdiMult ?: 100.0,
                    ipcaRealSpreadPercent = ipcaSpread ?: 6.0
                ),
                referenceIpcaAnnual = state.activeBcbRates?.ipca12mAnnual
            )
        } else {
            state.result
        }

        val nextState = state.copy(
            annualRateText = effectiveRateText,
            capitalError = capitalError,
            contributionError = contributionError,
            rateError = rateError,
            monthsError = monthsError,
            multiplierError = multiplierError,
            result = newResult,
            inspectedMonthIndex = state.inspectedMonthIndex?.let { idx ->
                if (idx in newResult.rows.indices) idx else null
            }
        )

        if (allValid && persist) {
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
