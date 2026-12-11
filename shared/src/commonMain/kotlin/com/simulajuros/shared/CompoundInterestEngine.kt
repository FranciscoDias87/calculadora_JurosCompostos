package com.simulajuros.shared

import kotlin.math.pow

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
            InvestmentType.LCI_LCA -> rates.cdiAnnual?.let { it * (cdiMultiplierPercent / 100.0) }
            InvestmentType.POUPANCA -> rates.poupancaMonthly?.let {
                ((1.0 + (it / 100.0)).pow(12.0) - 1.0) * 100.0
            }
            InvestmentType.TESOURO_IPCA -> rates.ipca12mAnnual?.let { ipca ->
                ((1.0 + (ipca / 100.0)) * (1.0 + (ipcaRealSpreadPercent / 100.0)) - 1.0) * 100.0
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
     * Calcula o IR regressivo por aporte (cada aporte mensal tem seu próprio prazo
     * remanescente até o resgate: meses - k), somando exatamente todos os rendimentos.
     */
    fun calculatePerTrancheIncomeTax(
        initialCapital: Double,
        monthlyContribution: Double,
        monthlyRate: Double,
        months: Int,
        isTaxExempt: Boolean
    ): Double {
        if (isTaxExempt || monthlyRate <= 0.0) return 0.0
        var totalTax = 0.0

        if (initialCapital > 0.0) {
            val gain = initialCapital * ((1.0 + monthlyRate).pow(months) - 1.0)
            val rate = regressiveIncomeTaxRate(months, false)
            totalTax += gain * (rate / 100.0)
        }

        if (monthlyContribution > 0.0) {
            for (k in 1 until months) {
                val holdingMonths = months - k
                val gain = monthlyContribution * ((1.0 + monthlyRate).pow(holdingMonths) - 1.0)
                val rate = regressiveIncomeTaxRate(holdingMonths, false)
                totalTax += gain * (rate / 100.0)
            }
        }
        return totalTax.coerceAtLeast(0.0)
    }

    /**
     * Calcula o aporte mensal necessário para atingir `targetAmount` no prazo e taxa informados.
     */
    fun calculateRequiredMonthlyContribution(
        targetAmount: Double,
        initialCapital: Double,
        annualRatePercent: Double,
        months: Int,
        custodyFeeAnnualPercent: Double = 0.0
    ): Double {
        val safeMonths = months.coerceIn(1, 600)
        val safeTarget = targetAmount.coerceAtLeast(0.0)
        val safeCapital = initialCapital.coerceAtLeast(0.0)
        val netAnnual = effectiveAnnualAfterFee(annualRatePercent, custodyFeeAnnualPercent)
        val monthlyRate = (1.0 + (netAnnual / 100.0)).pow(1.0 / 12.0) - 1.0

        val needed = if (monthlyRate <= 1e-12) {
            (safeTarget - safeCapital) / safeMonths.toDouble()
        } else {
            val compoundFactor = (1.0 + monthlyRate).pow(safeMonths)
            val futureCapital = safeCapital * compoundFactor
            val annuityFactor = (compoundFactor - 1.0) / monthlyRate
            (safeTarget - futureCapital) / annuityFactor
        }
        return needed.coerceAtLeast(0.0)
    }

    fun calculateRealMonthlyRate(
        annualRatePercent: Double,
        custodyFeeAnnualPercent: Double = 0.0,
        ipcaAnnualPercent: Double = 4.5
    ): Double {
        val netAnnual = effectiveAnnualAfterFee(annualRatePercent, custodyFeeAnnualPercent)
        val ipcaFactor = 1.0 + (ipcaAnnualPercent.coerceAtLeast(0.0) / 100.0)
        val realAnnualFactor = (1.0 + netAnnual / 100.0) / ipcaFactor
        if (realAnnualFactor <= 1.0) return 0.0
        return realAnnualFactor.pow(1.0 / 12.0) - 1.0
    }

    fun calculateSustainableRealMonthlyIncome(
        capital: Double,
        annualRatePercent: Double,
        custodyFeeAnnualPercent: Double = 0.0,
        ipcaAnnualPercent: Double = 4.5
    ): Double {
        val realMonthlyRate = calculateRealMonthlyRate(
            annualRatePercent = annualRatePercent,
            custodyFeeAnnualPercent = custodyFeeAnnualPercent,
            ipcaAnnualPercent = ipcaAnnualPercent
        )
        return capital.coerceAtLeast(0.0) * realMonthlyRate
    }

    fun calculateTargetCapitalForRealIncome(
        desiredMonthlyRealIncome: Double,
        annualRatePercent: Double,
        custodyFeeAnnualPercent: Double = 0.0,
        ipcaAnnualPercent: Double = 4.5
    ): Double? {
        val realMonthlyRate = calculateRealMonthlyRate(
            annualRatePercent = annualRatePercent,
            custodyFeeAnnualPercent = custodyFeeAnnualPercent,
            ipcaAnnualPercent = ipcaAnnualPercent
        )
        if (realMonthlyRate <= 1e-9) return null
        return desiredMonthlyRealIncome.coerceAtLeast(0.0) / realMonthlyRate
    }

    private fun effectiveAnnualAfterFee(
        annualRatePercent: Double,
        custodyFeeAnnualPercent: Double
    ): Double {
        val safeGross = annualRatePercent.coerceIn(0.0, 500.0)
        val safeFee = custodyFeeAnnualPercent.coerceIn(0.0, 20.0)
        if (safeFee == 0.0) return safeGross
        val grossFactor = 1.0 + (safeGross / 100.0)
        val feeFactor = 1.0 - (safeFee / 100.0)
        return ((grossFactor * feeFactor) - 1.0).coerceAtLeast(0.0) * 100.0
    }

    fun simulate(
        input: SimulationInput,
        referenceIpcaAnnual: Double? = null,
        isEstimatedRateFallback: Boolean = false
    ): SimulationResult {
        val safeCapital = input.initialCapital.coerceAtLeast(0.0)
        val safeContribution = input.monthlyContribution.coerceAtLeast(0.0)
        val safeAnnualRate = input.annualRatePercent.coerceIn(0.0, 500.0)
        val safeFee = input.custodyFeeAnnualPercent.coerceIn(0.0, 20.0)
        val safeMonths = input.months.coerceIn(1, 600)

        val effectiveAnnual = effectiveAnnualAfterFee(safeAnnualRate, safeFee)
        val monthlyRate = (1.0 + (effectiveAnnual / 100.0)).pow(1.0 / 12.0) - 1.0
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

        val estimatedTax = calculatePerTrancheIncomeTax(
            initialCapital = safeCapital,
            monthlyContribution = safeContribution,
            monthlyRate = monthlyRate,
            months = safeMonths,
            isTaxExempt = input.investmentType.isTaxExempt
        )
        val effectiveTaxRate = if (totalInterest > 0.0) (estimatedTax / totalInterest) * 100.0 else 0.0
        val netFinalAmount = (balance - estimatedTax).coerceAtLeast(0.0)

        val realAnnualReturn = referenceIpcaAnnual?.let { ipca ->
            (((1.0 + effectiveAnnual / 100.0) / (1.0 + ipca / 100.0)) - 1.0) * 100.0
        }

        return SimulationResult(
            input = input.copy(
                initialCapital = safeCapital,
                monthlyContribution = safeContribution,
                annualRatePercent = safeAnnualRate,
                months = safeMonths,
                custodyFeeAnnualPercent = safeFee
            ),
            effectiveAnnualRatePercent = effectiveAnnual,
            equivalentMonthlyRate = monthlyRate,
            totalInvested = totalInvested,
            totalInterest = totalInterest,
            finalAmount = balance,
            returnOnInvestedPercent = returnPercent,
            incomeTaxRatePercent = effectiveTaxRate,
            estimatedTaxAmount = estimatedTax,
            netFinalAmount = netFinalAmount,
            realAnnualReturnPercent = realAnnualReturn,
            isEstimatedRateFallback = isEstimatedRateFallback,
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
        sb.appendLine("Taxa bruta anual: ${BrazilianFormatters.percent2(result.input.annualRatePercent)} a.a.")
        if (result.input.custodyFeeAnnualPercent > 0.0) {
            sb.appendLine("Taxa custódia/admin: ${BrazilianFormatters.percent2(result.input.custodyFeeAnnualPercent)} a.a. (líq. ${BrazilianFormatters.percent2(result.effectiveAnnualRatePercent)} a.a.)")
        }
        sb.appendLine("Taxa mensal equivalente: ${BrazilianFormatters.percent4(result.equivalentMonthlyRate * 100.0)} a.m.")
        sb.appendLine()
        sb.appendLine("Total Investido: ${BrazilianFormatters.currency(result.totalInvested)}")
        sb.appendLine("Total em Juros:  ${BrazilianFormatters.currency(result.totalInterest)}")
        sb.appendLine("Montante Bruto:  ${BrazilianFormatters.currency(result.finalAmount)}")
        if (result.incomeTaxRatePercent > 0.0) {
            sb.appendLine("IR regressivo por aporte (média ${BrazilianFormatters.percent1(result.incomeTaxRatePercent)}): -${BrazilianFormatters.currency(result.estimatedTaxAmount)}")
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
            sb.append(BrazilianFormatters.decimal2Dot(row.totalInvested)).append(',')
            sb.append(BrazilianFormatters.decimal2Dot(row.monthlyInterest)).append(',')
            sb.append(BrazilianFormatters.decimal2Dot(row.totalBalance)).append(',')
            sb.append(BrazilianFormatters.decimal2Dot(row.accumulatedInterest)).append('\n')
        }
        return sb.toString()
    }
}
