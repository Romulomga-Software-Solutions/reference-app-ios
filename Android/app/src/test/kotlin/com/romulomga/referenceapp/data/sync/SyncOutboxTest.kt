package com.romulomga.referenceapp.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.romulomga.referenceapp.data.store.AppDatabase
import io.github.romulomga.corekit.sync.PendingChange
import java.io.File
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A fila em disco: a ordem, cada resultado gravado, e o que estava na fila continua lá quando o banco reabre. */
@RunWith(RobolectricTestRunner::class)
class SyncOutboxTest {
    private val file = File.createTempFile("outbox", ".db").also { it.delete() }
    private var database = open()
    private val at = Instant.parse("2026-11-25T12:00:00Z")

    @After
    fun close() {
        database.close()
        file.delete()
    }

    @Test
    fun changesGoOldestFirst() = runTest {
        val outbox = SyncOutbox(database.sync())

        outbox.queue(change("b", at.plusSeconds(1)))
        outbox.queue(change("a", at))
        outbox.queue(change("c", at.plusSeconds(1)))

        assertEquals(listOf("a", "b", "c"), outbox.pending("items").map { it.id })
    }

    @Test
    fun eachOutcomeIsSaved() = runTest {
        val outbox = SyncOutbox(database.sync())

        listOf("a", "b", "c").forEach { outbox.queue(change(it, at)) }

        outbox.confirm("a")
        outbox.reject("b", "invalid")
        outbox.recordAttempt("c")

        val pending = outbox.pending("items").associateBy { it.id }

        assertEquals(setOf("b", "c"), pending.keys)
        assertEquals("invalid", pending.getValue("b").rejection)
        assertEquals(1, pending.getValue("c").attempts)
    }

    @Test
    fun theQueueOutlivesTheDatabaseClosing() = runTest {
        SyncOutbox(database.sync()).queue(change("a", at))

        database.close()
        database = open()

        assertEquals(listOf("a"), SyncOutbox(database.sync()).pending("items").map { it.id })
    }

    @Test
    fun aKindThisVersionDoesNotKnowGoesAsRefused() {
        val record = PendingChangeRecord("a", "items", "1", "MERGE", "{}", 0)

        assertEquals("unknown kind: MERGE", record.toChange().rejection)
        assertNull(record.copy(kind = "DELETE").toChange().rejection)
    }

    private fun open(): AppDatabase =
        Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, file.absolutePath).build()

    private fun change(id: String, createdAt: Instant) =
        PendingChange(id = id, subject = "items", entityId = "1", kind = PendingChange.Kind.UPSERT, payload = "{}", createdAt = createdAt)
}
