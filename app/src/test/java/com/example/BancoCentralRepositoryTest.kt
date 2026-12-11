package com.example

import com.example.data.BcbSgsEntry
import com.example.data.BcbSgsService
import com.example.data.NetworkBcbRatesRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class BancoCentralRepositoryTest {

    @Test
    fun `ksp moshi adapter parses bcb json entries without reflection`() {
        val moshi = Moshi.Builder().build()
        val listType = Types.newParameterizedType(List::class.java, BcbSgsEntry::class.java)
        val adapter = moshi.adapter<List<BcbSgsEntry>>(listType)

        val rawJson = """
            [
              {"data":"10/12/2026","valor":"14.15"},
              {"data":"11/12/2026","valor":"0,65"}
            ]
        """.trimIndent()

        val parsed = adapter.fromJson(rawJson)
        assertEquals(2, parsed?.size)
        assertEquals("10/12/2026", parsed?.get(0)?.data)
        assertEquals("14.15", parsed?.get(0)?.valor)
        assertEquals("11/12/2026", parsed?.get(1)?.data)
        assertEquals("0,65", parsed?.get(1)?.valor)
    }

    @Test
    fun `network repository compounds 12m ipca and preserves individual series dates`() = runTest {
        val fakeService = object : BcbSgsService {
            override suspend fun getLatestEntries(seriesCode: Int, count: Int): List<BcbSgsEntry> {
                return when (seriesCode) {
                    NetworkBcbRatesRepository.SERIES_SELIC_META ->
                        listOf(BcbSgsEntry("09/12/2026", "14.25"))
                    NetworkBcbRatesRepository.SERIES_CDI_ANUAL ->
                        listOf(BcbSgsEntry("11/12/2026", "14.15"))
                    NetworkBcbRatesRepository.SERIES_POUPANCA_NOVA ->
                        listOf(BcbSgsEntry("01/12/2026", "0.65"))
                    NetworkBcbRatesRepository.SERIES_IPCA_MENSAL ->
                        List(12) { idx -> BcbSgsEntry("01/${(idx + 1).toString().padStart(2, '0')}/2026", "0.40") }
                    else -> emptyList()
                }
            }
        }

        val repo = NetworkBcbRatesRepository(fakeService)
        val result = repo.fetchLatestRates()
        assertTrue(result.isSuccess)

        val snapshot = result.getOrThrow()
        assertEquals(14.25, snapshot.selicAnnual!!, 1e-6)
        assertEquals(14.15, snapshot.cdiAnnual!!, 1e-6)
        assertEquals(0.65, snapshot.poupancaMonthly!!, 1e-6)

        val expectedIpca12m = (1.004.pow(12) - 1.0) * 100.0
        assertEquals(expectedIpca12m, snapshot.ipca12mAnnual!!, 1e-6)
        assertEquals("09/12/2026", snapshot.selicDate)
        assertEquals("11/12/2026", snapshot.cdiDate)
        assertEquals("01/12/2026", snapshot.poupancaDate)
        assertEquals("01/12/2026", snapshot.ipcaDate)
        assertEquals("11/12/2026", snapshot.referenceDate)
        assertFalse(snapshot.isFromCache)
    }

    @Test
    fun `network repository tolerates partial series failure via supervisorScope`() = runTest {
        val partialService = object : BcbSgsService {
            override suspend fun getLatestEntries(seriesCode: Int, count: Int): List<BcbSgsEntry> {
                return when (seriesCode) {
                    NetworkBcbRatesRepository.SERIES_SELIC_META ->
                        listOf(BcbSgsEntry("10/12/2026", "14.25"))
                    NetworkBcbRatesRepository.SERIES_CDI_ANUAL ->
                        listOf(BcbSgsEntry("10/12/2026", "14.15"))
                    NetworkBcbRatesRepository.SERIES_POUPANCA_NOVA ->
                        throw RuntimeException("Timeout poupanca")
                    NetworkBcbRatesRepository.SERIES_IPCA_MENSAL ->
                        throw RuntimeException("HTTP 503 IPCA")
                    else -> emptyList()
                }
            }
        }

        val repo = NetworkBcbRatesRepository(partialService)
        val result = repo.fetchLatestRates()
        assertTrue(result.isSuccess)

        val snapshot = result.getOrThrow()
        assertEquals(14.25, snapshot.selicAnnual!!, 1e-6)
        assertEquals(14.15, snapshot.cdiAnnual!!, 1e-6)
        assertNull(snapshot.poupancaMonthly)
        assertNull(snapshot.ipca12mAnnual)
    }

    @Test
    fun `network repository returns failure when all series fail`() = runTest {
        val failingService = object : BcbSgsService {
            override suspend fun getLatestEntries(seriesCode: Int, count: Int): List<BcbSgsEntry> {
                throw RuntimeException("No network")
            }
        }

        val repo = NetworkBcbRatesRepository(failingService)
        val result = repo.fetchLatestRates()
        assertTrue(result.isFailure)
    }
}
