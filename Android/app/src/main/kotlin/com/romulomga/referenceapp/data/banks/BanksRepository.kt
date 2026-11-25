package com.romulomga.referenceapp.data.banks

import com.romulomga.referenceapp.core.coroutines.ApplicationScope
import com.romulomga.referenceapp.data.network.BankDto
import com.romulomga.referenceapp.domain.banks.Bank
import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.sync.SyncEngine
import io.github.romulomga.corekit.sync.SyncStatus
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Os bancos do banco e onde o sync está, num valor só: o que a tela lê. */
data class BanksSnapshot(val banks: List<Bank>, val status: SyncStatus<ServerFailure>)

/**
 * O que a tela de Bancos lê e pede: a lista do banco (a fonte da verdade, mesmo sem internet) e onde o sync está, num
 * fluxo só. A tela nunca vê o motor nem a rede.
 */
@Singleton
class BanksRepository @Inject constructor(
    private val dao: BankDao,
    private val engine: BanksEngine,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    /** O que [read] faz dos bancos e do sync agora, e de novo a cada gravação dos bancos e a cada mudança do sync. */
    fun <V> values(read: (BanksSnapshot) -> V): Flow<V> = combine(
        dao.observeAll().map { records -> records.map(BankRecord::toBank) },
        engine.status
    ) { banks, status -> read(BanksSnapshot(banks, status)) }.distinctUntilChanged()

    /** Abrir a tela: uma cópia de mais de um dia (ou nenhuma) é lida de novo. A rodada é do motor: sair não a corta. */
    fun syncIfStale() {
        scope.launch { engine.syncIfStale(MAX_AGE) }
    }

    /** Puxar para atualizar e "Tentar de novo"; a falha é para um aviso. */
    suspend fun refresh(): ServerFailure? = engine.sync()

    companion object {
        /** Quanto uma cópia pode ter antes de abrir a tela ler o servidor de novo. */
        val MAX_AGE = 24.hours
    }
}

/** O motor do sync dos bancos (um por processo, montado em `di/`). */
typealias BanksEngine = SyncEngine<BankDto, ServerFailure>
