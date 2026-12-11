package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.SimulationResult
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFinanceColors

@Composable
fun HeroSummaryCard(
    result: SimulationResult,
    hasValidationError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(financeColors.heroStart, financeColors.heroEnd)
    )

    val initialFraction = if (result.finalAmount > 0.0) {
        (result.input.initialCapital / result.finalAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val contribTotal = (result.totalInvested - result.input.initialCapital).coerceAtLeast(0.0)
    val contribFraction = if (result.finalAmount > 0.0) {
        (contribTotal / result.finalAmount).toFloat().coerceIn(0f, 1f - initialFraction)
    } else 0f
    val interestFraction = (1f - initialFraction - contribFraction).coerceAtLeast(0f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(gradient)
            .animateContentSize()
            .testTag("hero_summary_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val circleColor = Color.White.copy(alpha = 0.06f)
            drawCircle(
                color = circleColor,
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.15f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = circleColor,
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.15f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasValidationError || result.isEstimatedRateFallback) {
                Surface(
                    color = Color(0xFFFFB74D).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasValidationError) {
                            "Corrija os campos com erro para atualizar o cálculo"
                        } else {
                            "Taxa BCB indisponível no momento — exibindo referência temporária"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFE0B2),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${result.input.investmentType.displayName} · ${result.input.startDate.formatShort()} → ${result.input.endDate.formatShort()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = financeColors.heroOnSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.hero_final_amount_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = financeColors.heroOnSurface.copy(alpha = 0.72f)
                    )
                }

                Surface(
                    color = financeColors.heroAccent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = financeColors.heroAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "+${BrazilianFormatters.percent2(result.returnOnInvestedPercent)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = financeColors.heroAccent
                        )
                    }
                }
            }

            Text(
                text = BrazilianFormatters.currency(result.finalAmount),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = financeColors.heroOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("hero_final_amount_text")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    val rateLabel = if (result.input.custodyFeeAnnualPercent > 0.0) {
                        "${BrazilianFormatters.percent2(result.effectiveAnnualRatePercent)} a.a. líq. (${BrazilianFormatters.percent4(result.equivalentMonthlyRate * 100.0)} a.m.)"
                    } else {
                        "${BrazilianFormatters.percent2(result.input.annualRatePercent)} a.a. (${BrazilianFormatters.percent4(result.equivalentMonthlyRate * 100.0)} a.m.)"
                    }
                    Text(
                        text = rateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.heroOnSurface.copy(alpha = 0.94f),
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("hero_monthly_rate_text")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroMetricPill(
                    label = stringResource(R.string.label_total_invested),
                    value = BrazilianFormatters.currency(result.totalInvested),
                    dotColor = Color(0xFF7BE5BE),
                    textColor = financeColors.heroOnSurface,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricPill(
                    label = stringResource(R.string.label_total_interest),
                    value = BrazilianFormatters.currency(result.totalInterest),
                    dotColor = financeColors.heroAccent,
                    textColor = financeColors.heroOnSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Net after IR + Real Return + Passive Monthly Income strip
            val monthlyPassiveAtMaturity = result.finalAmount * result.equivalentMonthlyRate
            Surface(
                color = Color.Black.copy(alpha = 0.22f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (result.incomeTaxRatePercent == 0.0) {
                                    "Líquido (Isento de IR)"
                                } else {
                                    "Líquido est. (IR ${BrazilianFormatters.percent1(result.incomeTaxRatePercent)} s/ juros)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = financeColors.heroOnSurface.copy(alpha = 0.78f)
                            )
                            Text(
                                text = BrazilianFormatters.currency(result.netFinalAmount),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFF8CF2CB)
                            )
                        }

                        result.realAnnualReturnPercent?.let { realPct ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Acima do IPCA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = financeColors.heroOnSurface.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "${if (realPct >= 0) "+" else ""}${BrazilianFormatters.percent2(realPct)} a.a.",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (realPct >= 0) financeColors.heroAccent else Color(0xFFFFB4AB)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Renda passiva est. no fim",
                            style = MaterialTheme.typography.labelMedium,
                            color = financeColors.heroOnSurface.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${BrazilianFormatters.currency(monthlyPassiveAtMaturity)}/mês",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = financeColors.heroOnSurface,
                            modifier = Modifier.testTag("hero_passive_income_text")
                        )
                    }
                }
            }

            // Stacked composition bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    if (initialFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(initialFraction)
                                .fillMaxSize()
                                .background(Color(0xFFA7F3D0))
                        )
                    }
                    if (contribFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(contribFraction)
                                .fillMaxSize()
                                .background(Color(0xFF4AD2A1))
                        )
                    }
                    if (interestFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(interestFraction)
                                .fillMaxSize()
                                .background(financeColors.heroAccent)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDotLabel(
                        color = Color(0xFFA7F3D0),
                        text = "Inicial",
                        textColor = financeColors.heroOnSurface.copy(alpha = 0.78f)
                    )
                    LegendDotLabel(
                        color = Color(0xFF4AD2A1),
                        text = "Aportes",
                        textColor = financeColors.heroOnSurface.copy(alpha = 0.78f)
                    )
                    LegendDotLabel(
                        color = financeColors.heroAccent,
                        text = "Juros (${(interestFraction * 100).toInt()}%)",
                        textColor = financeColors.heroOnSurface.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    dotColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.18f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDotLabel(
    color: Color,
    text: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}
