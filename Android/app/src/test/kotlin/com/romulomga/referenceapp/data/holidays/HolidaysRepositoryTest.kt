package com.romulomga.referenceapp.data.holidays

import com.romulomga.referenceapp.data.network.HolidayDto
import com.romulomga.referenceapp.domain.holidays.Holiday
import com.romulomga.referenceapp.domain.server.ServerFailure
import com.romulomga.referenceapp.support.FakeBrasilApi
import com.romulomga.referenceapp.support.appScope
import io.github.romulomga.corekit.cache.LoadStatus
import io.github.romulomga.corekit.network.OfflineException
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O que é do app no assunto online: o caminho, a conversão e a ordem. As regras do cache são do CoreKit. */
class HolidaysRepositoryTest {
    private val api = FakeBrasilApi()

    @Test
    fun aYearArrivesSortedAndConverted() = runTest {
        val repository = HolidaysRepository(api, appScope())

        repository.load(2026)

        val holidays = repository.snapshot.value.year(2026).value.orEmpty()

        assertEquals(listOf("Confraternização mundial", "Tiradentes", "Natal"), holidays.map { it.name })
        assertEquals(LocalDate.of(2026, 4, 21), holidays[1].date)
        assertEquals(Holiday.Kind.NATIONAL, holidays[1].kind)
        assertEquals(listOf(2026), api.holidayCalls)
    }

    @Test
    fun aDateTheAppCantReadNeverHidesTheOthers() {
        assertNull(HolidayDto("21/04/2026", "Tiradentes", "national").toHoliday())
        assertEquals(Holiday.Kind.OTHER, HolidayDto("2026-02-17", "Carnaval", "optional").toHoliday()?.kind)
    }

    @Test
    fun noConnectionIsTheScreensOffline() = runTest {
        val repository = HolidaysRepository(api, appScope())

        api.nextFailure = OfflineException()

        assertEquals(ServerFailure.OFFLINE, repository.refresh(2026))
        assertEquals(LoadStatus.Failed(ServerFailure.OFFLINE), repository.snapshot.value.year(2026).status)
    }
}
