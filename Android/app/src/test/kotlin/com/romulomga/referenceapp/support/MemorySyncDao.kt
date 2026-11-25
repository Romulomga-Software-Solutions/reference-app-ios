package com.romulomga.referenceapp.support

import com.romulomga.referenceapp.data.sync.PendingChangeRecord
import com.romulomga.referenceapp.data.sync.SyncDao
import com.romulomga.referenceapp.data.sync.SyncStateRecord

/** A fila e o estado do sync em memória, ligados ao [MemoryBankDao] (o estado é o mesmo mapa, como a mesma tabela). */
class MemorySyncDao(private val banks: MemoryBankDao) : SyncDao {
    private val changes = mutableListOf<PendingChangeRecord>()

    override suspend fun pending(subject: String): List<PendingChangeRecord> = changes.filter { it.subject == subject }

    override suspend fun count(id: String): Int = changes.count { it.id == id }

    override suspend fun queue(change: PendingChangeRecord) {
        changes += change
    }

    override suspend fun delete(id: String) {
        changes.removeAll { it.id == id }
    }

    override suspend fun reject(id: String, reason: String) = edit(id) { it.copy(rejection = reason) }

    override suspend fun recordAttempt(id: String) = edit(id) { it.copy(attempts = it.attempts + 1) }

    override suspend fun discard(entityIds: Set<String>, subject: String) {
        changes.removeAll { it.subject == subject && it.entityId in entityIds }
    }

    override suspend fun removeAll(subject: String) {
        changes.removeAll { it.subject == subject }
    }

    override suspend fun state(subject: String): SyncStateRecord? = banks.states[subject]

    override suspend fun setState(record: SyncStateRecord) {
        banks.states[record.subject] = record
    }

    private fun edit(id: String, change: (PendingChangeRecord) -> PendingChangeRecord) {
        val index = changes.indexOfFirst { it.id == id }

        if (index >= 0) changes[index] = change(changes[index])
    }
}
