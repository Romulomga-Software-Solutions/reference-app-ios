package com.romulomga.referenceapp.app

import android.content.Context
import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import com.romulomga.referenceapp.data.banks.BanksEngine
import com.romulomga.referenceapp.data.store.StoreLauncher
import com.romulomga.referenceapp.di.LaunchOptions
import com.romulomga.referenceapp.di.SampleData
import dagger.Lazy
import io.github.romulomga.corekit.analytics.AnalyticsSink
import io.github.romulomga.corekit.compose.navigation.NavigationDiagnostics
import io.github.romulomga.corekit.network.NetworkMonitor
import io.github.romulomga.corekit.sync.SyncWork
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A abertura do app, na ordem em que roda (a decisão 31 do iOS). No processo: o analytics primeiro (um crash na abertura
 * do banco tem de chegar ao Crashlytics) e as telas ligadas a ele, o sync em segundo plano agendado (a rodada espera
 * o banco) e o motor seguindo a rede depois que o banco abre. Na tela: o banco abre com as flags de debug lidas da
 * intent.
 */
class AppStartup @Inject constructor(
    private val analytics: AnalyticsSink,
    private val launcher: StoreLauncher,
    // Preguiçoso: o motor lê o estado do sync no banco ao nascer, e um banco que não abre não pode derrubar o processo.
    private val engine: Lazy<BanksEngine>,
    private val monitor: NetworkMonitor,
    private val options: LaunchOptions,
    private val sampleData: SampleData,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    /** O `Application.onCreate`. */
    fun start(context: Context) {
        // Monta o destino (e liga o Firebase e o Crashlytics) antes de qualquer outra coisa.
        analytics.addBreadcrumb("launch")

        // As telas chegam ao analytics pela navegação, pelo nome fixo de cada chave; nenhuma tela se relata.
        NavigationDiagnostics.observe { route -> analytics.screen(route) }

        SyncWork.enqueuePeriodic(context, BanksSyncWorker::class.java, BanksSyncWorker.NAME)

        // Os bancos sincronizam de novo toda vez que a rede volta; abrir e puxar a tela são da tela.
        scope.launch { if (launcher.ready()) engine.get().follow(monitor.isOnlineUpdates) }
    }

    /** A `MainActivity`, com as flags já lidas: só a primeira chamada abre o banco. */
    fun openStore() {
        launcher.open(
            forceDegraded = options.forceDegradedStore,
            delayMillis = if (options.slowStoreOpen) LaunchOptions.SLOW_STORE_OPEN_MILLIS else 0
        )

        if (options.seed) scope.launch { if (launcher.ready()) sampleData.seedIfEmpty() }
    }
}
