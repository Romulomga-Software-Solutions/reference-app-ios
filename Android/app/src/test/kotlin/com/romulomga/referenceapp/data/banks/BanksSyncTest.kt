package com.romulomga.referenceapp.data.banks

import com.romulomga.referenceapp.data.network.BankDto
import com.romulomga.referenceapp.data.store.AppDatabase
import com.romulomga.referenceapp.data.sync.SyncOutbox
import com.romulomga.referenceapp.support.FakeBrasilApi
import com.romulomga.referenceapp.support.MemoryBankDao
import com.romulomga.referenceapp.support.MemorySyncDao
import com.romulomga.referenceapp.support.inMemoryDatabase
import io.github.romulomga.corekit.sync.PullBatch
import io.github.romulomga.corekit.sync.SyncState
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** O lado dos bancos no sync, sobre o Room: o que a leitura grava, o que apaga e o estado na mesma transação. */
@RunWith(RobolectricTestRunner::class)
class BanksSyncTest {
    private val database: AppDatabase = inMemoryDatabase()
    private val api = FakeBrasilApi()
    private val outbox = SyncOutbox(database.sync())
    private val sync = BanksSync(database.banks(), outbox, api)
    private val syncedAt = Instant.parse("2026-11-25T12:00:00Z")

    @After
    fun close() = database.close()

    @Test
    fun aPullIsTheWholeListWithoutTheBanksWithNoIspb() = runTest {
        api.banks = FakeBrasilApi.SAMPLE_BANKS + BankDto("", 999, "SEM ISPB")

        val batch = sync.pull(since = null)

        assertEquals(PullBatch.Shape.FULL_LIST, batch.shape)
        assertEquals(3, batch.records.size)
    }

    @Test
    fun aFullListRemovesWhatItDoesNotBringExceptWhatIsKept() = runTest {
        sync.apply(PullBatch(FakeBrasilApi.SAMPLE_BANKS, cursor = null, shape = PullBatch.Shape.FULL_LIST), emptySet(), SyncState())

        val onlyTheFirst = FakeBrasilApi.SAMPLE_BANKS.take(1)

        sync.apply(PullBatch(onlyTheFirst, cursor = null, shape = PullBatch.Shape.FULL_LIST), setOf("00038166"), SyncState(null, syncedAt))

        assertEquals(setOf("00000000", "00038166"), database.banks().all().map { it.ispb }.toSet())
        assertEquals(syncedAt, sync.state().syncedAt)
    }

    @Test
    fun aBankWithoutFullNameUsesItsName() = runTest {
        sync.apply(PullBatch(listOf(BankDto("1", 7, "BANCO X")), cursor = null, shape = PullBatch.Shape.FULL_LIST), emptySet(), SyncState())

        assertEquals("BANCO X", database.banks().all().single().fullName)
    }

    /** Uma escrita na tabela acorda a tela de Bancos: o sync sem novidade grava só o estado. */
    @Test
    fun aSyncWithNothingNewWritesOnlyTheState() = runTest {
        val banks = MemoryBankDao()
        val memory = BanksSync(banks, SyncOutbox(MemorySyncDao(banks)), api)
        val full = PullBatch(FakeBrasilApi.SAMPLE_BANKS, cursor = null, shape = PullBatch.Shape.FULL_LIST)

        memory.apply(full, emptySet(), SyncState())

        val writes = banks.rowWrites

        memory.apply(full, emptySet(), SyncState(null, syncedAt))

        assertEquals(writes, banks.rowWrites)
        assertEquals(syncedAt, memory.state().syncedAt)
    }

    @Test
    fun theEndOfTheSessionTakesTheBanksAndTheState() = runTest {
        sync.apply(
            PullBatch(FakeBrasilApi.SAMPLE_BANKS, cursor = "c", shape = PullBatch.Shape.FULL_LIST),
            emptySet(),
            SyncState("c", syncedAt)
        )

        sync.resetState()

        assertEquals(emptyList<Any>(), database.banks().all())
        assertEquals(SyncState(), sync.state())
    }
}
