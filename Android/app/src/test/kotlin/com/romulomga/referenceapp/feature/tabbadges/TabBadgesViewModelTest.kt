package com.romulomga.referenceapp.feature.tabbadges

import com.romulomga.referenceapp.data.items.ItemsRepository
import com.romulomga.referenceapp.support.MemoryItemDao
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TabBadgesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun theItemsTabCountsTheItems() = runTest {
        val repository = ItemsRepository(MemoryItemDao(), RecordingAnalyticsSink(), TestClock())
        val viewModel = TabBadgesViewModel(repository)

        assertEquals(0, viewModel.items.value)

        collecting(viewModel.items)
        repository.create("Um", "")
        repository.create("Dois", "")

        assertEquals(2, viewModel.items.value)
    }
}
