package com.romulomga.referenceapp.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.romulomga.referenceapp.di.WorkerEntryPoint
import dagger.hilt.android.EntryPointAccessors
import io.github.romulomga.corekit.sync.runAsWork
import kotlinx.coroutines.withContext

/**
 * O sync dos bancos em segundo plano, como extra (o app sincroniza ao abrir a tela, ao puxar e quando a rede volta). O
 * processo pode ter acordado só para isto: o Worker abre o banco (só a primeira abertura vale) e espera; banco que não
 * abriu termina a rodada como falha.
 */
class BanksSyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val graph = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        val launcher = graph.launcher()

        // O motor é chamado do main, como o escopo do app: ele não tem trava.
        return withContext(graph.dispatchers().main) {
            launcher.open()

            if (launcher.ready()) graph.banksEngine().runAsWork() else Result.failure()
        }
    }

    companion object {
        const val NAME = "banks-sync"
    }
}
