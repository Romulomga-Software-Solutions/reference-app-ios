package com.romulomga.referenceapp.feature.items.list

import com.romulomga.referenceapp.data.items.ItemsRepository
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.support.MemoryItemDao
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ItemListViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val dao = MemoryItemDao()
    private val repository = ItemsRepository(dao, RecordingAnalyticsSink(), TestClock())

    @Test
    fun nothingIsReadBeforeTheScreenLooks() = runTest {
        repository.create("Compras", "")

        val viewModel = ItemListViewModel(repository)

        assertEquals(ItemListContent.NotRead, viewModel.state.value.content)
    }

    @Test
    fun theRowsFollowTheRepository() = runTest {
        val viewModel = ItemListViewModel(repository)

        collecting(viewModel.state)

        assertEquals(ItemListContent.Empty, viewModel.state.value.content)

        repository.create("Compras", "")

        assertEquals(listOf("Compras"), (viewModel.state.value.content as ItemListContent.Items).items.map { it.title })
    }

    @Test
    fun aDeleteThatFailedKeepsTheRowAndSaysSo() = runTest {
        val item = checkNotNull(repository.create("Compras", ""))
        val viewModel = ItemListViewModel(repository)

        collecting(viewModel.state)
        dao.failsWrites = true
        viewModel.delete(item.id)

        assertEquals(Notices.saveFailed, viewModel.state.value.notice)
        assertEquals(ItemListContent.Items(listOf(item)), viewModel.state.value.content)

        viewModel.noticeShown()

        assertEquals(null, viewModel.state.value.notice)
    }

    @Test
    fun twoTapsOnARowDeleteOnce() = runTest {
        val item = checkNotNull(repository.create("Compras", ""))
        val viewModel = ItemListViewModel(repository)

        collecting(viewModel.state)

        val writes = dao.writes

        dao.gate.hold()
        viewModel.delete(item.id)
        viewModel.delete(item.id)

        assertEquals(1, dao.gate.waitingCount)
        assertEquals(setOf(item.id), viewModel.state.value.deleting)

        dao.gate.release()

        assertEquals(writes + 1, dao.writes)
        assertEquals(ItemListContent.Empty, viewModel.state.value.content)
    }
}
