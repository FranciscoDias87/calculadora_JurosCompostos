package com.example

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.simulajuros.shared.CompoundInterestEngine
import com.simulajuros.shared.SimulationResult
import com.example.ui.AppTab
import com.example.ui.SimulatorViewModel
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.theme.SimulaJurosTheme
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SimulatorViewModel = viewModel(
                factory = SimulatorViewModel.factory(applicationContext)
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SimulaJurosTheme(darkTheme = darkTheme) {
                SimulaJurosApp(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulaJurosApp(
    viewModel: SimulatorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val pinnedMessage = stringResource(R.string.scenario_pinned_toast)

    BackHandler(enabled = uiState.selectedTab != AppTab.SIMULATOR) {
        viewModel.selectTab(AppTab.SIMULATOR)
    }

    val onPinScenario = {
        val added = viewModel.pinCurrentScenario()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (added) pinnedMessage else "Este cenário já está na comparação"
            )
        }
        Unit
    }

    val onShareSummary = {
        sharePlainText(
            context = context,
            title = context.getString(R.string.share_chooser_title),
            content = CompoundInterestEngine.formatShareSummary(uiState.result)
        )
    }

    val onShareCsv = {
        shareCsvFile(
            context = context,
            title = context.getString(R.string.export_csv),
            result = uiState.result
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.subtitle_app),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.resetToDefault() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("action_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = stringResource(R.string.action_reset)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setInfoDialogVisible(true) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("action_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.action_info)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        pinnedCount = uiState.pinnedScenarios.size
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        pinnedCount = uiState.pinnedScenarios.size
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (uiState.selectedTab) {
                    AppTab.SIMULATOR -> SimulatorScreen(
                        uiState = uiState,
                        onRefreshBcb = viewModel::refreshBcbRates,
                        onSelectInvestmentType = viewModel::selectInvestmentType,
                        onCdiMultiplierChange = viewModel::onCdiMultiplierChanged,
                        onIpcaSpreadChange = viewModel::onIpcaSpreadChanged,
                        onCustodyFeeChange = viewModel::onCustodyFeeChanged,
                        onSelectPeriodMode = viewModel::selectPeriodInputMode,
                        onStartDateChange = viewModel::onStartDateChanged,
                        onEndDateChange = viewModel::onEndDateChanged,
                        onInitialCapitalChange = viewModel::onInitialCapitalChanged,
                        onMonthlyContributionChange = viewModel::onMonthlyContributionChanged,
                        onApplyGoalTarget = viewModel::applyGoalTarget,
                        onAnnualRateChange = viewModel::onAnnualRateChanged,
                        onMonthsChange = viewModel::onMonthsChanged,
                        onQuickMonthsSelect = viewModel::selectMonthsQuick,
                        onAdjustRate = viewModel::adjustAnnualRate,
                        onApplyPreset = viewModel::applyPreset,
                        onInspectMonth = viewModel::inspectMonth,
                        onPinScenario = onPinScenario,
                        onShareSummary = onShareSummary,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.SCHEDULE -> ScheduleScreen(
                        result = uiState.result,
                        showAnnualMilestonesOnly = uiState.showAnnualMilestonesOnly,
                        onToggleAnnualMilestones = viewModel::toggleAnnualMilestonesOnly,
                        onShareCsv = onShareCsv,
                        onShareSummary = onShareSummary,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.COMPARE -> CompareScreen(
                        scenarios = uiState.pinnedScenarios,
                        onPinCurrent = onPinScenario,
                        onLoadScenario = viewModel::loadPinnedScenario,
                        onRemoveScenario = viewModel::removePinnedScenario,
                        onClearAll = viewModel::clearPinnedScenarios,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (uiState.showInfoDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setInfoDialogVisible(false) },
            title = { Text(stringResource(R.string.info_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.theme_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.info_dialog_body),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Versão ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.setInfoDialogVisible(false) },
                    modifier = Modifier.testTag("info_dialog_close_button")
                ) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
    }
}

@Composable
private fun tabLabel(tab: AppTab): String {
    return when (tab) {
        AppTab.SIMULATOR -> stringResource(R.string.nav_simulator)
        AppTab.SCHEDULE -> stringResource(R.string.nav_schedule)
        AppTab.COMPARE -> stringResource(R.string.nav_compare)
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean, pinnedCount: Int) {
    val icon = when (tab) {
        AppTab.SIMULATOR -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
        AppTab.SCHEDULE -> if (selected) Icons.Filled.TableChart else Icons.Outlined.TableChart
        AppTab.COMPARE -> if (selected) Icons.AutoMirrored.Filled.CompareArrows else Icons.AutoMirrored.Outlined.CompareArrows
    }

    if (tab == AppTab.COMPARE && pinnedCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(pinnedCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}

private fun sharePlainText(context: Context, title: String, content: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(sendIntent, title))
}

private fun shareCsvFile(context: Context, title: String, result: SimulationResult) {
    val csv = CompoundInterestEngine.formatCsv(result)
    try {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "simulacao_${result.input.months}m.csv")
        // UTF-8 BOM helps Excel on mobile/desktop recognize Portuguese accents cleanly
        file.writeText("\uFEFF$csv", Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, title))
    } catch (_: Exception) {
        sharePlainText(context, title, csv)
    }
}
