package com.simulajuros.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompoundInterestEngineSharedTest {

    @Test
    fun `simulates exact compound formula across platforms`() {
        val result = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 10_000.0,
                monthlyContribution = 1_000.0,
                annualRatePercent = 12.0,
                months = 12,
                startDate = YearMonthValue(2026, 1),
                investmentType = InvestmentType.PERSONALIZADO
            )
        )
        assertEquals(22_000.0, result.totalInvested, 0.01)
        assertTrue(result.finalAmount > 23_800.0 && result.finalAmount < 24_000.0)
        assertEquals("Fev/2026", result.rows.first().calendarLabel)
        assertEquals("Jan/2027", result.rows.last().calendarLabel)
    }

    @Test
    fun `formats pt-BR currency and compact values deterministically in commonMain`() {
        assertEquals("R$\u00A010.000,00", BrazilianFormatters.currency(10_000.0))
        assertEquals("R$\u00A00,00", BrazilianFormatters.currency(0.0))
        assertEquals("R$ 10,0 mil", BrazilianFormatters.compactCurrency(10_000.0))
        assertEquals("R$ 1,50 M", BrazilianFormatters.compactCurrency(1_500_000.0))
        assertEquals("12,00%", BrazilianFormatters.percent2(12.0))
        assertEquals("0,9489%", BrazilianFormatters.percent4(0.948879))
    }

    @Test
    fun `calculates sustainable real monthly income and target capital`() {
        val targetCapital = CompoundInterestEngine.calculateTargetCapitalForRealIncome(
            desiredMonthlyRealIncome = 5_000.0,
            annualRatePercent = 14.15,
            custodyFeeAnnualPercent = 0.0,
            ipcaAnnualPercent = 4.5
        )
        assertNotNull(targetCapital)
        val sustainable = CompoundInterestEngine.calculateSustainableRealMonthlyIncome(
            capital = targetCapital,
            annualRatePercent = 14.15,
            custodyFeeAnnualPercent = 0.0,
            ipcaAnnualPercent = 4.5
        )
        assertEquals(5_000.0, sustainable, 0.01)
    }

    @Test
    fun `parses BCB SGS json array and compounds 12m IPCA`() {
        val raw = """
            [
              {"data": "01/01/2026", "valor": "0.50"},
              {"data": "01/02/2026", "valor": "0,40"}
            ]
        """.trimIndent()
        val parsed = BcbRatesParser.parseSeriesJson(raw)
        assertEquals(2, parsed.size)
        assertEquals("01/01/2026", parsed[0].data)
        assertEquals("0.50", parsed[0].valor)

        val ipca = BcbRatesParser.parseIpca12m(parsed)
        assertNotNull(ipca)
        assertEquals(((1.005 * 1.004) - 1.0) * 100.0, ipca, 1e-6)
        assertTrue(BcbRatesParser.parseSeriesJson("[]").isEmpty())
    }

    @Test
    fun `validates dates across year boundaries with pure integer math`() {
        val ym = YearMonthValue(2025, 11).plusMonths(4)
        assertEquals(YearMonthValue(2026, 3), ym)
        assertEquals(4, YearMonthValue(2025, 11).monthsUntil(ym))
        assertNull(
            SimulationFormValidator.syncEndDate(
                startDate = YearMonthValue(2026, 5),
                newEnd = YearMonthValue(2026, 4),
                currentMonthsText = "12"
            ).validatedNullCheckHelper()
        )
    }

    private fun SimulationFormValidator.DateRangeSyncResult.validatedNullCheckHelper(): String? =
        if (dateRangeError != null) null else monthsText
}
