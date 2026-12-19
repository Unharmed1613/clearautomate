package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.DailyParams
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private val CATCH_UP = Duration.ofMinutes(15)

/** [Due.day] and [Missed.day]: what to store as the last handled day; shortly after midnight that is yesterday. */
sealed interface DailyResult {
    data object NotYet : DailyResult
    data class Due(val day: LocalDate) : DailyResult
    data class Missed(val day: LocalDate) : DailyResult
}

/** [lastHandled]: day already run or logged as missed. Times before [enabledAt] are neither due nor missed. */
fun checkDaily(params: DailyParams, now: ZonedDateTime, lastHandled: LocalDate?, enabledAt: ZonedDateTime): DailyResult {
    val latest = (0L..7L).asSequence()
        .map { now.toLocalDate().minusDays(it) }
        .filter { it.dayOfWeek in params.weekdays }
        .map { it to params.timeOn(it, now.zone) }
        .firstOrNull { (_, time) -> time <= now }
        ?: return DailyResult.NotYet
    val (day, time) = latest
    return when {
        lastHandled != null && day <= lastHandled -> DailyResult.NotYet
        time < enabledAt -> DailyResult.NotYet
        now <= time + CATCH_UP -> DailyResult.Due(day)
        else -> DailyResult.Missed(day)
    }
}

/** The first time strictly after [after]. */
fun nextDaily(params: DailyParams, after: ZonedDateTime): ZonedDateTime =
    (0L..7L).asSequence()
        .map { after.toLocalDate().plusDays(it) }
        .filter { it.dayOfWeek in params.weekdays }
        .map { params.timeOn(it, after.zone) }
        .first { it > after }

/** When the clocks change, a skipped time moves forward by the gap and a doubled one is the first of the two. */
private fun DailyParams.timeOn(day: LocalDate, zone: ZoneId): ZonedDateTime =
    day.atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)).atZone(zone)
