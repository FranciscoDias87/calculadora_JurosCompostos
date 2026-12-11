package com.simulajuros.shared

enum class InvestmentType(
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val isTaxExempt: Boolean
) {
    CDB_CDI(
        displayName = "CDB",
        shortBadge = "% do CDI",
        description = "Rentabilidade atrelada ao CDI (BCB) com IR regressivo por aporte.",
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
        val newYear = totalMonths.floorDiv(12)
        val newMonth = totalMonths.mod(12) + 1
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
            val (year, month) = currentYearMonth()
            return YearMonthValue(year = year, month = month)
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
    val ipcaRealSpreadPercent: Double = 6.0,
    val custodyFeeAnnualPercent: Double = 0.0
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
    val effectiveAnnualRatePercent: Double,
    val equivalentMonthlyRate: Double,
    val totalInvested: Double,
    val totalInterest: Double,
    val finalAmount: Double,
    val returnOnInvestedPercent: Double,
    val incomeTaxRatePercent: Double,
    val estimatedTaxAmount: Double,
    val netFinalAmount: Double,
    val realAnnualReturnPercent: Double?,
    val isEstimatedRateFallback: Boolean = false,
    val rows: List<MonthlyBreakdown>
)

data class SimulationPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val input: SimulationInput
)
