package com.romulomga.referenceapp.data.sync

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/** Onde o sync de um assunto está (`SyncState`), gravado junto dos dados que a leitura trouxe. */
@Entity(tableName = "sync_state")
data class SyncStateRecord(@PrimaryKey val subject: String, val cursor: String?, val syncedAtMillis: Long?)

/** Uma mudança esperando para ir (`PendingChange`), gravada junto do registro que ela muda. */
@Entity(tableName = "pending_changes")
data class PendingChangeRecord(
    @PrimaryKey val id: String,
    val subject: String,
    val entityId: String,
    val kind: String,
    val payload: String,
    val createdAtMillis: Long,
    val attempts: Int = 0,
    val rejection: String? = null
)

@Dao
interface SyncDao {
    /** Da mais antiga para a mais nova; duas no mesmo milissegundo saem na ordem em que entraram. */
    @Query("SELECT * FROM pending_changes WHERE subject = :subject ORDER BY createdAtMillis, rowid")
    suspend fun pending(subject: String): List<PendingChangeRecord>

    @Query("SELECT COUNT(*) FROM pending_changes WHERE id = :id")
    suspend fun count(id: String): Int

    @Insert
    suspend fun queue(change: PendingChangeRecord)

    @Query("DELETE FROM pending_changes WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE pending_changes SET rejection = :reason WHERE id = :id")
    suspend fun reject(id: String, reason: String)

    @Query("UPDATE pending_changes SET attempts = attempts + 1 WHERE id = :id")
    suspend fun recordAttempt(id: String)

    @Query("DELETE FROM pending_changes WHERE subject = :subject AND entityId IN (:entityIds)")
    suspend fun discard(entityIds: Set<String>, subject: String)

    @Query("DELETE FROM pending_changes WHERE subject = :subject")
    suspend fun removeAll(subject: String)

    @Query("SELECT * FROM sync_state WHERE subject = :subject")
    suspend fun state(subject: String): SyncStateRecord?

    @Upsert
    suspend fun setState(record: SyncStateRecord)
}
