package com.romulomga.referenceapp.data.sync

import io.github.romulomga.corekit.sync.Outbox
import io.github.romulomga.corekit.sync.PendingChange
import io.github.romulomga.corekit.sync.SyncState
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A fila de envio e onde o sync de cada assunto está, no banco do app: o `SyncEngine` do CoreKit roda as regras, e as
 * tabelas são do app (`PendingChangeRecord`, `SyncStateRecord`), então uma versão do CoreKit nunca mexe na migração
 * deste banco. Um assunto que envia insere a mudança com [queue] na mesma transação do registro que ela muda e depois
 * chama o `pushPending()` do motor.
 */
@Singleton
class SyncOutbox @Inject constructor(private val dao: SyncDao) : Outbox {
    override suspend fun pending(subject: String): List<PendingChange> = dao.pending(subject).map(PendingChangeRecord::toChange)

    override suspend fun confirm(id: String) = dao.delete(id)

    override suspend fun reject(id: String, reason: String) = dao.reject(id, reason)

    override suspend fun recordAttempt(id: String) = dao.recordAttempt(id)

    override suspend fun discard(entityIds: Set<String>, subject: String) = dao.discard(entityIds, subject)

    override suspend fun removeAll(subject: String) = dao.removeAll(subject)

    /** A mudança na fila. Quem grava o registro chama isto dentro da mesma transação (`withTransaction`). */
    suspend fun queue(change: PendingChange) {
        dao.queue(
            PendingChangeRecord(
                id = change.id,
                subject = change.subject,
                entityId = change.entityId,
                kind = change.kind.name,
                payload = change.payload,
                createdAtMillis = change.createdAt.toEpochMilli(),
                attempts = change.attempts,
                rejection = change.rejection
            )
        )
    }

    suspend fun state(subject: String): SyncState {
        val record = dao.state(subject) ?: return SyncState()

        return SyncState(cursor = record.cursor, syncedAt = record.syncedAtMillis?.let(Instant::ofEpochMilli))
    }
}

/** O estado como linha da tabela, para quem grava junto dos dados. */
fun SyncState.toRecord(subject: String): SyncStateRecord = SyncStateRecord(subject, cursor, syncedAt?.toEpochMilli())

/**
 * Um tipo que esta versão não conhece (gravado por uma mais nova) nunca é adivinhado: mandar uma remoção como upsert
 * traria o registro de volta. Ele vai ao motor como recusado, o que segura as mudanças seguintes do registro e aparece
 * no `rejectedCount`; a linha fica na fila, intocada, para a versão que a conhece.
 */
fun PendingChangeRecord.toChange(): PendingChange {
    val known = PendingChange.Kind.entries.firstOrNull { it.name == kind }

    return PendingChange(
        id = id,
        subject = subject,
        entityId = entityId,
        kind = known ?: PendingChange.Kind.UPSERT,
        payload = payload,
        createdAt = Instant.ofEpochMilli(createdAtMillis),
        attempts = attempts,
        rejection = if (known == null) rejection ?: "unknown kind: $kind" else rejection
    )
}
