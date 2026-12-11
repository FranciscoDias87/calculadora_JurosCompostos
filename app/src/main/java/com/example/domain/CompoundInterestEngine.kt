package com.example.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

data class SimulationInput(
    val initialCapital: Double,
    val monthlyContribution: Double,
    val annualRatePercent: Double,
    val months: Int
)

data class MonthlyBreakdown(
    val month: Int,
    val totalInvested: Double,
    val monthlyInterest: Double,
    val totalBalance: Double,
    val accumulatedInterest: Double
)

data class SimulationResult(
    val input: SimulationInput,
    val equivalentMonthlyRate: Double,
    val totalInvested: Double,
    val totalInterest: Double,
    val finalAmount: Double,
    val returnOnInvestedPercent: Double,
    val rows: List<MonthlyBreakdown>
)

data class SimulationPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val input: SimulationInput
)

object CompoundInterestEngine {

    val presets: List<SimulationPreset> = listOf(
        SimulationPreset(
            id = "reserva",
            title = "Reserva 12%",
            subtitle = "R$ 5 mil + R$ 500/mês · 2 anos",
            input = SimulationInput(
                initialCapital = 5_000.0,
                monthlyContribution = 500.0,
                annualRatePercent = 12.0,
                months = 24
            )
        ),
        SimulationPreset(
            id = "medio_prazo",
            title = "Carteira 13,5%",
            subtitle = "R$ 10 mil + R$ 1 mil/mês · 5 anos",
            input = SimulationInput(
                initialCapital = 10_000.0,
                monthlyContribution = 1_000.0,
                annualRatePercent = 13.5,
                months = 60
            )
        ),
        SimulationPreset(
            id = "aposentadoria",
            title = "Longo Prazo 11%",
            subtitle = "R$ 20 mil + R$ 1,5 mil/mês · 20 anos",
            input = SimulationInput(
                initialCapital = 20_000.0,
                monthlyContribution = 1_500.0,
                annualRatePercent = 11.0,
                months = 240
            )
        ),
        SimulationPreset(
            id = "primeiro_milhao",
            title = "Rumo ao Milhão",
            subtitle = "R$ 50 mil + R$ 2,5 mil/mês · 15 anos",
            input = SimulationInput(
                initialCapital = 50_000.0,
                monthlyContribution = 2_500.0,
                annualRatePercent = 12.5,
                months = 180
            )
        )
    )

    /**
     * Implements the exact Python compound interest formula:
     * taxa_mensal = (1 + (taxa_anual / 100)) ** (1 / 12) - 1
     * For each month 1..meses:
     *   juros_mes = saldo * taxa_mensal
     *   saldo += juros_mes + aporte
     *   total_investido += aporte
     */
    fun simulate(input: SimulationInput): SimulationResult {
        val safeCapital = input.initialCapital.coerceAtLeast(0.0)
        val safeContribution = input.monthlyContribution.coerceAtLeast(0.0)
        val safeAnnualRate = input.annualRatePercent.coerceIn(0.0, 500.0)
        val safeMonths = input.months.coerceIn(1, 600)

        val monthlyRate = (1.0 + (safeAnnualRate / 100.0)).pow(1.0 / 12.0) - 1.0
        var balance = safeCapital
        var totalInvested = safeCapital

        val rows = ArrayList<MonthlyBreakdown>(safeMonths)
        for (month in 1..safeMonths) {
            val monthlyInterest = balance * monthlyRate
            balance += monthlyInterest + safeContribution
            totalInvested += safeContribution
            rows.add(
                MonthlyBreakdown(
                    month = month,
                    totalInvested = totalInvested,
                    monthlyInterest = monthlyInterest,
                    totalBalance = balance,
                    accumulatedInterest = (balance - totalInvested).coerceAtLeast(0.0)
                )
            )
        }

        val totalInterest = (balance - totalInvested).coerceAtLeast(0.0)
        val returnPercent = if (totalInvested > 0.0) (totalInterest / totalInvested) * 100.0 else 0.0

        return SimulationResult(
            input = SimulationInput(safeCapital, safeContribution, safeAnnualRate, safeMonths),
            equivalentMonthlyRate = monthlyRate,
            totalInvested = totalInvested,
            totalInterest = totalInterest,
            finalAmount = balance,
            returnOnInvestedPercent = returnPercent,
            rows = rows
        )
    }

    fun formatShareSummary(result: SimulationResult): String {
        val sb = StringBuilder()
        sb.appendLine("=== Simulação de Juros Compostos (Simula Juros) ===")
        sb.appendLine("Valor inicial: ${BrazilianFormatters.currency(result.input.initialCapital)}")
        sb.appendLine("Aporte mensal: ${BrazilianFormatters.currency(result.input.monthlyContribution)}")
        sb.appendLine("Taxa anual: ${BrazilianFormatters.percent2(result.input.annualRatePercent)} a.a.")
        sb.appendLine("Taxa mensal equivalente: ${BrazilianFormatters.percent4(result.equivalentMonthlyRate * 100.0)} a.m.")
        sb.appendLine("Prazo: ${BrazilianFormatters.formatDuration(result.input.months)}")
        sb.appendLine()
        sb.appendLine("Total Investido: ${BrazilianFormatters.currency(result.totalInvested)}")
        sb.appendLine("Total em Juros:  ${BrazilianFormatters.currency(result.totalInterest)}")
        sb.appendLine("Montante Final:  ${BrazilianFormatters.currency(result.finalAmount)}")
        sb.appendLine("Rentabilidade sobre investido: +${BrazilianFormatters.percent2(result.returnOnInvestedPercent)}")
        return sb.toString()
    }

    fun formatCsv(result: SimulationResult): String {
        val sb = StringBuilder()
        sb.appendLine("Mes,Investido (R$),Juros no Mes (R$),Saldo Total (R$),Juros Acumulados (R$)")
        result.rows.forEach { row ->
            sb.append(row.month).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.totalInvested)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.monthlyInterest)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.totalBalance)).append(',')
            sb.append(String.format(Locale.US, "%.2f", row.accumulatedInterest)).append('\n')
        }
        return sb.toString()
    }
}

object BrazilianFormatters {
    private val ptBr = Locale.Builder().setLanguage("pt").setRegion("BR").build()

    fun currency(value: Double): String {
        val nf = NumberFormat.getCurrencyInstance(ptBr)
        return nf.format(value)
    }

    fun compactCurrency(value: Double): String {
        return when {
            value >= 1_000_000.0 -> String.format(ptBr, "R$ %.2f M", value / 1_000_000.0)
            value >= 1_000.0 -> String.format(ptBr, "R$ %.1f mil", value / 1_000.0)
            else -> currency(value)
        }
    }

    fun percent4(value: Double): String = String.format(ptBr, "%.4f%%", value)

    fun percent2(value: Double): String = String.format(ptBr, "%.2f%%", value)

    fun formatDuration(months: Int): String {
        val years = months / 12
        val remMonths = months % 12
        return when {
            years == 0 -> "$months ${if (months == 1) "mês" else "meses"}"
            remMonths == 0 -> "$months meses ($years ${if (years == 1) "ano" else "anos"})"
            else -> "$months meses (${years}a ${remMonths}m)"
        }
    }

    fun parseDecimalInput(raw: String): Double? {
        val cleaned = raw.trim()
            .replace("R$", "")
            .replace("%", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        // Handle Brazilian format (1.234,56) vs US decimal (1234.56)
        val normalized = if (cleaned.contains(",")) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned
        }
        return normalized.toDoubleOrNull()
    }
}
