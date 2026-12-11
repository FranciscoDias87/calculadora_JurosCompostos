package com.simulajuros.shared

data class BcbSgsEntry(
    val data: String,
    val valor: String
)

data class BcbRatesSnapshot(
    val selicAnnual: Double?,
    val cdiAnnual: Double?,
    val poupancaMonthly: Double?,
    val ipca12mAnnual: Double?,
    val selicDate: String = "",
    val cdiDate: String = "",
    val poupancaDate: String = "",
    val ipcaDate: String = "",
    val referenceDate: String,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false
)

object BcbSgsConfig {
    const val BASE_URL = "https://api.bcb.gov.br/"
    const val SERIES_SELIC_META = 432
    const val SERIES_CDI_ANUAL = 4389
    const val SERIES_POUPANCA_NOVA = 195
    const val SERIES_IPCA_MENSAL = 433
    const val DEFAULT_TIMEOUT_SECONDS = 12L

    fun seriesUrl(seriesCode: Int, count: Int, baseUrl: String = BASE_URL): String {
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return "${normalizedBase}dados/serie/bcdata.sgs.$seriesCode/dados/ultimos/$count?formato=json"
    }
}

object BcbRatesParser {

    fun parseDecimalValue(raw: String?): Double? {
        return raw?.trim()?.replace(",", ".")?.toDoubleOrNull()
    }

    fun parseIpca12m(ipcaList: List<BcbSgsEntry>): Double? {
        if (ipcaList.isEmpty()) return null
        var factor = 1.0
        var hasValid = false
        for (entry in ipcaList) {
            val monthlyPct = parseDecimalValue(entry.valor)
            if (monthlyPct != null) {
                factor *= (1.0 + monthlyPct / 100.0)
                hasValid = true
            }
        }
        return if (hasValid) (factor - 1.0) * 100.0 else null
    }

    fun buildSnapshot(
        selicList: List<BcbSgsEntry>?,
        cdiList: List<BcbSgsEntry>?,
        poupancaList: List<BcbSgsEntry>?,
        ipcaList: List<BcbSgsEntry>?,
        fetchedAtMillis: Long
    ): BcbRatesSnapshot {
        val selicEntry = selicList?.lastOrNull()
        val cdiEntry = cdiList?.lastOrNull()
        val poupancaEntry = poupancaList?.lastOrNull()
        val safeIpcaList = ipcaList.orEmpty()

        val selic = parseDecimalValue(selicEntry?.valor)
        val cdi = parseDecimalValue(cdiEntry?.valor)
        val poupancaMonthly = parseDecimalValue(poupancaEntry?.valor)
        val ipca12m = parseIpca12m(safeIpcaList)

        if (selic == null && cdi == null && poupancaMonthly == null && ipca12m == null) {
            throw IllegalStateException("Não foi possível obter séries do Banco Central no momento.")
        }

        val refDate = cdiEntry?.data?.takeIf { it.isNotBlank() }
            ?: selicEntry?.data?.takeIf { it.isNotBlank() }
            ?: poupancaEntry?.data?.takeIf { it.isNotBlank() }
            ?: safeIpcaList.lastOrNull()?.data.orEmpty()

        return BcbRatesSnapshot(
            selicAnnual = selic,
            cdiAnnual = cdi,
            poupancaMonthly = poupancaMonthly,
            ipca12mAnnual = ipca12m,
            selicDate = selicEntry?.data.orEmpty(),
            cdiDate = cdiEntry?.data.orEmpty(),
            poupancaDate = poupancaEntry?.data.orEmpty(),
            ipcaDate = safeIpcaList.lastOrNull()?.data.orEmpty(),
            referenceDate = refDate,
            fetchedAtMillis = fetchedAtMillis,
            isFromCache = false
        )
    }

    /**
     * Pure-Kotlin parser for Banco Central SGS JSON arrays (`[{"data":"09/12/2026","valor":"14.25"}]`)
     * so iOS (SwiftUI) and Android can reuse exact parsing logic with zero external JSON libraries.
     */
    fun parseSeriesJson(rawJson: String): List<BcbSgsEntry> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        val entries = mutableListOf<BcbSgsEntry>()
        var i = 1
        val n = trimmed.length

        fun skipWs() {
            while (i < n && trimmed[i].isWhitespace()) i++
        }

        fun readJsonString(): String? {
            if (i >= n || trimmed[i] != '"') return null
            i++
            val sb = StringBuilder()
            while (i < n) {
                val ch = trimmed[i]
                if (ch == '\\' && i + 1 < n) {
                    val esc = trimmed[i + 1]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                    i += 2
                } else if (ch == '"') {
                    i++
                    return sb.toString()
                } else {
                    sb.append(ch)
                    i++
                }
            }
            return null
        }

        fun readScalarValue(): String? {
            skipWs()
            if (i >= n) return null
            return if (trimmed[i] == '"') {
                readJsonString()
            } else {
                val start = i
                while (i < n && trimmed[i] != ',' && trimmed[i] != '}' && !trimmed[i].isWhitespace()) {
                    i++
                }
                val token = trimmed.substring(start, i)
                if (token == "null") null else token
            }
        }

        while (i < n) {
            skipWs()
            if (i >= n || trimmed[i] == ']') break
            if (trimmed[i] == ',') {
                i++
                continue
            }
            if (trimmed[i] != '{') {
                i++
                continue
            }
            i++ // consume '{'
            var dataField: String? = null
            var valorField: String? = null
            while (i < n) {
                skipWs()
                if (i >= n) break
                if (trimmed[i] == '}') {
                    i++
                    break
                }
                if (trimmed[i] == ',') {
                    i++
                    continue
                }
                val key = readJsonString() ?: break
                skipWs()
                if (i < n && trimmed[i] == ':') i++
                val value = readScalarValue()
                when (key) {
                    "data" -> dataField = value
                    "valor" -> valorField = value
                }
            }
            if (dataField != null && valorField != null) {
                entries.add(BcbSgsEntry(data = dataField, valor = valorField))
            }
        }
        return entries
    }
}
