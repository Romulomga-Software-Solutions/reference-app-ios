package com.romulomga.referenceapp.feature.storeopening

import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StoreOpeningViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun theMessageShowsOnlyWhenTheOpeningTakesAWhile() = runTest {
        val viewModel = StoreOpeningViewModel()

        collecting(viewModel.showsMessage)
        testScheduler.advanceTimeBy(StoreOpeningViewModel.MESSAGE_DELAY_MILLIS - 1)

        assertFalse(viewModel.showsMessage.value)

        testScheduler.advanceTimeBy(2)

        assertTrue(viewModel.showsMessage.value)
    }
}
