package com.example.ui

import com.example.data.ThemeMode
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationResult
import com.simulajuros.shared.YearMonthValue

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
    val custodyFeeText: String = "0",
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
    val custodyFeeError: String? = null,
    val dateRangeError: String? = null,
    val multiplierError: String? = null,
    val selectedPresetId: String? = "reserva_cdb",
    val result: SimulationResult = CompoundInterestEngine.simulate(
        CompoundInterestEngine.presets.first().input,
        isEstimatedRateFallback = true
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

    val hasAnyValidationError: Boolean
        get() = capitalError != null ||
            contributionError != null ||
            rateError != null ||
            monthsError != null ||
            custodyFeeError != null ||
            dateRangeError != null ||
            multiplierError != null
}
