package com.example

import com.example.domain.BrazilianFormatters
import com.example.domain.CompoundInterestEngine
import com.example.domain.SimulationInput
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.pow

class CompoundInterestEngineTest {

    @Test
    fun `simulate matches python compound interest formula exactly`() {
        val input = SimulationInput(
            initialCapital = 1000.0,
            monthlyContribution = 200.0,
            annualRatePercent = 12.0,
            months = 12
        )

        val result = CompoundInterestEngine.simulate(input)
        val expectedMonthlyRate = 1.12.pow(1.0 / 12.0) - 1.0

        assertEquals(expectedMonthlyRate, result.equivalentMonthlyRate, 1e-12)
        assertEquals(12, result.rows.size)
        assertEquals(3400.0, result.totalInvested, 1e-6)

        // Manual step-by-step verification matching Python loop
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
    fun `simulate handles zero rate cleanly`() {
        val result = CompoundInterestEngine.simulate(
            SimulationInput(
                initialCapital = 500.0,
                monthlyContribution = 100.0,
                annualRatePercent = 0.0,
                months = 10
            )
        )
        assertEquals(0.0, result.equivalentMonthlyRate, 1e-12)
        assertEquals(1500.0, result.totalInvested, 1e-6)
        assertEquals(0.0, result.totalInterest, 1e-6)
        assertEquals(1500.0, result.finalAmount, 1e-6)
    }

    @Test
    fun `parseDecimalInput handles brazilian and dot decimals`() {
        assertEquals(1250.50, BrazilianFormatters.parseDecimalInput("1.250,50")!!, 1e-6)
        assertEquals(12.5, BrazilianFormatters.parseDecimalInput("12,5")!!, 1e-6)
        assertEquals(12.5, BrazilianFormatters.parseDecimalInput("12.5")!!, 1e-6)
        assertEquals(5000.0, BrazilianFormatters.parseDecimalInput("R$ 5000")!!, 1e-6)
    }
}
