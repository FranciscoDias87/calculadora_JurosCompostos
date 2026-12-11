package com.simulajuros.shared

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

object BrazilianFormatters {

    private const val NBSP = '\u00A0'

    fun currency(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        val sign = if (safe < -1e-9) "-" else ""
        val formatted = formatFixed(
            value = abs(safe),
            decimals = 2,
            decimalSeparator = ',',
            groupingSeparator = '.'
        )
        return "${sign}R$${NBSP}$formatted"
    }

    fun compactCurrency(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        return when {
            safe >= 1_000_000.0 -> "R$ ${formatFixed(safe / 1_000_000.0, 2, ',', groupingSeparator = null)} M"
            safe >= 1_000.0 -> "R$ ${formatFixed(safe / 1_000.0, 1, ',', groupingSeparator = null)} mil"
            else -> currency(safe)
        }
    }

    fun percent4(value: Double): String = "${formatSignedFixed(value, 4, ',') }%"

    fun percent2(value: Double): String = "${formatSignedFixed(value, 2, ',') }%"

    fun percent1(value: Double): String = "${formatSignedFixed(value, 1, ',') }%"

    fun decimal2Dot(value: Double): String = formatSignedFixed(value, 2, '.')

    fun decimal2Comma(value: Double): String = formatSignedFixed(value, 2, ',')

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
            .replace(NBSP.toString(), "")
        if (cleaned.isEmpty()) return null
        val normalized = if (cleaned.contains(",")) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned
        }
        return normalized.toDoubleOrNull()
    }

    private fun formatSignedFixed(
        value: Double,
        decimals: Int,
        decimalSeparator: Char
    ): String {
        val safe = if (value.isFinite()) value else 0.0
        val sign = if (safe < -1e-12) "-" else ""
        return sign + formatFixed(abs(safe), decimals, decimalSeparator, groupingSeparator = null)
    }

    private fun formatFixed(
        value: Double,
        decimals: Int,
        decimalSeparator: Char,
        groupingSeparator: Char?
    ): String {
        val scale = 10.0.pow(decimals).toLong()
        val scaled = round(value * scale)
        val integerPart = (scaled / scale).toLong()
        val fractionPart = (scaled % scale).toLong()

        val intTextRaw = integerPart.toString()
        val intText = if (groupingSeparator != null && intTextRaw.length > 3) {
            buildString {
                for (index in intTextRaw.indices) {
                    if (index > 0 && (intTextRaw.length - index) % 3 == 0) {
                        append(groupingSeparator)
                    }
                    append(intTextRaw[index])
                }
            }
        } else {
            intTextRaw
        }

        if (decimals <= 0) return intText
        val fracText = fractionPart.toString().padStart(decimals, '0')
        return "$intText$decimalSeparator$fracText"
    }
}
