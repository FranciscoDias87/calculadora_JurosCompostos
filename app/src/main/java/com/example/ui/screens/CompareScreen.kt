package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.simulajuros.shared.BrazilianFormatters
import com.example.ui.PinnedScenario
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFinanceColors

@Composable
fun CompareScreen(
    scenarios: List<PinnedScenario>,
    onPinCurrent: () -> Unit,
    onLoadScenario: (PinnedScenario) -> Unit,
    onRemoveScenario: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val bestFinalAmount = scenarios.maxOfOrNull { it.result.finalAmount }
    val bestNetAmount = scenarios.maxOfOrNull { it.result.netFinalAmount }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPinCurrent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("compare_pin_current_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.compare_add_current))
                }

                if (scenarios.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("compare_clear_all_button")
                    ) {
                        Text(stringResource(R.string.compare_clear_all))
                    }
                }
            }

            if (scenarios.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.compare_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.compare_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(scenarios.size) {
                    if (scenarios.size >= 2) {
                        listState.scrollToItem(0)
                    }
                }
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.testTag("compare_list")
                ) {
                    if (scenarios.size >= 2) {
                        item(key = "comparison_chart") {
                            ScenarioComparisonChart(scenarios = scenarios)
                        }
                    }

                    items(scenarios, key = { it.id }) { scenario ->
                        val isBestNet = bestNetAmount != null &&
                            scenarios.size > 1 &&
                            scenario.result.netFinalAmount == bestNetAmount
                        val isBestGross = bestFinalAmount != null &&
                            scenarios.size > 1 &&
                            scenario.result.finalAmount == bestFinalAmount

                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = if (isBestNet || isBestGross) 4.dp else 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = scenario.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isBestNet) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "Melhor Líquido",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        } else if (isBestGross) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "Maior Bruto",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveScenario(scenario.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remover ${scenario.label}"
                                        )
                                    }
                                }

                                Text(
                                    text = "${scenario.result.input.startDate.formatShort()} → ${scenario.result.input.endDate.formatShort()} · " +
                                        "Inicial ${BrazilianFormatters.currency(scenario.result.input.initialCapital)} · " +
                                        "Aporte ${BrazilianFormatters.currency(scenario.result.input.monthlyContribution)}/mês",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Investido",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = BrazilianFormatters.currency(scenario.result.totalInvested),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (scenario.result.incomeTaxRatePercent == 0.0) "Líquido (Isento)" else "Líquido est.",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = BrazilianFormatters.currency(scenario.result.netFinalAmount),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                            color = financeColors.chartInterest
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Bruto Final",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = BrazilianFormatters.currency(scenario.result.finalAmount),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onLoadScenario(scenario) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Carregar no Simulador")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScenarioComparisonChart(
    scenarios: List<PinnedScenario>
) {
    var showNetCurve by remember { mutableStateOf(false) }
    val financeColors = LocalFinanceColors.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        financeColors.chartInterest,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error
    )
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    fun scenarioDisplayEndValue(s: PinnedScenario): Double {
        return if (showNetCurve) s.result.netFinalAmount else s.result.finalAmount
    }

    fun scenarioPointValue(s: PinnedScenario, rowIndex: Int): Double {
        val row = s.result.rows[rowIndex]
        if (!showNetCurve || s.result.incomeTaxRatePercent <= 0.0) return row.totalBalance
        val avgTaxFraction = (s.result.incomeTaxRatePercent / 100.0).coerceIn(0.0, 0.25)
        return (row.totalBalance - (row.accumulatedInterest * avgTaxFraction)).coerceAtLeast(row.totalInvested)
    }

    val maxMonths = (scenarios.maxOfOrNull { it.result.rows.size } ?: 1).coerceAtLeast(1)
    val maxBalance = (scenarios.maxOfOrNull { scenarioDisplayEndValue(it) } ?: 1.0).coerceAtLeast(1.0)
    val minBalance = scenarios.minOfOrNull { it.result.input.initialCapital } ?: 0.0
    val range = (maxBalance - minBalance).coerceAtLeast(1.0)

    val a11ySummary = buildString {
        append(
            if (showNetCurve) {
                "Gráfico comparativo de valor líquido estimado entre ${scenarios.size} cenários: "
            } else {
                "Gráfico comparativo de valor bruto entre ${scenarios.size} cenários: "
            }
        )
        scenarios.forEachIndexed { idx, s ->
            if (idx > 0) append("; ")
            append("${s.label} alcança ${BrazilianFormatters.currency(scenarioDisplayEndValue(s))}")
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = surfaceColor,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comparison_overlay_chart")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Comparação visual",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showNetCurve,
                        onClick = { showNetCurve = false },
                        label = { Text("Bruto") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("compare_chart_mode_gross")
                    )
                    FilterChip(
                        selected = showNetCurve,
                        onClick = { showNetCurve = true },
                        label = { Text("Líquido") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("compare_chart_mode_net")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .semantics {
                        contentDescription = a11ySummary
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 10.dp.toPx()
                    val w = (size.width - pad * 2f).coerceAtLeast(1f)
                    val h = (size.height - pad * 2f).coerceAtLeast(1f)

                    for (i in 0..3) {
                        val y = pad + h * (i / 3f)
                        drawLine(
                            color = outlineColor.copy(alpha = 0.45f),
                            start = Offset(pad, y),
                            end = Offset(size.width - pad, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                    }

                    scenarios.forEachIndexed { idx, scenario ->
                        val color = palette[idx % palette.size]
                        val rows = scenario.result.rows
                        if (rows.isEmpty()) return@forEachIndexed

                        val path = Path()
                        val step = if (rows.size > 100) (rows.size / 100).coerceAtLeast(1) else 1
                        val indices = buildList {
                            var i = 0
                            while (i < rows.size) {
                                add(i)
                                i += step
                            }
                            if (lastOrNull() != rows.lastIndex) add(rows.lastIndex)
                        }

                        var lastX = pad
                        var lastY = pad + h
                        indices.forEachIndexed { pos, rowIdx ->
                            val row = rows[rowIdx]
                            val x = if (maxMonths == 1) pad + w * 0.5f
                            else pad + (row.month.toFloat() / maxMonths.toFloat()) * w
                            val valY = scenarioPointValue(scenario, rowIdx)
                            val normY = ((valY - minBalance) / range).toFloat().coerceIn(0f, 1f)
                            val y = pad + h * (1f - normY)

                            if (pos == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            lastX = x
                            lastY = y
                        }

                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawCircle(
                            color = surfaceColor,
                            radius = 5.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                        drawCircle(
                            color = color,
                            radius = 3.5.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scenarios.forEachIndexed { idx, scenario ->
                    val color = palette[idx % palette.size]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "${scenario.label} (${BrazilianFormatters.compactCurrency(scenarioDisplayEndValue(scenario))})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
