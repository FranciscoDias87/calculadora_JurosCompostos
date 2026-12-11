package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BrazilianFormatters
import com.example.domain.CompoundInterestEngine
import com.example.domain.SimulationPreset
import com.example.ui.SimulatorUiState
import com.example.ui.components.CompoundGrowthChart
import com.example.ui.components.HeroSummaryCard
import com.example.ui.theme.JetBrainsMono

@Composable
fun SimulatorScreen(
    uiState: SimulatorUiState,
    onInitialCapitalChange: (String) -> Unit,
    onMonthlyContributionChange: (String) -> Unit,
    onAnnualRateChange: (String) -> Unit,
    onMonthsChange: (String) -> Unit,
    onQuickMonthsSelect: (Int) -> Unit,
    onAdjustRate: (Double) -> Unit,
    onApplyPreset: (SimulationPreset) -> Unit,
    onInspectMonth: (Int?) -> Unit,
    onPinScenario: () -> Unit,
    onShareSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PresetSection(
                        selectedPresetId = uiState.selectedPresetId,
                        onApplyPreset = onApplyPreset
                    )
                    ParametersCard(
                        uiState = uiState,
                        onInitialCapitalChange = onInitialCapitalChange,
                        onMonthlyContributionChange = onMonthlyContributionChange,
                        onAnnualRateChange = onAnnualRateChange,
                        onMonthsChange = onMonthsChange,
                        onQuickMonthsSelect = onQuickMonthsSelect,
                        onAdjustRate = onAdjustRate
                    )
                    ActionButtonsRow(
                        onPinScenario = onPinScenario,
                        onShareSummary = onShareSummary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeroSummaryCard(result = uiState.result)
                    CompoundGrowthChart(
                        result = uiState.result,
                        inspectedIndex = uiState.inspectedMonthIndex,
                        onInspectIndex = onInspectMonth
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeroSummaryCard(result = uiState.result)

                    PresetSection(
                        selectedPresetId = uiState.selectedPresetId,
                        onApplyPreset = onApplyPreset
                    )

                    ParametersCard(
                        uiState = uiState,
                        onInitialCapitalChange = onInitialCapitalChange,
                        onMonthlyContributionChange = onMonthlyContributionChange,
                        onAnnualRateChange = onAnnualRateChange,
                        onMonthsChange = onMonthsChange,
                        onQuickMonthsSelect = onQuickMonthsSelect,
                        onAdjustRate = onAdjustRate
                    )

                    ActionButtonsRow(
                        onPinScenario = onPinScenario,
                        onShareSummary = onShareSummary
                    )

                    CompoundGrowthChart(
                        result = uiState.result,
                        inspectedIndex = uiState.inspectedMonthIndex,
                        onInspectIndex = onInspectMonth
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PresetSection(
    selectedPresetId: String?,
    onApplyPreset: (SimulationPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.section_presets),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(CompoundInterestEngine.presets, key = { it.id }) { preset ->
                FilterChip(
                    selected = selectedPresetId == preset.id,
                    onClick = { onApplyPreset(preset) },
                    label = {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("preset_chip_${preset.id}")
                )
            }
        }
    }
}

@Composable
private fun ParametersCard(
    uiState: SimulatorUiState,
    onInitialCapitalChange: (String) -> Unit,
    onMonthlyContributionChange: (String) -> Unit,
    onAnnualRateChange: (String) -> Unit,
    onMonthsChange: (String) -> Unit,
    onQuickMonthsSelect: (Int) -> Unit,
    onAdjustRate: (Double) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val quickDurations = listOf(12, 24, 60, 120, 240)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.section_parameters),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = uiState.initialCapitalText,
                onValueChange = onInitialCapitalChange,
                label = { Text(stringResource(R.string.input_initial_capital)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null
                    )
                },
                prefix = { Text("R$ ", fontFamily = JetBrainsMono) },
                isError = uiState.capitalError != null,
                supportingText = uiState.capitalError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_initial_capital")
            )

            OutlinedTextField(
                value = uiState.monthlyContributionText,
                onValueChange = onMonthlyContributionChange,
                label = { Text(stringResource(R.string.input_monthly_contribution)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = null
                    )
                },
                prefix = { Text("R$ ", fontFamily = JetBrainsMono) },
                isError = uiState.contributionError != null,
                supportingText = uiState.contributionError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_monthly_contribution")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.annualRateText,
                    onValueChange = onAnnualRateChange,
                    label = { Text(stringResource(R.string.input_annual_rate)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Percent,
                            contentDescription = null
                        )
                    },
                    suffix = { Text("% a.a.", fontFamily = JetBrainsMono) },
                    isError = uiState.rateError != null,
                    supportingText = {
                        val text = uiState.rateError
                            ?: "Equiv. ${BrazilianFormatters.percent4(uiState.result.equivalentMonthlyRate * 100.0)} a.m."
                        Text(text)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_annual_rate")
                )

                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            IconButton(
                                onClick = { onAdjustRate(-0.5) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("rate_decrease_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Diminuir taxa anual em 0,5%"
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            IconButton(
                                onClick = { onAdjustRate(0.5) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("rate_increase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Aumentar taxa anual em 0,5%"
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = uiState.monthsText,
                onValueChange = onMonthsChange,
                label = { Text(stringResource(R.string.input_months)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null
                    )
                },
                supportingText = {
                    val text = uiState.monthsError
                        ?: BrazilianFormatters.formatDuration(uiState.result.input.months)
                    Text(text)
                },
                isError = uiState.monthsError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_months")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeMonths = uiState.monthsText.toIntOrNull()
                quickDurations.forEach { m ->
                    val label = if (m >= 12 && m % 12 == 0) "${m / 12} anos" else "${m}m"
                    FilterChip(
                        selected = activeMonths == m,
                        onClick = { onQuickMonthsSelect(m) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_months_$m")
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButtonsRow(
    onPinScenario: () -> Unit,
    onShareSummary: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onPinScenario,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("pin_scenario_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.action_pin_scenario),
                maxLines = 1
            )
        }

        FilledTonalButton(
            onClick = onShareSummary,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("share_summary_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.export_summary),
                maxLines = 1
            )
        }
    }
}
