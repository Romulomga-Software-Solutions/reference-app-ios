package com.romulomga.referenceapp.data.banks

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.romulomga.referenceapp.data.sync.SyncStateRecord
import com.romulomga.referenceapp.domain.banks.Bank
import kotlinx.coroutines.flow.Flow

/** Um banco como o último sync o deixou. O tipo do negócio é o `Bank` (`domain/banks/`). */
@Entity(tableName = "banks")
data class BankRecord(@PrimaryKey val ispb: String, val code: Int?, val name: String, val fullName: String) {
    fun toBank(): Bank = Bank(id = ispb, code = code, name = name, fullName = fullName)
}

@Dao
abstract class BankDao {
    @Query("SELECT * FROM banks")
    abstract fun observeAll(): Flow<List<BankRecord>>

    @Query("SELECT * FROM banks")
    abstract suspend fun all(): List<BankRecord>

    /**
     * Uma leitura e o estado do sync numa transação só: o cursor nunca anda sem os dados. Só o que mudou é escrito: uma
     * escrita na tabela acorda a tela de Bancos, e um sync sem novidade grava só o estado.
     */
    @Transaction
    open suspend fun apply(changed: List<BankRecord>, removed: Set<String>, state: SyncStateRecord) {
        if (removed.isNotEmpty()) delete(removed)

        if (changed.isNotEmpty()) upsert(changed)

        setState(state)
    }

    /** O fim da sessão (num app com conta): os bancos e o estado do sync saem juntos. */
    @Transaction
    open suspend fun reset(state: SyncStateRecord) {
        deleteAll()
        setState(state)
    }

    @Upsert
    protected abstract suspend fun upsert(records: List<BankRecord>)

    @Query("DELETE FROM banks WHERE ispb IN (:ids)")
    protected abstract suspend fun delete(ids: Set<String>)

    @Query("DELETE FROM banks")
    protected abstract suspend fun deleteAll()

    @Upsert
    protected abstract suspend fun setState(record: SyncStateRecord)
}
