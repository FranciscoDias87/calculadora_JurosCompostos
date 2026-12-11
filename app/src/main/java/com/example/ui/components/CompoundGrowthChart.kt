package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.MonthlyBreakdown
import com.simulajuros.shared.SimulationResult
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFinanceColors
import kotlin.math.roundToInt

@Composable
fun CompoundGrowthChart(
    result: SimulationResult,
    inspectedIndex: Int?,
    onInspectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val rows = result.rows
    val activeRow: MonthlyBreakdown? = inspectedIndex?.let { rows.getOrNull(it) } ?: rows.lastOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("growth_chart_card"),
        shape = MaterialTheme.shapes.large,
        color = surfaceColor,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.section_chart),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Toque ou arraste no gráfico para inspecionar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = labelColor
                    )
                }
                if (inspectedIndex != null) {
                    TextButton(
                        onClick = { onInspectIndex(null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chart_reset_inspection_button")
                    ) {
                        Text("Ver fim")
                    }
                }
            }

            // Live Scrubbed Tooltip Header
            if (activeRow != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mês ${activeRow.month} · ${activeRow.calendarLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = labelColor
                            )
                            Text(
                                text = BrazilianFormatters.currency(activeRow.totalBalance),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Investido: ${BrazilianFormatters.compactCurrency(activeRow.totalInvested)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.chartInvested
                            )
                            Text(
                                text = "Juros acum.: ${BrazilianFormatters.compactCurrency(activeRow.accumulatedInterest)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = financeColors.chartInterest
                            )
                        }
                    }
                }
            }

            // Interactive Canvas Plot
            val maxValue = (rows.maxOfOrNull { it.totalBalance } ?: 1.0).coerceAtLeast(1.0)
            val minValue = result.input.initialCapital.coerceAtMost(maxValue * 0.85)
            val valueRange = (maxValue - minValue).coerceAtLeast(1.0)

            val chartA11yDescription = activeRow?.let { row ->
                "Gráfico de evolução patrimonial de ${result.input.startDate.formatShort()} até ${result.input.endDate.formatShort()}. " +
                    "Mês selecionado ${row.month} (${row.calendarLabel}): saldo ${BrazilianFormatters.currency(row.totalBalance)}, " +
                    "investido ${BrazilianFormatters.currency(row.totalInvested)}, juros acumulados ${BrazilianFormatters.currency(row.accumulatedInterest)}."
            } ?: "Gráfico de evolução patrimonial"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(top = 4.dp)
                    .semantics { contentDescription = chartA11yDescription }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .pointerInput(rows.size) {
                            detectTapGestures { offset ->
                                if (rows.isNotEmpty()) {
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val idx = (frac * (rows.size - 1)).roundToInt().coerceIn(0, rows.lastIndex)
                                    onInspectIndex(idx)
                                }
                            }
                        }
                        .pointerInput(rows.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = { },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    if (rows.isNotEmpty()) {
                                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val idx = (frac * (rows.size - 1)).roundToInt().coerceIn(0, rows.lastIndex)
                                        onInspectIndex(idx)
                                    }
                                }
                            )
                        }
                ) {
                    if (rows.isEmpty()) return@Canvas

                    val padTop = 14.dp.toPx()
                    val padBottom = 18.dp.toPx()
                    val padHoriz = 6.dp.toPx()
                    val chartW = (size.width - padHoriz * 2f).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                    // Horizontal dashed gridlines
                    val gridSteps = 4
                    for (i in 0..gridSteps) {
                        val y = padTop + chartH * (i.toFloat() / gridSteps.toFloat())
                        drawLine(
                            color = outlineColor.copy(alpha = 0.45f),
                            start = Offset(padHoriz, y),
                            end = Offset(size.width - padHoriz, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                    }

                    fun xFor(index: Int): Float {
                        return if (rows.size == 1) padHoriz + chartW * 0.5f
                        else padHoriz + (index.toFloat() / (rows.size - 1).toFloat()) * chartW
                    }

                    fun yFor(value: Double): Float {
                        val norm = ((value - minValue) / valueRange).toFloat().coerceIn(0f, 1f)
                        return padTop + chartH * (1f - norm)
                    }

                    val balancePath = Path()
                    val balanceFillPath = Path()
                    val investedPath = Path()

                    // Downsample gently if months > 120 to keep drawing silky-smooth
                    val step = if (rows.size > 120) (rows.size / 120).coerceAtLeast(1) else 1
                    val sampledIndices = buildList {
                        var i = 0
                        while (i < rows.size) {
                            add(i)
                            i += step
                        }
                        if (lastOrNull() != rows.lastIndex) add(rows.lastIndex)
                    }

                    sampledIndices.forEachIndexed { pos, idx ->
                        val row = rows[idx]
                        val x = xFor(idx)
                        val yBal = yFor(row.totalBalance)
                        val yInv = yFor(row.totalInvested)

                        if (pos == 0) {
                            balancePath.moveTo(x, yBal)
                            balanceFillPath.moveTo(x, padTop + chartH)
                            balanceFillPath.lineTo(x, yBal)
                            investedPath.moveTo(x, yInv)
                        } else {
                            balancePath.lineTo(x, yBal)
                            balanceFillPath.lineTo(x, yBal)
                            investedPath.lineTo(x, yInv)
                        }
                        if (pos == sampledIndices.lastIndex) {
                            balanceFillPath.lineTo(x, padTop + chartH)
                            balanceFillPath.close()
                        }
                    }

                    // Area under total balance
                    drawPath(
                        path = balanceFillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                financeColors.chartInterest.copy(alpha = 0.28f),
                                financeColors.chartInterest.copy(alpha = 0.02f)
                            ),
                            startY = padTop,
                            endY = padTop + chartH
                        )
                    )

                    // Invested curve (dashed teal/emerald)
                    drawPath(
                        path = investedPath,
                        color = financeColors.chartInvested,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    )

                    // Total balance curve (solid bold gold/amber)
                    drawPath(
                        path = balancePath,
                        color = financeColors.chartInterest,
                        style = Stroke(
                            width = 3.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Scrubber indicator
                    val highlightIdx = (inspectedIndex ?: rows.lastIndex).coerceIn(0, rows.lastIndex)
                    val highlightRow = rows[highlightIdx]
                    val hx = xFor(highlightIdx)
                    val hyBal = yFor(highlightRow.totalBalance)
                    val hyInv = yFor(highlightRow.totalInvested)

                    drawLine(
                        color = outlineColor,
                        start = Offset(hx, padTop),
                        end = Offset(hx, padTop + chartH),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    drawCircle(
                        color = surfaceColor,
                        radius = 6.dp.toPx(),
                        center = Offset(hx, hyInv)
                    )
                    drawCircle(
                        color = financeColors.chartInvested,
                        radius = 4.dp.toPx(),
                        center = Offset(hx, hyInv)
                    )

                    drawCircle(
                        color = surfaceColor,
                        radius = 7.dp.toPx(),
                        center = Offset(hx, hyBal)
                    )
                    drawCircle(
                        color = financeColors.chartInterest,
                        radius = 5.dp.toPx(),
                        center = Offset(hx, hyBal)
                    )
                }
            }

            // Legend + axis bounds
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChartLegendItem(
                        color = financeColors.chartInterest,
                        label = "Saldo Total"
                    )
                    ChartLegendItem(
                        color = financeColors.chartInvested,
                        label = "Total Investido"
                    )
                }
                Text(
                    text = "${result.input.startDate.formatShort()} → ${result.input.endDate.formatShort()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
