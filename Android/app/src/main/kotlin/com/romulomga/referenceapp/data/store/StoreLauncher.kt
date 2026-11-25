package com.romulomga.referenceapp.data.store

import android.database.SQLException
import android.util.Log
import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import io.github.romulomga.corekit.AppDispatchers
import io.github.romulomga.corekit.analytics.AnalyticsSink
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Onde a abertura está: abrindo o banco, com ele aberto, ou só a tela de recuperação. */
sealed interface StoreLaunch {
    data object Opening : StoreLaunch

    data object Ready : StoreLaunch

    data object Degraded : StoreLaunch
}

/**
 * A abertura do banco (a decisão 31 do iOS): uma vez por processo e fora da thread principal, então uma migração lenta
 * mostra "Preparando seus dados…" em vez de uma abertura que o sistema mata. Banco que não abre vira [StoreLaunch.Degraded]
 * e nunca é apagado, trocado nem recriado: nada de banco em memória no lugar.
 */
@Singleton
class StoreLauncher @Inject constructor(
    private val database: AppDatabase,
    private val analytics: AnalyticsSink,
    private val dispatchers: AppDispatchers,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    private val launch = MutableStateFlow<StoreLaunch>(StoreLaunch.Opening)

    val state: StateFlow<StoreLaunch> = launch.asStateFlow()

    private var started = false

    /** Só a primeira chamada abre (a tela, ou o Worker que acordou o processo). [delayMillis] é o `--slow-store-open`. */
    fun open(forceDegraded: Boolean = false, delayMillis: Long = 0) {
        if (started) return

        started = true

        scope.launch {
            if (delayMillis > 0) delay(delayMillis)

            launch.value = if (!forceDegraded && opens()) StoreLaunch.Ready else StoreLaunch.Degraded
        }
    }

    /** O banco aberto (`true`) ou a recuperação (`false`); enquanto abre, espera. */
    suspend fun ready(): Boolean = state.first { it != StoreLaunch.Opening } == StoreLaunch.Ready

    private suspend fun opens(): Boolean = withContext(dispatchers.io) {
        try {
            database.openHelper.writableDatabase.query("SELECT 1").close()

            true
        } catch (error: SQLException) {
            failed(error)
        } catch (error: IllegalStateException) {
            // Migração que falta ou esquema que não bate: o Room lança isto ao abrir.
            failed(error)
        }
    }

    private fun failed(error: Exception): Boolean {
        Log.e("ReferenceApp.persistence", "database did not open", error)
        analytics.recordError(error, "database did not open")

        return false
    }
}

/**
 * O "Verificar de novo" da recuperação: olha a pasta e o arquivo, nunca reabre (o Room já tem o banco deste processo).
 * O app só volta ao normal ao ser aberto de novo.
 */
class StoreFiles(private val file: File) {
    fun isReachable(): Boolean {
        val folder = file.parentFile ?: return false

        return folder.isDirectory && (!file.exists() || file.canRead())
    }
}
