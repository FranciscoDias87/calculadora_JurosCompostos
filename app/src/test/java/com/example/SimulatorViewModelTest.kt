package com.example

import com.example.domain.CompoundInterestEngine
import com.example.ui.AppTab
import com.example.ui.SimulatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulatorViewModelTest {

    @Test
    fun `changing inputs recalculates simulation and validates errors`() {
        val vm = SimulatorViewModel()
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
    fun `pinning scenarios and applying presets updates state`() {
        val vm = SimulatorViewModel()
        assertTrue(vm.pinCurrentScenario())
        assertEquals(1, vm.uiState.value.pinnedScenarios.size)

        vm.applyPreset(CompoundInterestEngine.presets[2])
        assertEquals(240, vm.uiState.value.result.input.months)
        assertTrue(vm.pinCurrentScenario())
        assertEquals(2, vm.uiState.value.pinnedScenarios.size)

        vm.selectTab(AppTab.COMPARE)
        assertEquals(AppTab.COMPARE, vm.uiState.value.selectedTab)
    }
}
