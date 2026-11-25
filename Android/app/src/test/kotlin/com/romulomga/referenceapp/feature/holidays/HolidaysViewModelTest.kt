package com.romulomga.referenceapp.feature.holidays

import com.romulomga.referenceapp.data.holidays.HolidaysRepository
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.server.ServerFailure
import com.romulomga.referenceapp.support.FakeBrasilApi
import com.romulomga.referenceapp.support.TestClock
import com.romulomga.referenceapp.support.appScope
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HolidaysViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val api = FakeBrasilApi()

    private fun TestScope.viewModel() = HolidaysViewModel(HolidaysRepository(api, appScope()), TestClock())

    @Test
    fun theYearComesFromTheClockAndNothingIsAskedBeforeTheScreenLooks() = runTest {
        val viewModel = viewModel()

        assertEquals(2026, viewModel.state.value.year)
        assertEquals(HolidaysContent.NotRead, viewModel.state.value.content)
        assertEquals(emptyList<Int>(), api.holidayCalls)
    }

    @Test
    fun theYearArrivesInOrder() = runTest {
        val viewModel = viewModel()

        collecting(viewModel.state)

        val content = viewModel.state.value.content as HolidaysContent.Holidays

        assertEquals("Confraternização mundial", content.holidays.first().name)
    }

    @Test
    fun aFailureWithNothingOnScreenIsTheScreensFailure() = runTest {
        api.offline = true

        val viewModel = viewModel()

        collecting(viewModel.state)

        assertEquals(HolidaysContent.Failed(ServerFailure.OFFLINE), viewModel.state.value.content)
    }

    @Test
    fun twoTapsOnRetryAskOnce() = runTest {
        api.offline = true

        val viewModel = viewModel()

        collecting(viewModel.state)
        api.offline = false
        api.gate.hold()
        viewModel.retry()
        viewModel.retry()

        assertEquals(1, api.gate.waitingCount)
        assertTrue(viewModel.state.value.isRetrying)

        api.gate.release()

        assertEquals(listOf(2026, 2026), api.holidayCalls)
        assertTrue(viewModel.state.value.content is HolidaysContent.Holidays)
    }

    @Test
    fun aRefreshThatFailedKeepsTheListAndSaysSoOnce() = runTest {
        val viewModel = viewModel()

        collecting(viewModel.state)
        api.offline = true
        viewModel.refresh()

        assertTrue(viewModel.state.value.content is HolidaysContent.Holidays)
        assertEquals(Notices.refreshFailed(ServerFailure.OFFLINE), viewModel.state.value.notice)
    }

    @Test
    fun anotherYearIsAskedOnceAndGoingBackAsksNothing() = runTest {
        val viewModel = viewModel()

        collecting(viewModel.state)
        viewModel.showNextYear()

        assertEquals(2027, viewModel.state.value.year)
        assertTrue(viewModel.state.value.content is HolidaysContent.Holidays)

        viewModel.showPreviousYear()

        assertEquals(listOf(2026, 2027), api.holidayCalls)
    }

    @Test
    fun comingBackAfterAFailureAsksAgain() = runTest {
        api.offline = true

        val viewModel = viewModel()

        collecting(viewModel.state)
        api.offline = false
        viewModel.onAppear()

        assertEquals(listOf(2026, 2026), api.holidayCalls)
        assertTrue(viewModel.state.value.content is HolidaysContent.Holidays)
    }

    @Test
    fun comingBackToALoadedYearAsksNothing() = runTest {
        val viewModel = viewModel()

        collecting(viewModel.state)
        viewModel.onAppear()

        assertEquals(listOf(2026), api.holidayCalls)
    }
}
