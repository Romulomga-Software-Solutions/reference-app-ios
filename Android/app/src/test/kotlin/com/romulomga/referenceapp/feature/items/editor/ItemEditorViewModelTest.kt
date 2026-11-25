package com.romulomga.referenceapp.feature.items.editor

import com.romulomga.referenceapp.data.items.ItemsRepository
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.support.MemoryItemDao
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ItemEditorViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val dao = MemoryItemDao()
    private val repository = ItemsRepository(dao, RecordingAnalyticsSink(), TestClock())

    @Test
    fun aNewItemSavesOnlyWithAValidTitle() = runTest {
        val viewModel = ItemEditorViewModel(itemId = null, repository = repository)

        collecting(viewModel.state)

        assertTrue(viewModel.state.value.isNew)
        assertFalse(viewModel.state.value.canSave)

        viewModel.setTitle("   ")

        assertFalse(viewModel.state.value.canSave)

        viewModel.setTitle("Compras")

        assertTrue(viewModel.state.value.canSave)
    }

    @Test
    fun theFormReadsOnceAndKeepsWhatWasTyped() = runTest {
        val item = checkNotNull(repository.create("Compras", "leite"))
        val viewModel = ItemEditorViewModel(item.id, repository)
        val screen = collecting(viewModel.state)

        assertEquals(ItemForm("Compras", "leite"), viewModel.form.value)

        viewModel.setTitle("Feira")
        screen.cancel()
        collecting(viewModel.state)

        assertEquals("Feira", viewModel.form.value.title)
    }

    @Test
    fun aMissingItemSaysSoAndNeverSaves() = runTest {
        val viewModel = ItemEditorViewModel(UUID.randomUUID().toString(), repository)

        collecting(viewModel.state)
        viewModel.setTitle("Volta como novo")
        viewModel.save()

        assertEquals(ItemEditorContent.Missing, viewModel.state.value.content)
        assertFalse(viewModel.state.value.canSave)
        assertEquals(emptyList<Any>(), repository.items.first())
    }

    @Test
    fun aSaveThatWorkedCloses() = runTest {
        val viewModel = ItemEditorViewModel(itemId = null, repository = repository)

        collecting(viewModel.state)
        viewModel.setTitle("Compras")
        viewModel.save()

        assertTrue(viewModel.state.value.isClosed)
        assertEquals(listOf("Compras"), repository.items.first().map { it.title })
    }

    @Test
    fun anEditSavesTheChange() = runTest {
        val item = checkNotNull(repository.create("Compras", ""))
        val viewModel = ItemEditorViewModel(item.id, repository)

        collecting(viewModel.state)
        viewModel.setNote("leite")
        viewModel.save()

        assertTrue(viewModel.state.value.isClosed)
        assertEquals("leite", repository.item(item.id)?.note)
    }

    @Test
    fun aSaveThatFailedKeepsWhatWasTypedAndSaysSo() = runTest {
        val viewModel = ItemEditorViewModel(itemId = null, repository = repository)

        collecting(viewModel.state)
        viewModel.setTitle("Compras")
        dao.failsWrites = true
        viewModel.save()

        assertFalse(viewModel.state.value.isClosed)
        assertEquals(Notices.saveFailed, viewModel.state.value.notice)
        assertEquals("Compras", viewModel.form.value.title)
    }

    @Test
    fun twoTapsSaveOnce() = runTest {
        val viewModel = ItemEditorViewModel(itemId = null, repository = repository)

        collecting(viewModel.state)
        viewModel.setTitle("Compras")
        dao.gate.hold()
        viewModel.save()
        viewModel.save()

        assertEquals(1, dao.gate.waitingCount)
        assertTrue(viewModel.state.value.isSaving)

        dao.gate.release()
        viewModel.save()

        assertEquals(1, repository.items.first().size)
    }
}
