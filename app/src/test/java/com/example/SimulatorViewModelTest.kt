package com.example

import com.example.data.InMemorySimulatorStorage
import com.example.data.ThemeMode
import com.example.domain.CompoundInterestEngine
import com.example.ui.AppTab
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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
    fun `changing inputs recalculates simulation and validates errors`() {
        val vm = SimulatorViewModel(InMemorySimulatorStorage())
        vm.onInitialCapitalChanged("10000")
        vm.onMonthlyContributionChanged("1000")
        vm.onAnnualRateChanged("10")
        vm.onMonthsChanged("12")

        val state = vm.uiState.value
        assertNull(state.capitalError)
        assertNull(state.contributionError)
        assertNull(state.rateError)
        assertNull(state.monthsError)
        assertEquals(22000.0, state.result.totalInvested, 1e-6)
        assertTrue(state.result.finalAmount > 22000.0)

        vm.onMonthsChanged("0")
        assertNotNull(vm.uiState.value.monthsError)
    }

    @Test
    fun `pinning scenarios persists to storage with descriptive labels`() = runTest {
        val storage = InMemorySimulatorStorage()
        val vm = SimulatorViewModel(storage)

        assertTrue(vm.pinCurrentScenario())
        assertEquals(1, vm.uiState.value.pinnedScenarios.size)
        assertTrue(vm.uiState.value.pinnedScenarios.first().label.contains("a.a."))

        vm.applyPreset(CompoundInterestEngine.presets[2])
        assertEquals(240, vm.uiState.value.result.input.months)
        assertTrue(vm.pinCurrentScenario())
        assertEquals(2, vm.uiState.value.pinnedScenarios.size)
        assertEquals(2, storage.data.first().pinnedScenarios.size)

        vm.selectTab(AppTab.COMPARE)
        assertEquals(AppTab.COMPARE, vm.uiState.value.selectedTab)
    }

    @Test
    fun `theme mode and inputs persist across viewmodel recreation`() = runTest {
        val storage = InMemorySimulatorStorage()
        val vm1 = SimulatorViewModel(storage)
        vm1.setThemeMode(ThemeMode.DARK)
        vm1.onInitialCapitalChanged("25000")
        vm1.onAnnualRateChanged("14")

        val vm2 = SimulatorViewModel(storage)
        assertEquals(ThemeMode.DARK, vm2.uiState.value.themeMode)
        assertEquals("25000", vm2.uiState.value.initialCapitalText)
        assertEquals("14", vm2.uiState.value.annualRateText)
    }
}
