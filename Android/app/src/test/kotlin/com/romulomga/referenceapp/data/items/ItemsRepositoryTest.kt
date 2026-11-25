package com.romulomga.referenceapp.data.items

import com.romulomga.referenceapp.data.store.AppDatabase
import com.romulomga.referenceapp.support.MemoryItemDao
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.inMemoryDatabase
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** As escritas e a conversão sobre o Room de verdade; a falha de gravação sobre o dublê (o Room em memória não falha). */
@RunWith(RobolectricTestRunner::class)
class ItemsRepositoryTest {
    private val database: AppDatabase = inMemoryDatabase()
    private val analytics = RecordingAnalyticsSink()
    private val clock = TestClock()
    private val repository = ItemsRepository(database.items(), analytics, clock)

    @After
    fun close() = database.close()

    @Test
    fun createNormalizesAndLogsAfterTheSave() = runTest {
        val item = repository.create("  Compras  ", "  leite \n")

        assertEquals("Compras", item?.title)
        assertEquals("leite", item?.note)
        assertEquals(listOf(item), repository.items.first())
        assertEquals(listOf("item_created"), analytics.eventNames)
        assertEquals(true, analytics.events.single().parameters["has_note"])
    }

    @Test
    fun aRefusedTitleSavesNothing() = runTest {
        assertNull(repository.create("   ", "nota"))
        assertEquals(emptyList<Any>(), repository.items.first())
        assertEquals(emptyList<String>(), analytics.eventNames)
    }

    @Test
    fun theNewestComesFirst() = runTest {
        repository.create("Primeiro", "")
        clock.now = clock.now.plusSeconds(60)
        repository.create("Segundo", "")

        assertEquals(listOf("Segundo", "Primeiro"), repository.items.first().map { it.title })
    }

    @Test
    fun updateAndDeleteSayWhetherTheyWorked() = runTest {
        val item = checkNotNull(repository.create("Antes", ""))

        assertTrue(repository.update(item.copy(title = " Depois ")))
        assertEquals("Depois", repository.item(item.id)?.title)

        assertTrue(repository.delete(item.id))
        assertFalse(repository.delete(item.id))
        assertFalse(repository.update(item))
    }

    @Test
    fun theRecordConvertsBothWays() {
        val record = ItemRecord("id", "Título", "nota", 1_700_000_000_000)

        assertEquals(Instant.ofEpochMilli(1_700_000_000_000), record.toItem().createdAt)
        assertEquals("Título", record.toItem().title)
    }

    @Test
    fun aFailedSaveRecordsTheErrorAndSendsNoEvent() = runTest {
        val dao = MemoryItemDao().apply { failsWrites = true }
        val failing = ItemsRepository(dao, analytics, clock)

        assertNull(failing.create("Compras", ""))
        assertEquals(emptyList<String>(), analytics.eventNames)
        assertEquals(listOf("save"), analytics.errors.map { it.context })
    }
}
