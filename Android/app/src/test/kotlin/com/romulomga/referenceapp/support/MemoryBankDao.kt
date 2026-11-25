package com.romulomga.referenceapp.support

import com.romulomga.referenceapp.data.banks.BankDao
import com.romulomga.referenceapp.data.banks.BankRecord
import com.romulomga.referenceapp.data.sync.SyncStateRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Os bancos e o estado do sync em memória, para os testes da tela; o Room tem o teste dele (`BanksSyncTest`). */
class MemoryBankDao : BankDao() {
    private val records = MutableStateFlow<List<BankRecord>>(emptyList())

    val states = mutableMapOf<String, SyncStateRecord>()

    /** Quantas vezes a tabela dos bancos foi escrita: no Room, cada uma acorda quem a observa. */
    var rowWrites: Int = 0
        private set

    override fun observeAll(): Flow<List<BankRecord>> = records

    override suspend fun all(): List<BankRecord> = records.value

    override suspend fun upsert(records: List<BankRecord>) {
        rowWrites += 1

        val byId = this.records.value.associateBy { it.ispb }.toMutableMap()

        records.forEach { byId[it.ispb] = it }
        this.records.value = byId.values.toList()
    }

    override suspend fun delete(ids: Set<String>) {
        rowWrites += 1

        records.value = records.value.filterNot { it.ispb in ids }
    }

    override suspend fun deleteAll() {
        rowWrites += 1

        records.value = emptyList()
    }

    override suspend fun setState(record: SyncStateRecord) {
        states[record.subject] = record
    }
}
