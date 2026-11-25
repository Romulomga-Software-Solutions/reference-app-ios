package com.romulomga.referenceapp.data.store

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.romulomga.referenceapp.data.banks.BankDao
import com.romulomga.referenceapp.data.banks.BankRecord
import com.romulomga.referenceapp.data.items.ItemDao
import com.romulomga.referenceapp.data.items.ItemRecord
import com.romulomga.referenceapp.data.sync.PendingChangeRecord
import com.romulomga.referenceapp.data.sync.SyncDao
import com.romulomga.referenceapp.data.sync.SyncStateRecord
import io.github.romulomga.corekit.database.KeepCorruptDatabaseFactory

/**
 * O banco, versionado desde o começo, com o esquema exportado em `app/schemas/` (a base do teste de migração que a
 * versão 2 trará). Antes da primeira publicação a versão atual muda no lugar; depois, mudança é versão nova com
 * migração, nunca edição de uma publicada. Os itens (offline), os bancos (meio a meio), o estado do sync de cada assunto e a fila de envio.
 */
@Database(
    entities = [ItemRecord::class, BankRecord::class, SyncStateRecord::class, PendingChangeRecord::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao

    abstract fun banks(): BankDao

    abstract fun sync(): SyncDao

    companion object {
        const val NAME = "reference-app.db"

        /**
         * O banco do aparelho. Com a fábrica do CoreKit, um arquivo que o SQLite acusa de corrompido fica onde está e a
         * abertura lança (o Android apagaria e abriria outro vazio): o app mostra a recuperação, nunca dados apagados.
         */
        fun open(context: Context): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, NAME)
            .openHelperFactory(KeepCorruptDatabaseFactory())
            .build()
    }
}
