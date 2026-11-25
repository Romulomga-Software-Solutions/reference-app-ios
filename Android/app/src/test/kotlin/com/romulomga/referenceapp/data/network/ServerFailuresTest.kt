package com.romulomga.referenceapp.data.network

import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.network.OfflineException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerFailuresTest {
    @Test
    fun aCancellationIsNoFailure() {
        assertNull(ServerFailures.map(CancellationException("left the screen")))
        assertNull(ServerFailures.map(IOException("Canceled")))
    }

    @Test
    fun noConnectionIsOffline() {
        assertEquals(ServerFailure.OFFLINE, ServerFailures.map(OfflineException()))
        assertEquals(ServerFailure.OFFLINE, ServerFailures.map(UnknownHostException("brasilapi.com.br")))
        assertEquals(ServerFailure.OFFLINE, ServerFailures.map(SocketTimeoutException()))
    }

    @Test
    fun anythingElseIsTheServer() {
        assertEquals(ServerFailure.SERVER, ServerFailures.map(ServerResponseException(500)))
        assertEquals(ServerFailure.SERVER, ServerFailures.map(IllegalStateException("bad json")))
    }
}
