package com.example.data

import com.simulajuros.shared.BcbRatesParser
import com.simulajuros.shared.BcbRatesSnapshot
import com.simulajuros.shared.BcbSgsConfig
import com.simulajuros.shared.BcbSgsEntry as SharedBcbSgsEntry
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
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
    private val service: BcbSgsService = createService()
) : BcbRatesRepository {

    override suspend fun fetchLatestRates(): Result<BcbRatesSnapshot> {
        return try {
            val snapshot = supervisorScope {
                val selicDeferred = async { safeSeriesCall { service.getLatestEntries(SERIES_SELIC_META, 1) } }
                val cdiDeferred = async { safeSeriesCall { service.getLatestEntries(SERIES_CDI_ANUAL, 1) } }
                val poupancaDeferred = async { safeSeriesCall { service.getLatestEntries(SERIES_POUPANCA_NOVA, 1) } }
                val ipcaDeferred = async { safeSeriesCall { service.getLatestEntries(SERIES_IPCA_MENSAL, 12) } }

                BcbRatesParser.buildSnapshot(
                    selicList = selicDeferred.await()?.map { SharedBcbSgsEntry(it.data, it.valor) },
                    cdiList = cdiDeferred.await()?.map { SharedBcbSgsEntry(it.data, it.valor) },
                    poupancaList = poupancaDeferred.await()?.map { SharedBcbSgsEntry(it.data, it.valor) },
                    ipcaList = ipcaDeferred.await()?.map { SharedBcbSgsEntry(it.data, it.valor) },
                    fetchedAtMillis = System.currentTimeMillis()
                )
            }
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> safeSeriesCall(block: suspend () -> T): T? {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val SERIES_SELIC_META = BcbSgsConfig.SERIES_SELIC_META
        const val SERIES_CDI_ANUAL = BcbSgsConfig.SERIES_CDI_ANUAL
        const val SERIES_POUPANCA_NOVA = BcbSgsConfig.SERIES_POUPANCA_NOVA
        const val SERIES_IPCA_MENSAL = BcbSgsConfig.SERIES_IPCA_MENSAL

        private const val BASE_URL = BcbSgsConfig.BASE_URL

        fun createService(
            baseUrl: String = BASE_URL,
            timeoutSeconds: Long = BcbSgsConfig.DEFAULT_TIMEOUT_SECONDS
        ): BcbSgsService {
            val client = OkHttpClient.Builder()
                .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(req)
                }
                .build()

            // Uses KSP-generated Moshi adapters exclusively (zero reflection for R8 safety)
            val moshi = Moshi.Builder().build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(BcbSgsService::class.java)
        }

        fun createDefaultService(): BcbSgsService = createService()
    }
}
