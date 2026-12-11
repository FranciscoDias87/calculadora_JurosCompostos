package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class BcbSgsEntry(
    val data: String,
    val valor: String
)

data class BcbRatesSnapshot(
    val selicAnnual: Double,
    val cdiAnnual: Double,
    val poupancaMonthly: Double,
    val ipca12mAnnual: Double,
    val referenceDate: String,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false
)

interface BcbSgsService {
    @GET("dados/serie/bcdata.sgs.{seriesCode}/dados/ultimos/{count}?formato=json")
    suspend fun getLatestEntries(
        @Path("seriesCode") seriesCode: Int,
        @Path("count") count: Int
    ): List<BcbSgsEntry>
}

interface BcbRatesRepository {
    suspend fun fetchLatestRates(): Result<BcbRatesSnapshot>
}

class NetworkBcbRatesRepository(
    private val service: BcbSgsService = createDefaultService()
) : BcbRatesRepository {

    override suspend fun fetchLatestRates(): Result<BcbRatesSnapshot> = runCatching {
        coroutineScope {
            val selicDeferred = async { service.getLatestEntries(SERIES_SELIC_META, 1) }
            val cdiDeferred = async { service.getLatestEntries(SERIES_CDI_ANUAL, 1) }
            val poupancaDeferred = async { service.getLatestEntries(SERIES_POUPANCA_NOVA, 1) }
            val ipcaDeferred = async { service.getLatestEntries(SERIES_IPCA_MENSAL, 12) }

            val selicList = selicDeferred.await()
            val cdiList = cdiDeferred.await()
            val poupancaList = poupancaDeferred.await()
            val ipcaList = ipcaDeferred.await()

            val selicEntry = selicList.lastOrNull()
                ?: error("Série Selic (432) vazia no Banco Central")
            val cdiEntry = cdiList.lastOrNull()
                ?: error("Série CDI (4389) vazia no Banco Central")
            val poupancaEntry = poupancaList.lastOrNull()
                ?: error("Série Poupança (195) vazia no Banco Central")

            val selic = selicEntry.valor.replace(",", ".").toDouble()
            val cdi = cdiEntry.valor.replace(",", ".").toDouble()
            val poupancaMonthly = poupancaEntry.valor.replace(",", ".").toDouble()

            val ipca12m = if (ipcaList.isNotEmpty()) {
                var factor = 1.0
                ipcaList.forEach { entry ->
                    val monthlyPct = entry.valor.replace(",", ".").toDoubleOrNull() ?: 0.0
                    factor *= (1.0 + monthlyPct / 100.0)
                }
                (factor - 1.0) * 100.0
            } else {
                error("Série IPCA (433) vazia no Banco Central")
            }

            BcbRatesSnapshot(
                selicAnnual = selic,
                cdiAnnual = cdi,
                poupancaMonthly = poupancaMonthly,
                ipca12mAnnual = ipca12m,
                referenceDate = cdiEntry.data.ifBlank { selicEntry.data },
                fetchedAtMillis = System.currentTimeMillis(),
                isFromCache = false
            )
        }
    }

    companion object {
        const val SERIES_SELIC_META = 432
        const val SERIES_CDI_ANUAL = 4389
        const val SERIES_POUPANCA_NOVA = 195
        const val SERIES_IPCA_MENSAL = 433

        private const val BASE_URL = "https://api.bcb.gov.br/"

        fun createDefaultService(): BcbSgsService {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(req)
                }
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(BcbSgsService::class.java)
        }
    }
}
