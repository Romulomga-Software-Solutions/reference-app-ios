package com.romulomga.referenceapp.data.items

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.romulomga.referenceapp.domain.items.Item
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Um item como fica no disco. O tipo do negócio é o `Item` (`domain/items/`); só este pacote vê os dois. */
@Entity(tableName = "items")
data class ItemRecord(@PrimaryKey val id: String, val title: String, val note: String, val createdAtMillis: Long) {
    fun toItem(): Item = Item(id = id, title = title, note = note, createdAt = Instant.ofEpochMilli(createdAtMillis))
}

@Dao
interface ItemDao {
    /** O mais novo primeiro. O Room entrega de novo a cada gravação na tabela. */
    @Query("SELECT * FROM items ORDER BY createdAtMillis DESC, rowid DESC")
    fun observeAll(): Flow<List<ItemRecord>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun find(id: String): ItemRecord?

    @Insert
    suspend fun insert(record: ItemRecord)

    @Update
    suspend fun update(record: ItemRecord): Int

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: String): Int
}
