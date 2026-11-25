package com.romulomga.referenceapp.support

import android.database.sqlite.SQLiteException
import com.romulomga.referenceapp.data.items.ItemDao
import com.romulomga.referenceapp.data.items.ItemRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Os itens em memória, com a mesma ordem do Room, uma gravação que pode falhar ([failsWrites], como o disco cheio) e o
 * portão para segurar uma gravação no ar. As consultas de verdade têm o teste delas sobre o Room (`ItemsRepositoryTest`).
 */
class MemoryItemDao : ItemDao {
    private val records = MutableStateFlow<List<ItemRecord>>(emptyList())

    val gate = Gate()

    var failsWrites: Boolean = false

    var writes: Int = 0
        private set

    override fun observeAll(): Flow<List<ItemRecord>> = records.map { list -> list.sortedByDescending { it.createdAtMillis } }

    override suspend fun find(id: String): ItemRecord? = records.value.firstOrNull { it.id == id }

    override suspend fun insert(record: ItemRecord) = write { records.value += record }

    override suspend fun update(record: ItemRecord): Int {
        var updated = 0

        write {
            updated = if (records.value.any { it.id == record.id }) 1 else 0
            records.value = records.value.map { if (it.id == record.id) record else it }
        }

        return updated
    }

    override suspend fun delete(id: String): Int {
        var deleted = 0

        write {
            deleted = records.value.count { it.id == id }
            records.value = records.value.filterNot { it.id == id }
        }

        return deleted
    }

    private suspend fun write(change: () -> Unit) {
        writes += 1
        gate.pass()

        if (failsWrites) throw SQLiteException("disk I/O error")

        change()
    }
}
