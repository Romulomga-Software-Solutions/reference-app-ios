package com.romulomga.referenceapp.data.network

import java.io.IOException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** O caminho de cada pedido e a decodificação, contra um servidor local (nada sai para a internet). */
class HttpBrasilApiTest {
    private val server = MockWebServer()
    private lateinit var api: HttpBrasilApi

    @Before
    fun start() {
        server.start()
        api = HttpBrasilApi(OkHttpClient(), server.url("/api/"))
    }

    @After
    fun stop() = server.close()

    @Test
    fun holidaysAskForTheYear() = runTest {
        server.enqueue(MockResponse.Builder().body("""[{"date":"2026-04-21","name":"Tiradentes","type":"national","extra":1}]""").build())

        assertEquals(listOf(HolidayDto("2026-04-21", "Tiradentes", "national")), api.holidays(2026))
        assertEquals("/api/feriados/v1/2026", server.takeRequest().url.encodedPath)
    }

    @Test
    fun banksAcceptAMissingCodeAndFullName() = runTest {
        server.enqueue(MockResponse.Builder().body("""[{"ispb":"00038166","name":"BCO CENTRAL DO BRASIL","code":null}]""").build())

        assertEquals(listOf(BankDto("00038166", null, "BCO CENTRAL DO BRASIL", null)), api.banks())
        assertEquals("/api/banks/v1", server.takeRequest().url.encodedPath)
    }

    @Test
    fun anErrorStatusIsTheServers() = runTest {
        server.enqueue(MockResponse.Builder().code(503).build())

        try {
            api.banks()
            fail("expected the server's failure")
        } catch (error: ServerResponseException) {
            assertEquals(503, error.code)
        }
    }

    /** A conexão cai no meio do corpo: a busca termina com a falha, nunca fica pendurada. */
    @Test
    fun aBodyCutInTheMiddleFails() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body("[" + "{\"ispb\":\"1\",\"name\":\"X\"},".repeat(2_000) + "]")
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()
        )

        try {
            api.banks()
            fail("expected the cut body to fail")
        } catch (error: IOException) {
            assertNotNull(error)
        }
    }
}
