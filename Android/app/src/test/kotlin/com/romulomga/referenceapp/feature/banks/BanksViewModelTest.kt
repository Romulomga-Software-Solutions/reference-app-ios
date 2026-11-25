package com.romulomga.referenceapp.feature.banks

import com.romulomga.referenceapp.data.banks.BanksRepository
import com.romulomga.referenceapp.data.banks.BanksSync
import com.romulomga.referenceapp.data.network.ServerFailures
import com.romulomga.referenceapp.data.sync.SyncOutbox
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.server.ServerFailure
import com.romulomga.referenceapp.support.FakeBrasilApi
import com.romulomga.referenceapp.support.MemoryBankDao
import com.romulomga.referenceapp.support.MemorySyncDao
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.appScope
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.sync.SyncEngine
import io.github.romulomga.corekit.testing.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BanksViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeBrasilApi()
    private val clock = TestClock()
    private val banks = MemoryBankDao()
    private val outbox = SyncOutbox(MemorySyncDao(banks))

    private fun TestScope.repository(): BanksRepository {
        val scope = appScope()
        val engine = SyncEngine(scope, BanksSync(banks, outbox, api), outbox, ServerFailures::map, now = clock::instant)

        return BanksRepository(banks, engine, scope)
    }

    @Test
    fun theFirstOpeningWithoutConnectionAsksForIt() = runTest {
        api.offline = true

        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)

        assertEquals(BanksContent.NeedsConnection, viewModel.state.value.content)
    }

    @Test
    fun theListArrivesWithItsAge() = runTest {
        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)

        assertEquals(3, (viewModel.state.value.content as BanksContent.Banks).banks.size)
        assertEquals(BanksStatusLine.Updated(clock.now, clock.now), viewModel.state.value.statusLine)
    }

    @Test
    fun theSearchFiltersAndSaysWhenNothingMatches() = runTest {
        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)
        viewModel.search("caixa")

        assertEquals(listOf("00360305"), (viewModel.state.value.content as BanksContent.Banks).banks.map { it.id })

        viewModel.search("zzz")

        assertEquals(BanksContent.NoMatch, viewModel.state.value.content)
    }

    @Test
    fun aRefreshThatFailedKeepsTheCopyAndSaysSo() = runTest {
        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)
        api.offline = true
        viewModel.refresh()

        assertTrue(viewModel.state.value.content is BanksContent.Banks)
        assertEquals(Notices.refreshFailed(ServerFailure.OFFLINE), viewModel.state.value.notice)
        assertEquals(BanksStatusLine.Offline(LocalDate.of(2026, 11, 25)), viewModel.state.value.statusLine)
    }

    @Test
    fun twoPullsSyncOnce() = runTest {
        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)
        api.gate.hold()
        viewModel.refresh()
        viewModel.refresh()

        assertEquals(1, api.gate.waitingCount)

        api.gate.release()

        assertEquals(2, api.bankCalls)
    }

    @Test
    fun aCopyYoungerThanADayIsNotAskedAgain() = runTest {
        val repository = repository()

        collecting(BanksViewModel(repository, clock).state)
        clock.now = clock.now.plusSeconds(3600)
        collecting(BanksViewModel(repository, clock).state)

        assertEquals(1, api.bankCalls)
    }

    @Test
    fun comingBackAfterTheFirstOpeningFailedAsksAgain() = runTest {
        api.offline = true

        val viewModel = BanksViewModel(repository(), clock)

        collecting(viewModel.state)
        api.offline = false
        viewModel.onAppear()

        assertEquals(2, api.bankCalls)
        assertTrue(viewModel.state.value.content is BanksContent.Banks)

        viewModel.onAppear()

        assertEquals(2, api.bankCalls)
    }
}
