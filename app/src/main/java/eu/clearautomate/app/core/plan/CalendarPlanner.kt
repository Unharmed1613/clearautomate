package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.CalendarEventParams
import eu.clearautomate.app.core.model.CalendarPoint
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventRef
import java.time.Duration
import java.time.Instant

/** How far back [planCalendar] needs the events, so it can tell a moved event from another one of a series. */
val CALENDAR_LOOK_BACK: Duration = Duration.ofDays(2)

private val END_CATCH_UP = Duration.ofMinutes(15)

data class CalendarPlan(
    val due: List<EventData.Calendar>,
    val nextWake: Instant?,
    /** Replaces the stored set. Store it before running [due], so nothing ever runs twice. */
    val ran: Set<EventRef>,
)

/**
 * What a calendar trigger has to do now, and when to look again.
 *
 * [events]: all instances from [CALENDAR_LOOK_BACK] before now on, including every one still running.
 * [ran]: [CalendarPlan.ran] of the previous call. Call this after every calendar change: whether a moved event
 * counts as new depends on whether its new begin was still ahead when it moved.
 */
fun planCalendar(
    params: CalendarEventParams,
    events: List<EventData.Calendar>,
    ran: Set<EventRef>,
    now: Instant,
): CalendarPlan {
    val listed = events.mapTo(HashSet()) { it.ref }
    val (present, gone) = ran.partition { it in listed }
    // Moved, deleted, or the calendar is incomplete for a moment.
    val recentlyGone = gone.filter { it.beginsAt() >= now - CALENDAR_LOOK_BACK }
    val goneIds = recentlyGone.mapTo(HashSet()) { it.seriesId }

    val done = present.toMutableSet()
    val movedAhead = mutableSetOf<Long>()
    for (event in events) {
        if (event.ref in done || event.ref.seriesId !in goneIds) continue
        if (event.ref.beginsAt() > now) movedAhead += event.ref.seriesId else done += event.ref
    }
    recentlyGone.filterTo(done) { it.seriesId !in movedAhead }

    val open = events.filter { it.ref !in done && (params.includeAllDay || !it.allDay) }.sortedBy { it.ref.begin }
    val due = open.filter { params.firesAt(it) <= now && now < params.expiresAt(it) }
    return CalendarPlan(
        due = due,
        nextWake = open.map(params::firesAt).filter { it > now }.minOrNull(),
        ran = done + due.map { it.ref },
    )
}

private fun EventRef.beginsAt(): Instant = Instant.ofEpochMilli(begin)

private fun CalendarEventParams.firesAt(event: EventData.Calendar): Instant = when (point) {
    CalendarPoint.BEFORE_START -> event.ref.beginsAt() - Duration.ofMinutes(leadMinutes.toLong())
    CalendarPoint.START -> event.ref.beginsAt()
    CalendarPoint.END -> Instant.ofEpochMilli(event.end)
}

/** The first moment the event is no longer caught up. */
private fun CalendarEventParams.expiresAt(event: EventData.Calendar): Instant {
    val end = Instant.ofEpochMilli(event.end)
    // Events without a duration stay due for their first minute, otherwise a START trigger could never fire.
    return if (point == CalendarPoint.END) end + END_CATCH_UP + Duration.ofMinutes(1)
    else maxOf(end, event.ref.beginsAt() + Duration.ofMinutes(1))
}
