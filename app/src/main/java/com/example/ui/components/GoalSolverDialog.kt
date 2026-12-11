package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.simulajuros.shared.BrazilianFormatters
import com.simulajuros.shared.CompoundInterestEngine
import com.example.ui.theme.JetBrainsMono

private enum class GoalSolverMode {
    PATRIMONY,
    PASSIVE_INCOME
}

@Composable
fun GoalSolverDialog(
    initialCapital: Double,
    annualRatePercent: Double,
    months: Int,
    custodyFeeAnnualPercent: Double,
    referenceIpcaAnnual: Double?,
    onDismiss: () -> Unit,
    onApplyContribution: (Double) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            GoalSolverDialogContent(
                initialCapital = initialCapital,
                annualRatePercent = annualRatePercent,
                months = months,
                custodyFeeAnnualPercent = custodyFeeAnnualPercent,
                referenceIpcaAnnual = referenceIpcaAnnual,
                onDismiss = onDismiss,
                onApplyContribution = onApplyContribution
            )
        }
    }
}

@Composable
fun GoalSolverDialogContent(
    initialCapital: Double,
    annualRatePercent: Double,
    months: Int,
    custodyFeeAnnualPercent: Double,
    referenceIpcaAnnual: Double?,
    onDismiss: () -> Unit,
    onApplyContribution: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(GoalSolverMode.PATRIMONY) }
    var patrimonyText by remember { mutableStateOf("1000000") }
    var incomeText by remember { mutableStateOf("5000") }

    val effectiveIpca = referenceIpcaAnnual ?: 4.5
    val isLiveIpca = referenceIpcaAnnual != null

    val parsedPatrimony = BrazilianFormatters.parseDecimalInput(patrimonyText)
    val parsedDesiredIncome = BrazilianFormatters.parseDecimalInput(incomeText)

    val computedTargetCapital: Double? = when (mode) {
        GoalSolverMode.PATRIMONY -> parsedPatrimony?.takeIf { it > 0.0 }
        GoalSolverMode.PASSIVE_INCOME -> parsedDesiredIncome?.takeIf { it > 0.0 }?.let { income ->
            CompoundInterestEngine.calculateTargetCapitalForRealIncome(
                desiredMonthlyRealIncome = income,
                annualRatePercent = annualRatePercent,
                custodyFeeAnnualPercent = custodyFeeAnnualPercent,
                ipcaAnnualPercent = effectiveIpca
            )
        }
    }

    val requiredMonthly = computedTargetCapital?.let { target ->
        CompoundInterestEngine.calculateRequiredMonthlyContribution(
            targetAmount = target,
            initialCapital = initialCapital,
            annualRatePercent = annualRatePercent,
            months = months,
            custodyFeeAnnualPercent = custodyFeeAnnualPercent
        )
    }

    val sustainableRealMonthlyIncome = computedTargetCapital?.let { target ->
        CompoundInterestEngine.calculateSustainableRealMonthlyIncome(
            capital = target,
            annualRatePercent = annualRatePercent,
            custodyFeeAnnualPercent = custodyFeeAnnualPercent,
            ipcaAnnualPercent = effectiveIpca
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Simulação Reversa",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = mode == GoalSolverMode.PATRIMONY,
                onClick = { mode = GoalSolverMode.PATRIMONY },
                label = { Text("Meta de patrimônio") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_mode_patrimony")
            )
            FilterChip(
                selected = mode == GoalSolverMode.PASSIVE_INCOME,
                onClick = { mode = GoalSolverMode.PASSIVE_INCOME },
                label = { Text("Renda passiva") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_mode_passive_income")
            )
        }

        Text(
            text = if (mode == GoalSolverMode.PATRIMONY) {
                "Descubra o aporte mensal para atingir seu objetivo em ${BrazilianFormatters.formatDuration(months)} a ${BrazilianFormatters.percent2(annualRatePercent)} a.a."
            } else {
                "Calcule o patrimônio necessário para gerar renda mensal vitalícia acima da inflação (${if (isLiveIpca) "IPCA BCB" else "IPCA ref."} ${BrazilianFormatters.percent2(effectiveIpca)} a.a.)."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val currentText = if (mode == GoalSolverMode.PATRIMONY) patrimonyText else incomeText
        val currentParsed = if (mode == GoalSolverMode.PATRIMONY) parsedPatrimony else parsedDesiredIncome
        OutlinedTextField(
            value = currentText,
            onValueChange = { value ->
                if (mode == GoalSolverMode.PATRIMONY) patrimonyText = value else incomeText = value
            },
            label = {
                Text(
                    if (mode == GoalSolverMode.PATRIMONY) {
                        "Meta de montante final"
                    } else {
                        "Renda mensal real desejada"
                    }
                )
            },
            prefix = { Text("R$ ", fontFamily = JetBrainsMono) },
            supportingText = currentParsed?.takeIf { it > 0.0 }?.let { amount ->
                {
                    Text(
                        if (mode == GoalSolverMode.PATRIMONY) {
                            "= ${BrazilianFormatters.currency(amount)}"
                        } else {
                            "= ${BrazilianFormatters.currency(amount)}/mês livre de inflação"
                        }
                    )
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_target_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mode == GoalSolverMode.PATRIMONY) {
                listOf(
                    "100000" to "R$ 100 mil",
                    "500000" to "R$ 500 mil",
                    "1000000" to "R$ 1 mi"
                ).forEach { (raw, label) ->
                    FilterChip(
                        selected = patrimonyText == raw,
                        onClick = { patrimonyText = raw },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            } else {
                listOf(
                    "2000" to "R$ 2 mil/mês",
                    "5000" to "R$ 5 mil/mês",
                    "10000" to "R$ 10 mil/mês"
                ).forEach { (raw, label) ->
                    FilterChip(
                        selected = incomeText == raw,
                        onClick = { incomeText = raw },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        if (computedTargetCapital != null && requiredMonthly != null && sustainableRealMonthlyIncome != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (mode == GoalSolverMode.PASSIVE_INCOME) {
                        Text(
                            text = "Patrimônio necessário p/ perpetuidade real",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = BrazilianFormatters.currency(computedTargetCapital),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    }

                    Text(
                        text = "Aporte mensal necessário",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${BrazilianFormatters.currency(requiredMonthly)} / mês",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("goal_required_monthly_text")
                    )

                    if (mode == GoalSolverMode.PATRIMONY) {
                        Text(
                            text = if (sustainableRealMonthlyIncome > 0.0) {
                                "Renda real acima do IPCA: ${BrazilianFormatters.currency(sustainableRealMonthlyIncome)}/mês"
                            } else {
                                "Taxa abaixo do IPCA (${BrazilianFormatters.percent2(effectiveIpca)} a.a.) não gera renda real positiva."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (mode == GoalSolverMode.PASSIVE_INCOME && parsedDesiredIncome != null && parsedDesiredIncome > 0.0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "A taxa líquida atual precisa superar o IPCA (${BrazilianFormatters.percent2(effectiveIpca)} a.a.) para gerar renda mensal sem perder para a inflação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    computedTargetCapital?.let { target ->
                        onApplyContribution(target)
                        onDismiss()
                    }
                },
                enabled = computedTargetCapital != null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("goal_apply_button")
            ) {
                Text("Aplicar aporte")
            }
        }
    }
}
