package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationPreset
import com.simulajuros.shared.YearMonthValue
import com.example.ui.PeriodInputMode
import com.example.ui.SimulatorUiState
import com.example.ui.components.BcbRatesCard
import com.example.ui.components.CompoundGrowthChart
import com.example.ui.components.HeroSummaryCard
import com.example.ui.components.ParametersCard

@Composable
fun SimulatorScreen(
    uiState: SimulatorUiState,
    onRefreshBcb: () -> Unit,
    onSelectInvestmentType: (InvestmentType) -> Unit,
    onCdiMultiplierChange: (String) -> Unit,
    onIpcaSpreadChange: (String) -> Unit,
    onCustodyFeeChange: (String) -> Unit,
    onSelectPeriodMode: (PeriodInputMode) -> Unit,
    onStartDateChange: (YearMonthValue) -> Unit,
    onEndDateChange: (YearMonthValue) -> Unit,
    onInitialCapitalChange: (String) -> Unit,
    onMonthlyContributionChange: (String) -> Unit,
    onApplyGoalTarget: (Double) -> Unit,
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
                        .weight(0.46f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BcbRatesCard(
                        status = uiState.bcbRatesStatus,
                        onRefresh = onRefreshBcb
                    )
                    PresetSection(
                        selectedPresetId = uiState.selectedPresetId,
                        onApplyPreset = onApplyPreset
                    )
                    ParametersCard(
                        uiState = uiState,
                        onSelectInvestmentType = onSelectInvestmentType,
                        onCdiMultiplierChange = onCdiMultiplierChange,
                        onIpcaSpreadChange = onIpcaSpreadChange,
                        onCustodyFeeChange = onCustodyFeeChange,
                        onSelectPeriodMode = onSelectPeriodMode,
                        onStartDateChange = onStartDateChange,
                        onEndDateChange = onEndDateChange,
                        onInitialCapitalChange = onInitialCapitalChange,
                        onMonthlyContributionChange = onMonthlyContributionChange,
                        onApplyGoalTarget = onApplyGoalTarget,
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
                        .weight(0.54f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeroSummaryCard(
                        result = uiState.result,
                        hasValidationError = uiState.hasAnyValidationError
                    )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BcbRatesCard(
                        status = uiState.bcbRatesStatus,
                        onRefresh = onRefreshBcb
                    )

                    HeroSummaryCard(
                        result = uiState.result,
                        hasValidationError = uiState.hasAnyValidationError
                    )

                    PresetSection(
                        selectedPresetId = uiState.selectedPresetId,
                        onApplyPreset = onApplyPreset
                    )

                    ParametersCard(
                        uiState = uiState,
                        onSelectInvestmentType = onSelectInvestmentType,
                        onCdiMultiplierChange = onCdiMultiplierChange,
                        onIpcaSpreadChange = onIpcaSpreadChange,
                        onCustodyFeeChange = onCustodyFeeChange,
                        onSelectPeriodMode = onSelectPeriodMode,
                        onStartDateChange = onStartDateChange,
                        onEndDateChange = onEndDateChange,
                        onInitialCapitalChange = onInitialCapitalChange,
                        onMonthlyContributionChange = onMonthlyContributionChange,
                        onApplyGoalTarget = onApplyGoalTarget,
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
