package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.YearMonthValue
import com.example.ui.PeriodInputMode
import com.example.ui.SimulatorUiState
import com.example.ui.theme.JetBrainsMono

@Composable
fun ParametersCard(
    uiState: SimulatorUiState,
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
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val quickDurations = listOf(12, 24, 60, 120, 240)

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tipo de aplicação",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InvestmentType.entries.forEach { type ->
                    FilterChip(
                        selected = uiState.investmentType == type,
                        onClick = { onSelectInvestmentType(type) },
                        label = {
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("investment_type_${type.name.lowercase()}")
                    )
                }
            }

            Text(
                text = uiState.investmentType.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val parsedCapitalPreview = BrazilianFormatters.parseDecimalInput(uiState.initialCapitalText)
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
                supportingText = {
                    val text = uiState.capitalError
                        ?: parsedCapitalPreview?.takeIf { it >= 0.0 }?.let {
                            "= ${BrazilianFormatters.currency(it)}"
                        }
                    if (text != null) Text(text)
                },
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

            val parsedContributionPreview = BrazilianFormatters.parseDecimalInput(uiState.monthlyContributionText)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    supportingText = {
                        val text = uiState.contributionError
                            ?: parsedContributionPreview?.takeIf { it >= 0.0 }?.let {
                                "= ${BrazilianFormatters.currency(it)}/mês"
                            }
                        if (text != null) Text(text)
                    },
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
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            showGoalDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_goal_solver_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Calcular aporte para meta")
                    }
                }
            }

            // Rate Section (contextual to selected InvestmentType)
            when (uiState.investmentType) {
                InvestmentType.CDB_CDI, InvestmentType.LCI_LCA -> {
                    OutlinedTextField(
                        value = uiState.cdiMultiplierText,
                        onValueChange = onCdiMultiplierChange,
                        label = { Text("Percentual do CDI") },
                        leadingIcon = { Icon(Icons.Outlined.Percent, contentDescription = null) },
                        suffix = { Text("% do CDI", fontFamily = JetBrainsMono) },
                        isError = uiState.multiplierError != null,
                        supportingText = {
                            val bcbCdi = uiState.activeBcbRates?.cdiAnnual
                            val text = uiState.multiplierError
                                ?: if (bcbCdi != null) {
                                    "CDI BCB (${BrazilianFormatters.percent2(bcbCdi)}) → ${BrazilianFormatters.percent2(uiState.result.input.annualRatePercent)} a.a."
                                } else {
                                    "Aguardando CDI do Banco Central"
                                }
                            Text(text)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_cdi_multiplier")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = if (uiState.investmentType == InvestmentType.LCI_LCA) {
                            listOf("85", "90", "95", "100")
                        } else {
                            listOf("100", "105", "110", "120")
                        }
                        presets.forEach { pct ->
                            FilterChip(
                                selected = uiState.cdiMultiplierText == pct,
                                onClick = { onCdiMultiplierChange(pct) },
                                label = { Text("$pct% CDI") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                InvestmentType.TESOURO_IPCA -> {
                    OutlinedTextField(
                        value = uiState.ipcaRealSpreadText,
                        onValueChange = onIpcaSpreadChange,
                        label = { Text("Juro real acima do IPCA") },
                        leadingIcon = { Icon(Icons.Outlined.Percent, contentDescription = null) },
                        prefix = { Text("IPCA + ", fontFamily = JetBrainsMono) },
                        suffix = { Text("% a.a.", fontFamily = JetBrainsMono) },
                        isError = uiState.multiplierError != null,
                        supportingText = {
                            val bcbIpca = uiState.activeBcbRates?.ipca12mAnnual
                            val text = uiState.multiplierError
                                ?: if (bcbIpca != null) {
                                    "IPCA 12m (${BrazilianFormatters.percent2(bcbIpca)}) → ${BrazilianFormatters.percent2(uiState.result.input.annualRatePercent)} a.a."
                                } else {
                                    "Aguardando IPCA do Banco Central"
                                }
                            Text(text)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_ipca_spread")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("5", "6", "6,5", "7").forEach { spread ->
                            FilterChip(
                                selected = uiState.ipcaRealSpreadText == spread,
                                onClick = { onIpcaSpreadChange(spread) },
                                label = { Text("+$spread%") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                InvestmentType.TESOURO_SELIC, InvestmentType.POUPANCA -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (uiState.investmentType == InvestmentType.TESOURO_SELIC) {
                                    "Taxa vinculada à Selic Meta (BCB)"
                                } else {
                                    "Taxa vinculada à Poupança (BCB)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${BrazilianFormatters.percent2(uiState.result.input.annualRatePercent)} a.a. · " +
                                    "${BrazilianFormatters.percent4(uiState.result.equivalentMonthlyRate * 100.0)} a.m.",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                InvestmentType.PERSONALIZADO -> {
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
                                Icon(Icons.Outlined.Percent, contentDescription = null)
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

                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
            }

            // Optional Custody / Admin Fee
            OutlinedTextField(
                value = uiState.custodyFeeText,
                onValueChange = onCustodyFeeChange,
                label = { Text("Taxa de custódia / admin (opcional)") },
                suffix = { Text("% a.a.", fontFamily = JetBrainsMono) },
                isError = uiState.custodyFeeError != null,
                supportingText = {
                    Text(
                        uiState.custodyFeeError
                            ?: "Ex.: 0,20% a.a. B3 para Tesouro Direto (0% para isentos/CDB)"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_custody_fee")
            )

            // Period Mode Switcher: Mês/Ano Inicial e Final vs Total em Meses
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Período da aplicação",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.periodInputMode == PeriodInputMode.CALENDAR_RANGE,
                        onClick = { onSelectPeriodMode(PeriodInputMode.CALENDAR_RANGE) },
                        label = { Text("Mês/Ano inicial e final") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("period_mode_calendar")
                    )
                    FilterChip(
                        selected = uiState.periodInputMode == PeriodInputMode.MONTH_COUNT,
                        onClick = { onSelectPeriodMode(PeriodInputMode.MONTH_COUNT) },
                        label = { Text("Qtd. de meses") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("period_mode_months")
                    )
                }

                if (uiState.periodInputMode == PeriodInputMode.CALENDAR_RANGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DateSelectorButton(
                            label = "Mês/Ano inicial",
                            value = uiState.startDate.formatShort(),
                            icon = Icons.Outlined.CalendarMonth,
                            onClick = { showStartPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_date_selector")
                        )
                        DateSelectorButton(
                            label = "Mês/Ano final",
                            value = uiState.endDate.formatShort(),
                            icon = Icons.Outlined.Event,
                            onClick = { showEndPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("end_date_selector")
                        )
                    }

                    if (uiState.dateRangeError != null) {
                        Text(
                            text = uiState.dateRangeError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "Duração calculada: ${BrazilianFormatters.formatDuration(uiState.result.input.months)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = uiState.monthsText,
                        onValueChange = onMonthsChange,
                        label = { Text(stringResource(R.string.input_months)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Schedule, contentDescription = null)
                        },
                        supportingText = {
                            val text = uiState.monthsError
                                ?: "${BrazilianFormatters.formatDuration(uiState.result.input.months)} (${uiState.startDate.formatShort()} → ${uiState.endDate.formatShort()})"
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
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeMonths = uiState.monthsText.toIntOrNull()
                    quickDurations.forEach { m ->
                        val label = "${m / 12} ${if (m == 12) "ano" else "anos"}"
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

    if (showStartPicker) {
        MonthYearPickerDialog(
            title = "Mês e ano inicial",
            initial = uiState.startDate,
            onDismiss = { showStartPicker = false },
            onConfirm = { picked ->
                showStartPicker = false
                onStartDateChange(picked)
            }
        )
    }

    if (showEndPicker) {
        MonthYearPickerDialog(
            title = "Mês e ano final",
            initial = uiState.endDate,
            onDismiss = { showEndPicker = false },
            onConfirm = { picked ->
                showEndPicker = false
                onEndDateChange(picked)
            }
        )
    }

    if (showGoalDialog) {
        GoalSolverDialog(
            initialCapital = uiState.result.input.initialCapital,
            annualRatePercent = uiState.result.input.annualRatePercent,
            months = uiState.result.input.months,
            custodyFeeAnnualPercent = uiState.result.input.custodyFeeAnnualPercent,
            referenceIpcaAnnual = uiState.activeBcbRates?.ipca12mAnnual,
            onDismiss = { showGoalDialog = false },
            onApplyContribution = onApplyGoalTarget
        )
    }
}

@Composable
private fun DateSelectorButton(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
