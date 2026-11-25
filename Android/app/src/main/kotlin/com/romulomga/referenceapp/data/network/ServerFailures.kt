package com.romulomga.referenceapp.data.network

import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.network.OfflineException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException

/** Converte o erro da rede na falha que a tela vê. */
object ServerFailures {
    /**
     * O `mapError` dos repositórios e do motor de sync: `null` é cancelamento (a tela saiu, uma busca mais nova), que os
     * blocos do CoreKit nunca contam como falha. O "Canceled" do OkHttp também é: a chamada foi cancelada no ar.
     */
    fun map(error: Exception): ServerFailure? = when {
        error is CancellationException -> null

        error is IOException && error.message == CANCELED -> null

        // O tempo esgotado (`InterruptedIOException`) conta como sem conexão, como o `timedOut` do iOS.
        error is OfflineException || error is UnknownHostException || error is ConnectException ||
            error is NoRouteToHostException || error is InterruptedIOException -> ServerFailure.OFFLINE

        else -> ServerFailure.SERVER
    }

    private const val CANCELED = "Canceled"
}
