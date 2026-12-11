package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.InvestmentType
import com.simulajuros.shared.SimulationInput
import com.simulajuros.shared.YearMonthValue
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
    val custodyFeeText: String = "0",
    val startYear: Int? = null,
    val startMonth: Int? = null,
    val investmentType: InvestmentType = InvestmentType.CDB_CDI,
    val cdiMultiplierText: String = "100",
    val ipcaRealSpreadText: String = "6",
    val pinnedScenarios: List<StoredScenario> = emptyList(),
    val cachedBcbRates: BcbRatesSnapshot? = null
)

interface SimulatorStorage {
    val data: Flow<PersistedSimulatorData>
    suspend fun saveThemeMode(mode: ThemeMode)
    suspend fun saveLastInputs(
        initialCapitalText: String,
        monthlyContributionText: String,
        annualRateText: String,
        monthsText: String,
        custodyFeeText: String,
        startDate: YearMonthValue,
        investmentType: InvestmentType,
        cdiMultiplierText: String,
        ipcaRealSpreadText: String
    )
    suspend fun savePinnedScenarios(scenarios: List<StoredScenario>)
    suspend fun saveBcbRatesCache(snapshot: BcbRatesSnapshot)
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
        monthsText: String,
        custodyFeeText: String,
        startDate: YearMonthValue,
        investmentType: InvestmentType,
        cdiMultiplierText: String,
        ipcaRealSpreadText: String
    ) {
        _state.value = _state.value.copy(
            initialCapitalText = initialCapitalText,
            monthlyContributionText = monthlyContributionText,
            annualRateText = annualRateText,
            monthsText = monthsText,
            custodyFeeText = custodyFeeText,
            startYear = startDate.year,
            startMonth = startDate.month,
            investmentType = investmentType,
            cdiMultiplierText = cdiMultiplierText,
            ipcaRealSpreadText = ipcaRealSpreadText
        )
    }

    override suspend fun savePinnedScenarios(scenarios: List<StoredScenario>) {
        _state.value = _state.value.copy(pinnedScenarios = scenarios)
    }

    override suspend fun saveBcbRatesCache(snapshot: BcbRatesSnapshot) {
        _state.value = _state.value.copy(cachedBcbRates = snapshot)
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
        val CUSTODY_FEE = stringPreferencesKey("last_custody_fee")
        val START_YEAR = stringPreferencesKey("last_start_year")
        val START_MONTH = stringPreferencesKey("last_start_month")
        val INVESTMENT_TYPE = stringPreferencesKey("last_investment_type")
        val CDI_MULTIPLIER = stringPreferencesKey("last_cdi_multiplier")
        val IPCA_SPREAD = stringPreferencesKey("last_ipca_spread")
        val PINNED_SCENARIOS = stringPreferencesKey("pinned_scenarios_json")
        val BCB_CACHE = stringPreferencesKey("bcb_rates_cache_json")
    }

    override val data: Flow<PersistedSimulatorData> = context.simulaJurosDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM

        val type = prefs[Keys.INVESTMENT_TYPE]?.let { raw ->
            InvestmentType.entries.firstOrNull { it.name == raw }
        } ?: InvestmentType.CDB_CDI

        PersistedSimulatorData(
            themeMode = theme,
            initialCapitalText = prefs[Keys.CAPITAL],
            monthlyContributionText = prefs[Keys.CONTRIBUTION],
            annualRateText = prefs[Keys.ANNUAL_RATE],
            monthsText = prefs[Keys.MONTHS],
            custodyFeeText = prefs[Keys.CUSTODY_FEE] ?: "0",
            startYear = prefs[Keys.START_YEAR]?.toIntOrNull(),
            startMonth = prefs[Keys.START_MONTH]?.toIntOrNull(),
            investmentType = type,
            cdiMultiplierText = prefs[Keys.CDI_MULTIPLIER] ?: "100",
            ipcaRealSpreadText = prefs[Keys.IPCA_SPREAD] ?: "6",
            pinnedScenarios = parseScenarios(prefs[Keys.PINNED_SCENARIOS]),
            cachedBcbRates = parseBcbCache(prefs[Keys.BCB_CACHE])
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
        monthsText: String,
        custodyFeeText: String,
        startDate: YearMonthValue,
        investmentType: InvestmentType,
        cdiMultiplierText: String,
        ipcaRealSpreadText: String
    ) {
        context.simulaJurosDataStore.edit { prefs ->
            prefs[Keys.CAPITAL] = initialCapitalText
            prefs[Keys.CONTRIBUTION] = monthlyContributionText
            prefs[Keys.ANNUAL_RATE] = annualRateText
            prefs[Keys.MONTHS] = monthsText
            prefs[Keys.CUSTODY_FEE] = custodyFeeText
            prefs[Keys.START_YEAR] = startDate.year.toString()
            prefs[Keys.START_MONTH] = startDate.month.toString()
            prefs[Keys.INVESTMENT_TYPE] = investmentType.name
            prefs[Keys.CDI_MULTIPLIER] = cdiMultiplierText
            prefs[Keys.IPCA_SPREAD] = ipcaRealSpreadText
        }
    }

    override suspend fun savePinnedScenarios(scenarios: List<StoredScenario>) {
        context.simulaJurosDataStore.edit { prefs ->
            prefs[Keys.PINNED_SCENARIOS] = serializeScenarios(scenarios)
        }
    }

    override suspend fun saveBcbRatesCache(snapshot: BcbRatesSnapshot) {
        context.simulaJurosDataStore.edit { prefs ->
            val obj = JSONObject().apply {
                put("selicAnnual", snapshot.selicAnnual ?: JSONObject.NULL)
                put("cdiAnnual", snapshot.cdiAnnual ?: JSONObject.NULL)
                put("poupancaMonthly", snapshot.poupancaMonthly ?: JSONObject.NULL)
                put("ipca12mAnnual", snapshot.ipca12mAnnual ?: JSONObject.NULL)
                put("selicDate", snapshot.selicDate)
                put("cdiDate", snapshot.cdiDate)
                put("poupancaDate", snapshot.poupancaDate)
                put("ipcaDate", snapshot.ipcaDate)
                put("referenceDate", snapshot.referenceDate)
                put("fetchedAtMillis", snapshot.fetchedAtMillis)
            }
            prefs[Keys.BCB_CACHE] = obj.toString()
        }
    }

    private fun parseBcbCache(raw: String?): BcbRatesSnapshot? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            fun optNullableDouble(key: String): Double? {
                return if (!obj.has(key) || obj.isNull(key)) null else obj.getDouble(key)
            }
            BcbRatesSnapshot(
                selicAnnual = optNullableDouble("selicAnnual"),
                cdiAnnual = optNullableDouble("cdiAnnual"),
                poupancaMonthly = optNullableDouble("poupancaMonthly"),
                ipca12mAnnual = optNullableDouble("ipca12mAnnual"),
                selicDate = obj.optString("selicDate", ""),
                cdiDate = obj.optString("cdiDate", ""),
                poupancaDate = obj.optString("poupancaDate", ""),
                ipcaDate = obj.optString("ipcaDate", ""),
                referenceDate = obj.optString("referenceDate", ""),
                fetchedAtMillis = obj.getLong("fetchedAtMillis"),
                isFromCache = true
            )
        } catch (_: Exception) {
            null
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
                put("startYear", item.input.startDate.year)
                put("startMonth", item.input.startDate.month)
                put("investmentType", item.input.investmentType.name)
                put("cdiMultiplierPercent", item.input.cdiMultiplierPercent)
                put("ipcaRealSpreadPercent", item.input.ipcaRealSpreadPercent)
                put("custodyFeeAnnualPercent", item.input.custodyFeeAnnualPercent)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseScenarios(raw: String?): List<StoredScenario> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val fallbackStart = YearMonthValue.current()
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val typeName = obj.optString("investmentType", InvestmentType.PERSONALIZADO.name)
                    val type = InvestmentType.entries.firstOrNull { it.name == typeName }
                        ?: InvestmentType.PERSONALIZADO
                    val startYear = obj.optInt("startYear", fallbackStart.year)
                    val startMonth = obj.optInt("startMonth", fallbackStart.month).coerceIn(1, 12)
                    add(
                        StoredScenario(
                            id = obj.getLong("id"),
                            label = obj.getString("label"),
                            input = SimulationInput(
                                initialCapital = obj.getDouble("initialCapital"),
                                monthlyContribution = obj.getDouble("monthlyContribution"),
                                annualRatePercent = obj.getDouble("annualRatePercent"),
                                months = obj.getInt("months"),
                                startDate = YearMonthValue(startYear, startMonth),
                                investmentType = type,
                                cdiMultiplierPercent = obj.optDouble("cdiMultiplierPercent", 100.0),
                                ipcaRealSpreadPercent = obj.optDouble("ipcaRealSpreadPercent", 6.0),
                                custodyFeeAnnualPercent = obj.optDouble("custodyFeeAnnualPercent", 0.0)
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
