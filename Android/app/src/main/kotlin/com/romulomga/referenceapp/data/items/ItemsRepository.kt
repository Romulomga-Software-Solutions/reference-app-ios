package com.romulomga.referenceapp.data.items

import android.database.SQLException
import com.romulomga.referenceapp.core.analytics.AppEvent
import com.romulomga.referenceapp.core.analytics.log
import com.romulomga.referenceapp.domain.items.Item
import com.romulomga.referenceapp.domain.items.ItemTitle
import io.github.romulomga.corekit.analytics.AnalyticsSink
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Os itens (o jeito offline): o banco é a fonte da verdade e entrega modelos de negócio (`Item`). As telas seguem
 * [items]; as escritas recebem e devolvem `Item` e dizem se deu certo. Quem avisa a falha é a ViewModel que gravou.
 */
@Singleton
class ItemsRepository @Inject constructor(private val dao: ItemDao, private val analytics: AnalyticsSink, private val clock: Clock) {
    /** O mais novo primeiro, agora e de novo a cada gravação dos itens (nunca duas vezes o mesmo valor seguido). */
    val items: Flow<List<Item>> = dao.observeAll().map { records -> records.map(ItemRecord::toItem) }.distinctUntilChanged()

    suspend fun item(id: String): Item? = dao.find(id)?.toItem()

    /** Nulo para um título que a regra recusa ou uma gravação que falhou. O evento vai só depois de gravar. */
    suspend fun create(title: String, note: String): Item? {
        if (!ItemTitle.isValid(title)) return null

        val record = ItemRecord(
            id = UUID.randomUUID().toString(),
            title = ItemTitle.normalized(title),
            note = note.trim(),
            createdAtMillis = clock.millis()
        )

        if (!save { dao.insert(record) }) return null

        analytics.log(AppEvent.ItemCreated(hasNote = record.note.isNotEmpty()))

        return record.toItem()
    }

    /** Falso quando o item sumiu, o título foi recusado ou a gravação falhou. */
    suspend fun update(item: Item): Boolean {
        if (!ItemTitle.isValid(item.title)) return false

        val record = dao.find(item.id) ?: return false
        var updated = 0

        val saved = save { updated = dao.update(record.copy(title = ItemTitle.normalized(item.title), note = item.note.trim())) }

        return saved && updated == 1
    }

    /** Falso quando o item sumiu ou a gravação falhou. */
    suspend fun delete(id: String): Boolean {
        var deleted = 0

        val saved = save { deleted = dao.delete(id) }

        return saved && deleted == 1
    }

    /**
     * Uma gravação que falha não deixa nada pela metade (cada escrita do Room é uma transação) e registra o erro (o
     * CoreKit manda só a classe e a pilha). Dizer que falhou é da tela: devolve `false`.
     */
    private suspend fun save(write: suspend () -> Unit): Boolean = try {
        write()
        true
    } catch (error: SQLException) {
        analytics.recordError(error, "save")
        false
    }
}
