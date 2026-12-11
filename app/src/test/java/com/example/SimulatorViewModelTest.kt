package com.example

import com.example.data.BcbRatesRepository
import com.example.data.InMemorySimulatorStorage
import com.example.data.ThemeMode
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationFormValidator
import com.simulajuros.shared.YearMonthValue
import com.example.ui.AppTab
import com.example.ui.BcbRatesStatus
import com.example.ui.SimulatorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeBcbRepository(
    private val result: Result<BcbRatesSnapshot> = Result.success(
        BcbRatesSnapshot(
            selicAnnual = 14.25,
            cdiAnnual = 14.15,
            poupancaMonthly = 0.65,
            ipca12mAnnual = 4.6,
            referenceDate = "11/12/2026",
            fetchedAtMillis = 100L
        )
    )
) : BcbRatesRepository {
    override suspend fun fetchLatestRates(): Result<BcbRatesSnapshot> = result
}

@OptIn(ExperimentalCoroutinesApi::class)
class SimulatorViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `fetches BCB rates and updates selected investment product rate`() {
        val vm = SimulatorViewModel(
            storage = InMemorySimulatorStorage(),
            bcbRepository = FakeBcbRepository(),
            autoFetchBcbOnInit = true
        )

        assertTrue(vm.uiState.value.bcbRatesStatus is BcbRatesStatus.Ready)
        assertFalse(vm.uiState.value.result.isEstimatedRateFallback)
        assertEquals(14.15, vm.uiState.value.result.input.annualRatePercent, 1e-6)

        vm.selectInvestmentType(InvestmentType.TESOURO_SELIC)
        assertEquals(14.25, vm.uiState.value.result.input.annualRatePercent, 1e-6)

        vm.selectInvestmentType(InvestmentType.LCI_LCA)
        vm.onCdiMultiplierChanged("90")
        assertEquals(14.15 * 0.90, vm.uiState.value.result.input.annualRatePercent, 1e-6)
        assertEquals(0.0, vm.uiState.value.result.incomeTaxRatePercent, 1e-6)
    }

    @Test
    fun `marks result as fallback when BCB fails without cache`() {
        val vm = SimulatorViewModel(
            storage = InMemorySimulatorStorage(),
            bcbRepository = FakeBcbRepository(Result.failure(RuntimeException("Offline"))),
            autoFetchBcbOnInit = true
        )

        assertTrue(vm.uiState.value.bcbRatesStatus is BcbRatesStatus.Error)
        assertTrue(vm.uiState.value.result.isEstimatedRateFallback)

        vm.selectInvestmentType(InvestmentType.PERSONALIZADO)
        assertFalse(vm.uiState.value.result.isEstimatedRateFallback)
    }

    @Test
    fun `goal solver updates monthly contribution to reach target`() {
        val vm = SimulatorViewModel(
            storage = InMemorySimulatorStorage(),
            bcbRepository = FakeBcbRepository(),
            autoFetchBcbOnInit = true
        )
        vm.applyGoalTarget(100_000.0)
        assertEquals(100_000.0, vm.uiState.value.result.finalAmount, 50.0)
    }

    @Test
    fun `start and end YearMonth updates months count and validates ordering`() {
        val vm = SimulatorViewModel(
            storage = InMemorySimulatorStorage(),
            bcbRepository = FakeBcbRepository(),
            autoFetchBcbOnInit = false
        )

        vm.onStartDateChanged(YearMonthValue(2027, 1))
        vm.onEndDateChanged(YearMonthValue(2029, 7))

        assertNull(vm.uiState.value.dateRangeError)
        assertEquals(30, vm.uiState.value.result.input.months)
        assertEquals("30", vm.uiState.value.monthsText)

        vm.onEndDateChanged(YearMonthValue(2026, 6))
        assertNotNull(vm.uiState.value.dateRangeError)
        assertTrue(vm.uiState.value.hasAnyValidationError)
    }

    @Test
    fun `pinning scenarios and theme persist across viewmodel recreation`() = runTest {
        val storage = InMemorySimulatorStorage()
        val repo = FakeBcbRepository()
        val vm1 = SimulatorViewModel(storage, repo, autoFetchBcbOnInit = true)

        vm1.setThemeMode(ThemeMode.DARK)
        vm1.onInitialCapitalChanged("25000")
        assertTrue(vm1.pinCurrentScenario())

        val vm2 = SimulatorViewModel(storage, repo, autoFetchBcbOnInit = false)
        assertEquals(ThemeMode.DARK, vm2.uiState.value.themeMode)
        assertEquals("25000", vm2.uiState.value.initialCapitalText)
        assertEquals(1, storage.data.first().pinnedScenarios.size)

        vm2.onCustodyFeeChanged("0,20")
        val vm3 = SimulatorViewModel(storage, repo, autoFetchBcbOnInit = false)
        assertEquals("0,20", vm3.uiState.value.custodyFeeText)
        assertEquals(0.20, vm3.uiState.value.result.input.custodyFeeAnnualPercent, 1e-6)

        vm3.applyPreset(CompoundInterestEngine.presets[2])
        vm3.selectTab(AppTab.COMPARE)
        assertEquals(AppTab.COMPARE, vm3.uiState.value.selectedTab)
    }

    @Test
    fun `form validator flags invalid capital, custody fee, and cdi multiplier bounds`() {
        val invalidResult = SimulationFormValidator.validate(
            initialCapitalText = "-100",
            monthlyContributionText = "500",
            annualRateText = "12",
            monthsText = "24",
            custodyFeeText = "25",
            cdiMultiplierText = "0",
            ipcaRealSpreadText = "6",
            startDate = YearMonthValue(2026, 12),
            dateRangeError = null,
            investmentType = InvestmentType.CDB_CDI,
            bcbRates = BcbRatesSnapshot(
                selicAnnual = 14.25,
                cdiAnnual = 14.15,
                poupancaMonthly = 0.65,
                ipca12mAnnual = 4.6,
                referenceDate = "11/12/2026",
                fetchedAtMillis = 100L
            )
        )

        assertNotNull(invalidResult.capitalError)
        assertNotNull(invalidResult.custodyFeeError)
        assertNotNull(invalidResult.multiplierError)
        assertNull(invalidResult.validatedInput)
    }
}
