package com.example.domain

import com.example.data.BcbRatesSnapshot
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.pow

enum class InvestmentType(
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val isTaxExempt: Boolean
) {
    CDB_CDI(
        displayName = "CDB",
        shortBadge = "% do CDI",
        description = "Rentabilidade atrelada ao CDI (BCB) com IR regressivo sobre o lucro.",
        isTaxExempt = false
    ),
    LCI_LCA(
        displayName = "LCI / LCA",
        shortBadge = "Isento IR",
        description = "Títulos isentos de Imposto de Renda atrelados a um percentual do CDI.",
        isTaxExempt = true
    ),
    TESOURO_SELIC(
        displayName = "Tesouro Selic",
        shortBadge = "Selic Meta",
        description = "Título público pós-fixado que acompanha a taxa básica Selic (BCB).",
        isTaxExempt = false
    ),
    POUPANCA(
        displayName = "Poupança",
        shortBadge = "Isento IR",
        description = "Caderneta de poupança (regra nova BCB), isenta de Imposto de Renda.",
        isTaxExempt = true
    ),
    TESOURO_IPCA(
        displayName = "Tesouro IPCA+",
        shortBadge = "IPCA + Real",
        description = "Combina a inflação oficial (IPCA 12m BCB) com uma taxa real fixa ao ano.",
        isTaxExempt = false
    ),
    PERSONALIZADO(
        displayName = "Taxa Manual",
        shortBadge = "% a.a.",
        description = "Informe manualmente qualquer taxa anual (%) como no simulador original.",
        isTaxExempt = false
    )
}

data class YearMonthValue(
    val year: Int,
    val month: Int
) {
    init {
        require(month in 1..12) { "Month must be 1..12" }
    }

    fun plusMonths(delta: Int): YearMonthValue {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        return YearMonthValue(newYear, newMonth)
    }

    fun monthsUntil(end: YearMonthValue): Int {
        return (end.year - year) * 12 + (end.month - month)
    }

    fun formatShort(): String {
        val monthName = MONTH_NAMES_PT[month - 1]
        return "$monthName/$year"
    }

    companion object {
        private val MONTH_NAMES_PT = listOf(
            "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
            "Jul", "Ago", "Set", "Out", "Nov", "Dez"
        )

        fun current(): YearMonthValue {
            val cal = Calendar.getInstance()
            return YearMonthValue(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1
            )
        }
    }
}

data class SimulationInput(
    val initialCapital: Double,
    val monthlyContribution: Double,
    val annualRatePercent: Double,
    val months: Int,
    val startDate: YearMonthValue = YearMonthValue.current(),
    val investmentType: InvestmentType = InvestmentType.PERSONALIZADO,
    val cdiMultiplierPercent: Double = 100.0,
    val ipcaRealSpreadPercent: Double = 6.0
) {
    val endDate: YearMonthValue
        get() = startDate.plusMonths(months)
}

data class MonthlyBreakdown(
    val month: Int,
    val calendarLabel: String,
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
    val incomeTaxRatePercent: Double,
    val estimatedTaxAmount: Double,
    val netFinalAmount: Double,
    val realAnnualReturnPercent: Double?,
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
            id = "reserva_cdb",
            title = "CDB 100% CDI",
            subtitle = "R$ 5 mil + R$ 500/mês · 2 anos",
            input = SimulationInput(
                initialCapital = 5_000.0,
                monthlyContribution = 500.0,
                annualRatePercent = 12.0,
                months = 24,
                investmentType = InvestmentType.CDB_CDI,
                cdiMultiplierPercent = 100.0
            )
        ),
        SimulationPreset(
            id = "lci_isenta",
            title = "LCI 92% CDI",
            subtitle = "Isento de IR · 3 anos",
            input = SimulationInput(
                initialCapital = 10_000.0,
                monthlyContribution = 1_000.0,
                annualRatePercent = 11.0,
                months = 36,
                investmentType = InvestmentType.LCI_LCA,
                cdiMultiplierPercent = 92.0
            )
        ),
        SimulationPreset(
            id = "tesouro_selic",
            title = "Tesouro Selic",
            subtitle = "Reserva pós-fixada · 5 anos",
            input = SimulationInput(
                initialCapital = 15_000.0,
                monthlyContribution = 1_200.0,
                annualRatePercent = 12.0,
                months = 60,
                investmentType = InvestmentType.TESOURO_SELIC
            )
        ),
        SimulationPreset(
            id = "tesouro_ipca",
            title = "IPCA+ 6,5%",
            subtitle = "Proteção inflação · 10 anos",
            input = SimulationInput(
                initialCapital = 20_000.0,
                monthlyContribution = 1_500.0,
                annualRatePercent = 11.0,
                months = 120,
                investmentType = InvestmentType.TESOURO_IPCA,
                ipcaRealSpreadPercent = 6.5
            )
        )
    )

    fun computeAnnualRateForProduct(
        type: InvestmentType,
        manualAnnualRate: Double,
        cdiMultiplierPercent: Double,
        ipcaRealSpreadPercent: Double,
        bcbRates: BcbRatesSnapshot?
    ): Double? {
        if (type == InvestmentType.PERSONALIZADO) return manualAnnualRate
        val rates = bcbRates ?: return null
        return when (type) {
            InvestmentType.TESOURO_SELIC -> rates.selicAnnual
            InvestmentType.CDB_CDI,
            InvestmentType.LCI_LCA -> rates.cdiAnnual * (cdiMultiplierPercent / 100.0)
            InvestmentType.POUPANCA -> ((1.0 + (rates.poupancaMonthly / 100.0)).pow(12.0) - 1.0) * 100.0
            InvestmentType.TESOURO_IPCA -> {
                ((1.0 + (rates.ipca12mAnnual / 100.0)) * (1.0 + (ipcaRealSpreadPercent / 100.0)) - 1.0) * 100.0
            }
            InvestmentType.PERSONALIZADO -> manualAnnualRate
        }
    }

    /**
     * Tabela regressiva brasileira de IR sobre rendimentos de renda fixa:
     * até 6 meses (180 dias): 22,5% | 7-12m: 20% | 13-24m: 17,5% | > 24m: 15%
     */
    fun regressiveIncomeTaxRate(months: Int, isTaxExempt: Boolean): Double {
        if (isTaxExempt) return 0.0
        return when {
            months <= 6 -> 22.5
            months <= 12 -> 20.0
            months <= 24 -> 17.5
            else -> 15.0
        }
    }

    /**
     * Exact Python compound interest formula:
     * taxa_mensal = (1 + (taxa_anual / 100)) ** (1 / 12) - 1
     * For each month 1..meses:
     *   juros_mes = saldo * taxa_mensal
     *   saldo += juros_mes + aporte
     *   total_investido += aporte
     */
    fun simulate(
        input: SimulationInput,
        referenceIpcaAnnual: Double? = null
    ): SimulationResult {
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
            val calLabel = input.startDate.plusMonths(month).formatShort()
            rows.add(
                MonthlyBreakdown(
                    month = month,
                    calendarLabel = calLabel,
                    totalInvested = totalInvested,
                    monthlyInterest = monthlyInterest,
                    totalBalance = balance,
                    accumulatedInterest = (balance - totalInvested).coerceAtLeast(0.0)
                )
            )
        }

        val totalInterest = (balance - totalInvested).coerceAtLeast(0.0)
        val returnPercent = if (totalInvested > 0.0) (totalInterest / totalInvested) * 100.0 else 0.0

        val taxRate = regressiveIncomeTaxRate(safeMonths, input.investmentType.isTaxExempt)
        val estimatedTax = totalInterest * (taxRate / 100.0)
        val netFinalAmount = balance - estimatedTax

        val realAnnualReturn = referenceIpcaAnnual?.let { ipca ->
            (((1.0 + safeAnnualRate / 100.0) / (1.0 + ipca / 100.0)) - 1.0) * 100.0
        }

        return SimulationResult(
            input = input.copy(
                initialCapital = safeCapital,
                monthlyContribution = safeContribution,
                annualRatePercent = safeAnnualRate,
                months = safeMonths
            ),
            equivalentMonthlyRate = monthlyRate,
            totalInvested = totalInvested,
            totalInterest = totalInterest,
            finalAmount = balance,
            returnOnInvestedPercent = returnPercent,
            incomeTaxRatePercent = taxRate,
            estimatedTaxAmount = estimatedTax,
            netFinalAmount = netFinalAmount,
            realAnnualReturnPercent = realAnnualReturn,
            rows = rows
        )
    }

    fun formatShareSummary(result: SimulationResult): String {
        val sb = StringBuilder()
        sb.appendLine("=== Simulação de Juros Compostos (Simula Juros) ===")
        sb.appendLine("Modalidade: ${result.input.investmentType.displayName}")
        sb.appendLine("Período: ${result.input.startDate.formatShort()} → ${result.input.endDate.formatShort()} (${BrazilianFormatters.formatDuration(result.input.months)})")
        sb.appendLine("Valor inicial: ${BrazilianFormatters.currency(result.input.initialCapital)}")
        sb.appendLine("Aporte mensal: ${BrazilianFormatters.currency(result.input.monthlyContribution)}")
        sb.appendLine("Taxa anual: ${BrazilianFormatters.percent2(result.input.annualRatePercent)} a.a.")
        sb.appendLine("Taxa mensal equivalente: ${BrazilianFormatters.percent4(result.equivalentMonthlyRate * 100.0)} a.m.")
        sb.appendLine()
        sb.appendLine("Total Investido: ${BrazilianFormatters.currency(result.totalInvested)}")
        sb.appendLine("Total em Juros:  ${BrazilianFormatters.currency(result.totalInterest)}")
        sb.appendLine("Montante Bruto:  ${BrazilianFormatters.currency(result.finalAmount)}")
        if (result.incomeTaxRatePercent > 0.0) {
            sb.appendLine("IR estimado (${BrazilianFormatters.percent1(result.incomeTaxRatePercent)}): -${BrazilianFormatters.currency(result.estimatedTaxAmount)}")
            sb.appendLine("Montante Líquido: ${BrazilianFormatters.currency(result.netFinalAmount)}")
        } else {
            sb.appendLine("Imposto de Renda: Isento")
        }
        sb.appendLine("Rentabilidade sobre investido: +${BrazilianFormatters.percent2(result.returnOnInvestedPercent)}")
        return sb.toString()
    }

    fun formatCsv(result: SimulationResult): String {
        val sb = StringBuilder()
        sb.appendLine("Mes,Periodo,Investido (R$),Juros no Mes (R$),Saldo Total (R$),Juros Acumulados (R$)")
        result.rows.forEach { row ->
            sb.append(row.month).append(',')
            sb.append(row.calendarLabel).append(',')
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

    fun percent1(value: Double): String = String.format(ptBr, "%.1f%%", value)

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
        val normalized = if (cleaned.contains(",")) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned
        }
        return normalized.toDoubleOrNull()
    }
}
