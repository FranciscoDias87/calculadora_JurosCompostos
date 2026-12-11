package com.simulajuros.shared

data class FormValidationResult(
    val capitalError: String?,
    val contributionError: String?,
    val rateError: String?,
    val monthsError: String?,
    val custodyFeeError: String?,
    val multiplierError: String?,
    val effectiveAnnualRate: Double?,
    val isEstimatedFallback: Boolean,
    val validatedInput: SimulationInput?
)

object SimulationFormValidator {

    fun validate(
        initialCapitalText: String,
        monthlyContributionText: String,
        annualRateText: String,
        monthsText: String,
        custodyFeeText: String,
        cdiMultiplierText: String,
        ipcaRealSpreadText: String,
        startDate: YearMonthValue,
        dateRangeError: String?,
        investmentType: InvestmentType,
        bcbRates: BcbRatesSnapshot?
    ): FormValidationResult {
        val capital = BrazilianFormatters.parseDecimalInput(initialCapitalText)
        val contribution = BrazilianFormatters.parseDecimalInput(monthlyContributionText)
        val manualRate = BrazilianFormatters.parseDecimalInput(annualRateText)
        val months = monthsText.toIntOrNull()
        val cdiMult = BrazilianFormatters.parseDecimalInput(cdiMultiplierText)
        val ipcaSpread = BrazilianFormatters.parseDecimalInput(ipcaRealSpreadText)
        val custodyFee = BrazilianFormatters.parseDecimalInput(custodyFeeText)

        val capitalError = if (capital == null || capital < 0.0) "Valor inválido" else null
        val contributionError = if (contribution == null || contribution < 0.0) "Valor inválido" else null
        val monthsError = if (months == null || months !in 1..600) "Entre 1 e 600 meses" else null
        val custodyFeeError = if (custodyFee == null || custodyFee < 0.0 || custodyFee > 20.0) {
            "Entre 0% e 20% a.a."
        } else null

        val multiplierError = when (investmentType) {
            InvestmentType.CDB_CDI, InvestmentType.LCI_LCA -> {
                if (cdiMult == null || cdiMult <= 0.0 || cdiMult > 500.0) "Entre 1% e 500% do CDI" else null
            }
            InvestmentType.TESOURO_IPCA -> {
                if (ipcaSpread == null || ipcaSpread < 0.0 || ipcaSpread > 50.0) "Entre 0% e 50% a.a." else null
            }
            else -> null
        }

        val bcbDerivedRate = CompoundInterestEngine.computeAnnualRateForProduct(
            type = investmentType,
            manualAnnualRate = manualRate ?: 0.0,
            cdiMultiplierPercent = cdiMult ?: 100.0,
            ipcaRealSpreadPercent = ipcaSpread ?: 6.0,
            bcbRates = bcbRates
        )

        val isFallback = investmentType != InvestmentType.PERSONALIZADO && bcbDerivedRate == null
        val effectiveAnnualRate = bcbDerivedRate ?: manualRate
        val rateError = if (effectiveAnnualRate == null || effectiveAnnualRate < 0.0 || effectiveAnnualRate > 500.0) {
            "Entre 0% e 500%"
        } else null

        val allValid = capitalError == null &&
            contributionError == null &&
            rateError == null &&
            monthsError == null &&
            custodyFeeError == null &&
            dateRangeError == null &&
            multiplierError == null

        val validatedInput = if (allValid) {
            SimulationInput(
                initialCapital = capital!!,
                monthlyContribution = contribution!!,
                annualRatePercent = effectiveAnnualRate!!,
                months = months!!,
                startDate = startDate,
                investmentType = investmentType,
                cdiMultiplierPercent = cdiMult ?: 100.0,
                ipcaRealSpreadPercent = ipcaSpread ?: 6.0,
                custodyFeeAnnualPercent = custodyFee!!
            )
        } else {
            null
        }

        return FormValidationResult(
            capitalError = capitalError,
            contributionError = contributionError,
            rateError = rateError,
            monthsError = monthsError,
            custodyFeeError = custodyFeeError,
            multiplierError = multiplierError,
            effectiveAnnualRate = if (bcbDerivedRate != null) effectiveAnnualRate else null,
            isEstimatedFallback = isFallback,
            validatedInput = validatedInput
        )
    }

    data class DateRangeSyncResult(
        val startDate: YearMonthValue,
        val endDate: YearMonthValue,
        val monthsText: String,
        val dateRangeError: String?
    )

    fun syncStartDate(
        newStart: YearMonthValue,
        currentEnd: YearMonthValue,
        currentMonthsText: String,
        fallbackMonths: Int,
        isCalendarRangeMode: Boolean
    ): DateRangeSyncResult {
        val currentMonths = currentMonthsText.toIntOrNull()?.coerceIn(1, 600) ?: fallbackMonths
        return if (isCalendarRangeMode) {
            val diff = newStart.monthsUntil(currentEnd)
            if (diff in 1..600) {
                DateRangeSyncResult(
                    startDate = newStart,
                    endDate = currentEnd,
                    monthsText = diff.toString(),
                    dateRangeError = null
                )
            } else {
                DateRangeSyncResult(
                    startDate = newStart,
                    endDate = newStart.plusMonths(currentMonths),
                    monthsText = currentMonths.toString(),
                    dateRangeError = null
                )
            }
        } else {
            DateRangeSyncResult(
                startDate = newStart,
                endDate = newStart.plusMonths(currentMonths),
                monthsText = currentMonthsText,
                dateRangeError = null
            )
        }
    }

    fun syncEndDate(
        startDate: YearMonthValue,
        newEnd: YearMonthValue,
        currentMonthsText: String
    ): DateRangeSyncResult {
        val diff = startDate.monthsUntil(newEnd)
        val dateError = when {
            diff < 1 -> "O mês final deve ser posterior ao inicial"
            diff > 600 -> "Prazo máximo de 600 meses (50 anos)"
            else -> null
        }
        return DateRangeSyncResult(
            startDate = startDate,
            endDate = newEnd,
            monthsText = if (dateError == null) diff.toString() else currentMonthsText,
            dateRangeError = dateError
        )
    }

    fun syncMonthsInput(
        rawValue: String,
        startDate: YearMonthValue,
        currentEnd: YearMonthValue
    ): DateRangeSyncResult {
        val digitsOnly = rawValue.filter { it.isDigit() }
        val parsed = digitsOnly.toIntOrNull()
        val updatedEnd = if (parsed != null && parsed in 1..600) {
            startDate.plusMonths(parsed)
        } else {
            currentEnd
        }
        return DateRangeSyncResult(
            startDate = startDate,
            endDate = updatedEnd,
            monthsText = digitsOnly,
            dateRangeError = null
        )
    }
}
