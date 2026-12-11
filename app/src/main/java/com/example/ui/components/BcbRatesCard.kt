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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.BrazilianFormatters
import com.example.ui.BcbRatesStatus
import com.example.ui.theme.JetBrainsMono

@Composable
fun BcbRatesCard(
    status: BcbRatesStatus,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bcb_rates_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        when (status) {
            is BcbRatesStatus.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp
                    )
                    Column {
                        Text(
                            text = "Banco Central do Brasil",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Buscando Selic, CDI, IPCA e Poupança...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is BcbRatesStatus.Ready -> {
                BcbRatesContent(
                    snapshot = status.snapshot,
                    subtitle = if (status.snapshot.isFromCache) {
                        "Cache BCB (Ref. ${status.snapshot.referenceDate})"
                    } else {
                        "Taxas oficiais BCB · Ref. ${status.snapshot.referenceDate}"
                    },
                    isOffline = false,
                    onRefresh = onRefresh
                )
            }

            is BcbRatesStatus.Error -> {
                val cached = status.cachedSnapshot
                if (cached != null) {
                    BcbRatesContent(
                        snapshot = cached,
                        subtitle = "Sem conexão · cache BCB de ${cached.referenceDate}",
                        isOffline = true,
                        onRefresh = onRefresh
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(
                                    text = "Banco Central indisponível",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Sem conexão no momento. Use Taxa Manual ou tente novamente.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bcb_retry_button")
                        ) {
                            Text("Tentar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BcbRatesContent(
    snapshot: BcbRatesSnapshot,
    subtitle: String,
    isOffline: Boolean,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = if (isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Banco Central (SGS)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bcb_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Atualizar taxas do Banco Central"
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BcbIndicatorChip(
                label = "Selic",
                value = snapshot.selicAnnual?.let { "${BrazilianFormatters.percent2(it)} a.a." } ?: "Indisp.",
                date = snapshot.selicDate
            )
            BcbIndicatorChip(
                label = "CDI",
                value = snapshot.cdiAnnual?.let { "${BrazilianFormatters.percent2(it)} a.a." } ?: "Indisp.",
                date = snapshot.cdiDate
            )
            BcbIndicatorChip(
                label = "IPCA 12m",
                value = snapshot.ipca12mAnnual?.let { "${BrazilianFormatters.percent2(it)} a.a." } ?: "Indisp.",
                date = snapshot.ipcaDate
            )
            BcbIndicatorChip(
                label = "Poupança",
                value = snapshot.poupancaMonthly?.let { "${BrazilianFormatters.percent2(it)} a.m." } ?: "Indisp.",
                date = snapshot.poupancaDate
            )
        }
    }
}

@Composable
private fun BcbIndicatorChip(
    label: String,
    value: String,
    date: String = ""
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = JetBrainsMono
                )
            }
            if (date.isNotBlank()) {
                Text(
                    text = "Ref. $date",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
    }
}
