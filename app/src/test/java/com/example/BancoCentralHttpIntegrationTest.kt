package com.example

import com.example.data.NetworkBcbRatesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow

/**
 * Integration test driving real OkHttpClient + Retrofit + KSP MoshiConverterFactory
 * against a real local TCP HTTP server socket without requiring external network access.
 */
class BancoCentralHttpIntegrationTest {

    private class LocalHttpServer(
        private val handler: (path: String) -> HttpStubResponse
    ) : AutoCloseable {
        private val serverSocket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        private val running = AtomicBoolean(true)
        private val executor = Executors.newCachedThreadPool()

        val baseUrl: String
            get() = "http://127.0.0.1:${serverSocket.localPort}/"

        init {
            executor.submit {
                while (running.get()) {
                    try {
                        val client = serverSocket.accept()
                        executor.submit { handleClient(client) }
                    } catch (_: Exception) {
                        if (!running.get()) break
                    }
                }
            }
        }

        private fun handleClient(socket: Socket) {
            socket.use { s ->
                val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                val requestLine = reader.readLine() ?: return
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                val path = requestLine.split(" ").getOrElse(1) { "/" }
                val stub = handler(path)
                if (stub.delayMillis > 0L) {
                    Thread.sleep(stub.delayMillis)
                }
                val bodyBytes = stub.body.toByteArray(Charsets.UTF_8)
                val statusText = when (stub.code) {
                    200 -> "OK"
                    500 -> "Internal Server Error"
                    503 -> "Service Unavailable"
                    else -> "Error"
                }
                val header = buildString {
                    append("HTTP/1.1 ${stub.code} $statusText\r\n")
                    append("Content-Type: application/json; charset=utf-8\r\n")
                    append("Content-Length: ${bodyBytes.size}\r\n")
                    append("Connection: close\r\n")
                    append("\r\n")
                }.toByteArray(Charsets.UTF_8)

                val out = s.getOutputStream()
                out.write(header)
                out.write(bodyBytes)
                out.flush()
            }
        }

        override fun close() {
            running.set(false)
            runCatching { serverSocket.close() }
            executor.shutdownNow()
        }
    }

    private data class HttpStubResponse(
        val code: Int = 200,
        val body: String = "[]",
        val delayMillis: Long = 0L
    )

    @Test
    fun `parses real BCB HTTP responses with comma and dot decimals`() = runTest {
        LocalHttpServer { path ->
            when {
                path.contains("bcdata.sgs.432") ->
                    HttpStubResponse(body = """[{"data":"10/12/2026","valor":"14,25"}]""")
                path.contains("bcdata.sgs.4389") ->
                    HttpStubResponse(body = """[{"data":"11/12/2026","valor":"14.15"}]""")
                path.contains("bcdata.sgs.195") ->
                    HttpStubResponse(body = """[{"data":"01/12/2026","valor":"0,65"}]""")
                path.contains("bcdata.sgs.433") -> {
                    val entries = (1..12).joinToString(",") { m ->
                        """{"data":"01/${m.toString().padStart(2, '0')}/2026","valor":"0.40"}"""
                    }
                    HttpStubResponse(body = "[$entries]")
                }
                else -> HttpStubResponse(code = 404, body = "[]")
            }
        }.use { server ->
            val service = NetworkBcbRatesRepository.createService(
                baseUrl = server.baseUrl,
                timeoutSeconds = 3L
            )
            val repo = NetworkBcbRatesRepository(service)
            val result = repo.fetchLatestRates()
            assertTrue(result.isSuccess)

            val snapshot = result.getOrThrow()
            assertEquals(14.25, snapshot.selicAnnual!!, 1e-6)
            assertEquals(14.15, snapshot.cdiAnnual!!, 1e-6)
            assertEquals(0.65, snapshot.poupancaMonthly!!, 1e-6)
            assertEquals((1.004.pow(12) - 1.0) * 100.0, snapshot.ipca12mAnnual!!, 1e-6)
            assertEquals("11/12/2026", snapshot.referenceDate)
        }
    }

    @Test
    fun `isolates HTTP 500 timeout and empty arrays without cascading failure`() = runTest {
        LocalHttpServer { path ->
            when {
                // Selic valid
                path.contains("bcdata.sgs.432") ->
                    HttpStubResponse(body = """[{"data":"10/12/2026","valor":"14.25"}]""")
                // CDI valid
                path.contains("bcdata.sgs.4389") ->
                    HttpStubResponse(body = """[{"data":"11/12/2026","valor":"14.15"}]""")
                // Poupanca returns empty JSON array
                path.contains("bcdata.sgs.195") ->
                    HttpStubResponse(body = "[]")
                // IPCA times out (> 1s OkHttp read timeout)
                path.contains("bcdata.sgs.433") ->
                    HttpStubResponse(body = "[]", delayMillis = 2_000L)
                else -> HttpStubResponse(code = 500, body = "{}")
            }
        }.use { server ->
            val service = NetworkBcbRatesRepository.createService(
                baseUrl = server.baseUrl,
                timeoutSeconds = 1L
            )
            val repo = NetworkBcbRatesRepository(service)
            val result = repo.fetchLatestRates()
            assertTrue(result.isSuccess)

            val snapshot = result.getOrThrow()
            assertEquals(14.25, snapshot.selicAnnual!!, 1e-6)
            assertEquals(14.15, snapshot.cdiAnnual!!, 1e-6)
            assertNull(snapshot.poupancaMonthly)
            assertNull(snapshot.ipca12mAnnual)
        }
    }

    @Test
    fun `returns failure when all BCB endpoints return HTTP 500 or empty`() = runTest {
        LocalHttpServer { path ->
            if (path.contains("bcdata.sgs.432")) {
                HttpStubResponse(code = 500, body = """{"error":"unavailable"}""")
            } else {
                HttpStubResponse(code = 200, body = "[]")
            }
        }.use { server ->
            val service = NetworkBcbRatesRepository.createService(
                baseUrl = server.baseUrl,
                timeoutSeconds = 2L
            )
            val repo = NetworkBcbRatesRepository(service)
            val result = repo.fetchLatestRates()
            assertTrue(result.isFailure)
        }
    }
}
