package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.SimulationInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

data class StoredScenario(
    val id: Long,
    val label: String,
    val input: SimulationInput
)

data class PersistedSimulatorData(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val initialCapitalText: String? = null,
    val monthlyContributionText: String? = null,
    val annualRateText: String? = null,
    val monthsText: String? = null,
    val pinnedScenarios: List<StoredScenario> = emptyList()
)

interface SimulatorStorage {
    val data: Flow<PersistedSimulatorData>
    suspend fun saveThemeMode(mode: ThemeMode)
    suspend fun saveLastInputs(
        initialCapitalText: String,
        monthlyContributionText: String,
        annualRateText: String,
        monthsText: String
    )
    suspend fun savePinnedScenarios(scenarios: List<StoredScenario>)
}

class InMemorySimulatorStorage : SimulatorStorage {
    private val _state = MutableStateFlow(PersistedSimulatorData())
    override val data: Flow<PersistedSimulatorData> = _state.asStateFlow()

    override suspend fun saveThemeMode(mode: ThemeMode) {
        _state.value = _state.value.copy(themeMode = mode)
    }

    override suspend fun saveLastInputs(
        initialCapitalText: String,
        monthlyContributionText: String,
        annualRateText: String,
        monthsText: String
    ) {
        _state.value = _state.value.copy(
            initialCapitalText = initialCapitalText,
            monthlyContributionText = monthlyContributionText,
            annualRateText = annualRateText,
            monthsText = monthsText
        )
    }

    override suspend fun savePinnedScenarios(scenarios: List<StoredScenario>) {
        _state.value = _state.value.copy(pinnedScenarios = scenarios)
    }
}

private val Context.simulaJurosDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "simula_juros_prefs"
)

class DataStoreSimulatorStorage(private val context: Context) : SimulatorStorage {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CAPITAL = stringPreferencesKey("last_capital")
        val CONTRIBUTION = stringPreferencesKey("last_contribution")
        val ANNUAL_RATE = stringPreferencesKey("last_annual_rate")
        val MONTHS = stringPreferencesKey("last_months")
        val PINNED_SCENARIOS = stringPreferencesKey("pinned_scenarios_json")
    }

    override val data: Flow<PersistedSimulatorData> = context.simulaJurosDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM

        val scenarios = parseScenarios(prefs[Keys.PINNED_SCENARIOS])

        PersistedSimulatorData(
            themeMode = theme,
            initialCapitalText = prefs[Keys.CAPITAL],
            monthlyContributionText = prefs[Keys.CONTRIBUTION],
            annualRateText = prefs[Keys.ANNUAL_RATE],
            monthsText = prefs[Keys.MONTHS],
            pinnedScenarios = scenarios
        )
    }

    override suspend fun saveThemeMode(mode: ThemeMode) {
        context.simulaJurosDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun saveLastInputs(
        initialCapitalText: String,
        monthlyContributionText: String,
        annualRateText: String,
        monthsText: String
    ) {
        context.simulaJurosDataStore.edit { prefs ->
            prefs[Keys.CAPITAL] = initialCapitalText
            prefs[Keys.CONTRIBUTION] = monthlyContributionText
            prefs[Keys.ANNUAL_RATE] = annualRateText
            prefs[Keys.MONTHS] = monthsText
        }
    }

    override suspend fun savePinnedScenarios(scenarios: List<StoredScenario>) {
        context.simulaJurosDataStore.edit { prefs ->
            prefs[Keys.PINNED_SCENARIOS] = serializeScenarios(scenarios)
        }
    }

    private fun serializeScenarios(scenarios: List<StoredScenario>): String {
        val array = JSONArray()
        scenarios.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("initialCapital", item.input.initialCapital)
                put("monthlyContribution", item.input.monthlyContribution)
                put("annualRatePercent", item.input.annualRatePercent)
                put("months", item.input.months)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseScenarios(raw: String?): List<StoredScenario> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        StoredScenario(
                            id = obj.getLong("id"),
                            label = obj.getString("label"),
                            input = SimulationInput(
                                initialCapital = obj.getDouble("initialCapital"),
                                monthlyContribution = obj.getDouble("monthlyContribution"),
                                annualRatePercent = obj.getDouble("annualRatePercent"),
                                months = obj.getInt("months")
                            )
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
