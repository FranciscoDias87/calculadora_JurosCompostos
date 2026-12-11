package com.example

import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationInput
import com.simulajuros.shared.YearMonthValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class CompoundInterestEngineTest {

    @Test
    fun `simulate matches python compound interest formula exactly`() {
        val input = SimulationInput(
            initialCapital = 1000.0,
            monthlyContribution = 200.0,
            annualRatePercent = 12.0,
            months = 12,
            startDate = YearMonthValue(2026, 12),
            investmentType = InvestmentType.PERSONALIZADO
        )

        val result = CompoundInterestEngine.simulate(input)
        val expectedMonthlyRate = 1.12.pow(1.0 / 12.0) - 1.0

        assertEquals(expectedMonthlyRate, result.equivalentMonthlyRate, 1e-12)
        assertEquals(12, result.rows.size)
        assertEquals(3400.0, result.totalInvested, 1e-6)
        assertEquals("Jan/2027", result.rows.first().calendarLabel)
        assertEquals("Dez/2027", result.rows.last().calendarLabel)

        var saldo = 1000.0
        var investido = 1000.0
        for (mes in 1..12) {
            val jurosMes = saldo * expectedMonthlyRate
            saldo += jurosMes + 200.0
            investido += 200.0
            val row = result.rows[mes - 1]
            assertEquals(mes, row.month)
            assertEquals(investido, row.totalInvested, 1e-6)
            assertEquals(jurosMes, row.monthlyInterest, 1e-6)
            assertEquals(saldo, row.totalBalance, 1e-6)
        }

        assertEquals(saldo, result.finalAmount, 1e-6)
        assertEquals(saldo - 3400.0, result.totalInterest, 1e-6)
    }

    @Test
    fun `computeAnnualRateForProduct calculates cdb lci poupanca and ipca from BCB snapshot`() {
        val bcb = BcbRatesSnapshot(
            selicAnnual = 14.25,
            cdiAnnual = 14.15,
            poupancaMonthly = 0.65,
            ipca12mAnnual = 4.5,
            referenceDate = "10/12/2026",
            fetchedAtMillis = 1L
        )

        val selicRate = CompoundInterestEngine.computeAnnualRateForProduct(
            InvestmentType.TESOURO_SELIC, 0.0, 100.0, 6.0, bcb
        )!!
        assertEquals(14.25, selicRate, 1e-6)

        val cdb110 = CompoundInterestEngine.computeAnnualRateForProduct(
            InvestmentType.CDB_CDI, 0.0, 110.0, 6.0, bcb
        )!!
        assertEquals(14.15 * 1.10, cdb110, 1e-6)

        val poupancaAnnual = CompoundInterestEngine.computeAnnualRateForProduct(
            InvestmentType.POUPANCA, 0.0, 100.0, 6.0, bcb
        )!!
        assertEquals((1.0065.pow(12.0) - 1.0) * 100.0, poupancaAnnual, 1e-6)

        val ipcaPlus6 = CompoundInterestEngine.computeAnnualRateForProduct(
            InvestmentType.TESOURO_IPCA, 0.0, 100.0, 6.0, bcb
        )!!
        assertEquals(((1.045 * 1.06) - 1.0) * 100.0, ipcaPlus6, 1e-6)
    }

    @Test
    fun `per tranche income tax taxes recent contributions higher than initial capital`() {
        val resultSingleCapital = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 10_000.0,
                monthlyContribution = 0.0,
                annualRatePercent = 12.0,
                months = 36,
                investmentType = InvestmentType.CDB_CDI
            )
        )
        // > 24 months single deposit -> 15% exact tax on interest
        assertEquals(15.0, resultSingleCapital.incomeTaxRatePercent, 1e-4)

        val resultWithContribs = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 1_000.0,
                monthlyContribution = 1_000.0,
                annualRatePercent = 12.0,
                months = 36,
                investmentType = InvestmentType.CDB_CDI
            )
        )
        // Recent contributions are in 17.5%, 20%, 22.5% brackets, so average IR > 15%
        assertTrue(resultWithContribs.incomeTaxRatePercent > 15.0)
        assertTrue(resultWithContribs.incomeTaxRatePercent < 22.5)
    }

    @Test
    fun `goal solver calculates exact monthly contribution to hit target`() {
        val target = 100_000.0
        val required = CompoundInterestEngine.calculateRequiredMonthlyContribution(
            targetAmount = target,
            initialCapital = 10_000.0,
            annualRatePercent = 12.0,
            months = 36
        )
        val verification = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 10_000.0,
                monthlyContribution = required,
                annualRatePercent = 12.0,
                months = 36,
                investmentType = InvestmentType.PERSONALIZADO
            )
        )
        assertEquals(target, verification.finalAmount, 1e-4)
    }

    @Test
    fun `year month calculations and brazilian parsing work correctly`() {
        val start = YearMonthValue(2026, 3)
        val end = YearMonthValue(2028, 9)
        assertEquals(30, start.monthsUntil(end))
        assertEquals(end, start.plusMonths(30))

        assertEquals(1250.50, BrazilianFormatters.parseDecimalInput("1.250,50")!!, 1e-6)
        assertEquals(12.5, BrazilianFormatters.parseDecimalInput("12,5")!!, 1e-6)
        assertEquals(12.5, BrazilianFormatters.parseDecimalInput("12.5")!!, 1e-6)
        assertEquals(5000.0, BrazilianFormatters.parseDecimalInput("R$ 5000")!!, 1e-6)
    }

    @Test
    fun `real passive income target capital and csv export work accurately`() {
        val desiredMonthlyIncome = 5_000.0
        val targetCapital = CompoundInterestEngine.calculateTargetCapitalForRealIncome(
            desiredMonthlyRealIncome = desiredMonthlyIncome,
            annualRatePercent = 12.0,
            custodyFeeAnnualPercent = 0.0,
            ipcaAnnualPercent = 4.5
        )!!
        val sustainable = CompoundInterestEngine.calculateSustainableRealMonthlyIncome(
            capital = targetCapital,
            annualRatePercent = 12.0,
            custodyFeeAnnualPercent = 0.0,
            ipcaAnnualPercent = 4.5
        )
        assertEquals(desiredMonthlyIncome, sustainable, 1e-4)

        // When annual rate <= IPCA, perpetual real income is not possible
        assertNull(
            CompoundInterestEngine.calculateTargetCapitalForRealIncome(
                desiredMonthlyRealIncome = 2_000.0,
                annualRatePercent = 4.0,
                ipcaAnnualPercent = 4.5
            )
        )

        val sim = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 1000.0,
                monthlyContribution = 100.0,
                annualRatePercent = 12.0,
                months = 3,
                startDate = YearMonthValue(2026, 12),
                investmentType = InvestmentType.PERSONALIZADO
            )
        )
        val csvLines = CompoundInterestEngine.formatCsv(sim).trim().lines()
        assertEquals(4, csvLines.size)
        assertTrue(csvLines.first().startsWith("Mes,Periodo,Investido (R$)"))
        assertTrue(csvLines[1].startsWith("1,Jan/2027,1100.00,"))
    }
}
