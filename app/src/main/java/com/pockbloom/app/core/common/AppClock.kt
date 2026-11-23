package com.pockbloom.app.core.common

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Source of "now" for the whole app (FINANCIAL_RULES R3.5).
 * Production uses the system clock and the device time zone; tests pass a fixed [Clock].
 */
class AppClock(private val clock: Clock = Clock.systemDefaultZone()) {
    fun now(): Instant = clock.instant()
    fun zone(): ZoneId = clock.zone
    fun today(): LocalDate = LocalDate.now(clock)
    fun nowMillis(): Long = clock.millis()
}
