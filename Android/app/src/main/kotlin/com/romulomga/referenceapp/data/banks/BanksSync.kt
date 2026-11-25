package com.romulomga.referenceapp.data.banks

import com.romulomga.referenceapp.data.network.BankDto
import com.romulomga.referenceapp.data.network.BrasilApi
import com.romulomga.referenceapp.data.sync.SyncOutbox
import com.romulomga.referenceapp.data.sync.toRecord
import io.github.romulomga.corekit.sync.PullBatch
import io.github.romulomga.corekit.sync.SyncState
import io.github.romulomga.corekit.sync.SyncSubject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * O lado dos bancos no sync (o jeito meio a meio): a lista mora no banco, então funciona sem conexão e sobrevive a
 * fechar o app, e o servidor a alimenta. As regras são do `SyncEngine` do CoreKit; este arquivo diz de onde os dados
 * vêm e como são gravados.
 *
 * Os bancos só leem: toda leitura é a lista inteira (`FULL_LIST`, sem cursor). Um assunto que o usuário grava também
 * implementaria `push` (o padrão recusa), e as escritas dele poriam a mudança na fila na mesma transação do registro.
 */
@Singleton
class BanksSync @Inject constructor(private val dao: BankDao, private val outbox: SyncOutbox, private val api: BrasilApi) :
    SyncSubject<BankDto> {
    override val name: String = SUBJECT

    override suspend fun state(): SyncState = outbox.state(name)

    override suspend fun pull(since: String?): PullBatch<BankDto> =
        PullBatch(records = api.banks().filter { it.ispb.isNotEmpty() }, cursor = null, shape = PullBatch.Shape.FULL_LIST)

    override suspend fun apply(batch: PullBatch<BankDto>, keeping: Set<String>, state: SyncState) {
        val stored = dao.all().associateBy { it.ispb }
        val arrived = batch.records.map { it.ispb }.toSet()

        val removed = stored.keys.filter { ispb ->
            ispb in batch.removed || (batch.shape == PullBatch.Shape.FULL_LIST && ispb !in arrived && ispb !in keeping)
        }.toSet()

        val changed = batch.records.map { it.toRecord() }.filter { stored[it.ispb] != it }

        dao.apply(changed, removed, state.toRecord(name))
    }

    override suspend fun resetState() {
        dao.reset(SyncState().toRecord(name))
    }

    companion object {
        const val SUBJECT = "banks"
    }
}

private fun BankDto.toRecord(): BankRecord = BankRecord(ispb = ispb, code = code, name = name, fullName = fullName ?: name)
