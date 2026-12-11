package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.BcbRatesRepository
import com.example.data.InMemorySimulatorStorage
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.BrazilianFormatters
import com.example.ui.SimulatorViewModel
import com.example.ui.components.GoalSolverDialogContent
import com.example.ui.theme.SimulaJurosTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class SimulatorScreenComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    private val fakeRepo = object : BcbRatesRepository {
        override suspend fun fetchLatestRates(): Result<BcbRatesSnapshot> = Result.success(
            BcbRatesSnapshot(
                selicAnnual = 14.25,
                cdiAnnual = 14.15,
                poupancaMonthly = 0.65,
                ipca12mAnnual = 4.6,
                selicDate = "10/12/2026",
                cdiDate = "11/12/2026",
                poupancaDate = "01/12/2026",
                ipcaDate = "01/12/2026",
                referenceDate = "11/12/2026",
                fetchedAtMillis = 100L
            )
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `simulator renders BCB rates, updates calculations, and navigates tabs`() {
        val viewModel = SimulatorViewModel(
            storage = InMemorySimulatorStorage(),
            bcbRepository = fakeRepo,
            autoFetchBcbOnInit = true
        )

        composeTestRule.setContent {
            SimulaJurosTheme {
                SimulaJurosApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bcb_rates_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("14,25% a.a.").assertIsDisplayed()
        composeTestRule.onNodeWithText("14,15% a.a.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_summary_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_passive_income_text").performScrollTo().assertIsDisplayed()

        // Switch to LCI / LCA and update initial capital
        composeTestRule.onNodeWithTag("investment_type_lci_lca").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("input_initial_capital")
            .performScrollTo()
            .performTextReplacement("10000")
        composeTestRule.waitForIdle()

        // Formatted currency preview appears on capital field
        composeTestRule.onNodeWithText(
            "= ${BrazilianFormatters.currency(10_000.0)}",
            substring = true
        ).assertIsDisplayed()

        // Pin LCI scenario via Simulator action button
        composeTestRule.onNodeWithTag("pin_scenario_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Switch to Compare tab, then back to Simulator (resets scroll to top) to pick CDB
        composeTestRule.onNodeWithTag("nav_tab_compare").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_simulator").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("investment_type_cdb_cdi").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Return to Compare tab to pin second scenario and verify overlay chart + net mode
        composeTestRule.onNodeWithTag("nav_tab_compare").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("compare_pin_current_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("compare_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("comparison_overlay_chart").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("compare_chart_mode_net").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Navigate to Schedule tab and verify CSV export action
        composeTestRule.onNodeWithTag("nav_tab_schedule").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_csv_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_table_list").assertIsDisplayed()
    }

    @Test
    fun `goal solver calculates and applies real passive income target`() {
        var appliedTarget: Double? = null
        var dismissed = false

        composeTestRule.setContent {
            SimulaJurosTheme {
                GoalSolverDialogContent(
                    initialCapital = 10_000.0,
                    annualRatePercent = 14.15,
                    months = 180,
                    custodyFeeAnnualPercent = 0.0,
                    referenceIpcaAnnual = 4.6,
                    onDismiss = { dismissed = true },
                    onApplyContribution = { target -> appliedTarget = target }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("goal_mode_passive_income").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("goal_required_monthly_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("goal_apply_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(appliedTarget)
        assertTrue(appliedTarget!! > 500_000.0)
        assertTrue(dismissed)
    }
}
