package com.romulomga.referenceapp.support

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Um relógio parado em [now], que o teste move à mão. */
class TestClock(var now: Instant = Instant.parse("2026-11-25T15:00:00Z"), private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = TestClock(now, zone)

    override fun instant(): Instant = now
}
