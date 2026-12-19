package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.DailyParams
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyPlannerTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private val everyDay = DayOfWeek.entries.toSet()
    private val ten = DailyParams(600, everyDay)
    private val longAgo = at("2026-01-01T00:00")
    private val today = LocalDate.parse("2027-01-13") // a Wednesday

    private fun at(text: String): ZonedDateTime = LocalDateTime.parse(text).atZone(berlin)
    private fun day(text: String) = LocalDate.parse(text)

    private fun check(now: ZonedDateTime, params: DailyParams = ten, lastHandled: LocalDate? = today.minusDays(1),
        enabledAt: ZonedDateTime = longAgo) = checkDaily(params, now, lastHandled, enabledAt)

    @Test fun dailyIsDueForFifteenMinutesThenMissed() {
        assertEquals(DailyResult.NotYet, check(at("2027-01-13T09:59")))
        assertEquals(DailyResult.Due(today), check(at("2027-01-13T10:00")))
        assertEquals(DailyResult.Due(today), check(at("2027-01-13T10:15")))
        assertEquals(DailyResult.Missed(today), check(at("2027-01-13T10:16")))
    }

    @Test fun dailyRunsOncePerDay() =
        assertEquals(DailyResult.NotYet, check(at("2027-01-13T10:05"), lastHandled = today))

    @Test fun enablingAfterTheTimeIsNotAMiss() =
        assertEquals(DailyResult.NotYet, check(at("2027-01-13T12:00"), lastHandled = null, enabledAt = at("2027-01-13T11:00")))

    @Test fun enablingShortlyAfterTheTimeDoesNotRunIt() =
        assertEquals(DailyResult.NotYet, check(at("2027-01-13T10:05"), lastHandled = null, enabledAt = at("2027-01-13T10:04")))

    @Test fun timeJustBeforeMidnightIsCaughtUpAfterIt() {
        val late = DailyParams(23 * 60 + 55, everyDay)
        assertEquals(DailyResult.Due(today), check(at("2027-01-14T00:05"), late))
        assertEquals(DailyResult.Missed(today), check(at("2027-01-14T00:11"), late))
    }

    @Test fun dailySkipsOtherWeekdays() {
        val fridays = DailyParams(600, setOf(DayOfWeek.FRIDAY))
        assertEquals(DailyResult.NotYet, check(at("2027-01-13T10:00"), fridays, lastHandled = day("2027-01-08")))
        assertEquals(at("2027-01-15T10:00"), nextDaily(fridays, at("2027-01-13T10:00")))
        assertEquals(at("2027-01-22T10:00"), nextDaily(fridays, at("2027-01-15T10:00")))
    }

    @Test fun nextTimeIsTodayOrTomorrow() {
        assertEquals(at("2027-01-13T10:00"), nextDaily(ten, at("2027-01-13T09:59")))
        assertEquals(at("2027-01-14T10:00"), nextDaily(ten, at("2027-01-13T10:00")))
    }

    private val halfPastTwo = DailyParams(150, everyDay)

    @Test fun skippedHourRunsOnce() {
        val change = day("2027-03-28")
        val next = nextDaily(halfPastTwo, at("2027-03-28T01:00"))
        assertEquals(at("2027-03-28T03:30"), next)
        assertEquals(DailyResult.NotYet, check(at("2027-03-28T03:00"), halfPastTwo, change.minusDays(1)))
        assertEquals(DailyResult.Due(change), check(next, halfPastTwo, change.minusDays(1)))
        assertEquals(DailyResult.NotYet, check(next, halfPastTwo, change))
        assertEquals(at("2027-03-29T02:30"), nextDaily(halfPastTwo, next))
    }

    @Test fun doubledHourRunsOnce() {
        val change = day("2027-10-31")
        val first = LocalDateTime.parse("2027-10-31T02:30").atOffset(ZoneOffset.ofHours(2)).atZoneSameInstant(berlin)
        val second = first.plusHours(1)
        assertEquals(first, nextDaily(halfPastTwo, at("2027-10-31T01:00")))
        assertEquals(DailyResult.Due(change), check(first, halfPastTwo, change.minusDays(1)))
        assertEquals(DailyResult.NotYet, check(second, halfPastTwo, change))
        assertEquals(at("2027-11-01T02:30"), nextDaily(halfPastTwo, first))
    }
}
