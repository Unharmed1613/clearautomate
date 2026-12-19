package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.CalendarEventParams
import eu.clearautomate.app.core.model.CalendarPoint
import eu.clearautomate.app.core.model.CalendarRef
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventRef
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarPlannerTest {
    private val before = CalendarEventParams(CalendarPoint.BEFORE_START, leadMinutes = 15)
    private val meeting = event(1, "15:00", "16:00")

    private fun at(time: String, day: Int = 10): Instant = Instant.parse("2027-01-${"%02d".format(day)}T$time:00Z")

    private fun event(id: Long, begin: String, end: String, day: Int = 10, allDay: Boolean = false) =
        EventData.Calendar(EventRef(id, at(begin, day).toEpochMilli()), CalendarRef("a", "Work"), "Title", "",
            at(end, day).toEpochMilli(), allDay)

    private fun plan(
        now: String,
        vararg events: EventData.Calendar,
        ran: Set<EventRef> = emptySet(),
        params: CalendarEventParams = before,
    ) = planCalendar(params, events.toList(), ran, at(now))

    private fun assertPlan(due: List<EventData.Calendar>, nextWake: Instant?, plan: CalendarPlan) {
        assertEquals(due, plan.due)
        assertEquals(nextWake, plan.nextWake)
    }

    @Test fun wakesFifteenMinutesBefore() =
        assertPlan(emptyList(), at("14:45"), plan("12:00", meeting))

    @Test fun isDueAtLeadTime() = assertPlan(listOf(meeting), null, plan("14:45", meeting))

    @Test fun shortNoticeEventIsDueAtOnce() = assertEquals(listOf(meeting), plan("14:55", meeting).due)

    @Test fun runningEventIsDueAfterRestart() = assertEquals(listOf(meeting), plan("15:30", meeting).due)

    @Test fun finishedEventIsNotDue() =
        assertPlan(emptyList(), null, plan("16:00", meeting))

    @Test fun ranEventIsNotDueAgain() =
        assertPlan(emptyList(), null, plan("14:50", meeting, ran = setOf(meeting.ref)))

    @Test fun movedToFutureIsANewEvent() {
        val moved = event(1, "18:00", "19:00")
        assertPlan(emptyList(), at("17:45"), plan("14:50", moved, ran = setOf(meeting.ref)))
        assertEquals(listOf(moved), plan("17:45", moved, ran = setOf(meeting.ref)).due)
    }

    @Test fun movedCloserButStillAheadIsDueAtOnce() {
        val moved = event(1, "14:55", "16:00")
        assertEquals(listOf(moved), plan("14:50", moved, ran = setOf(meeting.ref)).due)
    }

    @Test fun movedIntoThePastDoesNotRunAgain() {
        val moved = event(1, "14:30", "15:30")
        assertPlan(emptyList(), null, plan("14:50", moved, ran = setOf(meeting.ref)))
    }

    @Test fun everyInstanceOfASeriesRuns() {
        val yesterday = event(1, "15:00", "16:00", day = 9)
        assertEquals(listOf(meeting), plan("14:45", yesterday, meeting, ran = setOf(yesterday.ref)).due)
    }

    @Test fun runningInstanceOfASeriesIsCaughtUpAlthoughAnotherRan() {
        val yesterday = event(1, "15:00", "16:00", day = 9)
        assertEquals(listOf(meeting), plan("15:30", yesterday, meeting, ran = setOf(yesterday.ref)).due)
    }

    @Test fun allDayIsIgnoredUnlessIncluded() {
        val allDay = event(2, "00:00", "23:59", allDay = true)
        assertPlan(emptyList(), null, plan("12:00", allDay))
        assertEquals(listOf(allDay), plan("12:00", allDay, params = before.copy(includeAllDay = true)).due)
    }

    @Test fun overlappingEventsAreAllDue() {
        val other = event(2, "15:30", "17:00")
        assertEquals(listOf(meeting, other), plan("15:40", other, meeting).due)
    }

    @Test fun nextWakeIsTheEarliestOne() {
        val later = event(2, "18:00", "19:00")
        assertEquals(at("14:45"), plan("12:00", later, meeting).nextWake)
        assertEquals(at("17:45"), plan("14:45", later, meeting).nextWake)
    }

    @Test fun startTriggerWaitsForTheStart() {
        val start = CalendarEventParams(CalendarPoint.START)
        assertEquals(at("15:00"), plan("14:50", meeting, params = start).nextWake)
        assertEquals(listOf(meeting), plan("15:00", meeting, params = start).due)
    }

    @Test fun eventWithoutDurationStillRuns() {
        val reminder = event(3, "15:00", "15:00")
        assertEquals(listOf(reminder), plan("14:45", reminder).due)
        assertEquals(listOf(reminder), plan("15:00", reminder, params = CalendarEventParams(CalendarPoint.START)).due)
        assertEquals(emptyList<EventData.Calendar>(), plan("15:01", reminder).due)
    }

    @Test fun endTriggerIsCaughtUpForFifteenMinutes() {
        val end = CalendarEventParams(CalendarPoint.END)
        assertPlan(emptyList(), at("16:00"), plan("15:30", meeting, params = end))
        assertEquals(listOf(meeting), plan("16:10", meeting, params = end).due)
        assertEquals(listOf(meeting), plan("16:15", meeting, params = end).due)
        assertPlan(emptyList(), null, plan("16:16", meeting, params = end))
        assertNull(plan("16:10", meeting, params = end).nextWake)
    }

    @Test fun dueEventsAreRemembered() {
        val remembered = plan("14:45", meeting).ran
        assertEquals(setOf(meeting.ref), remembered)
        assertEquals(emptyList<EventData.Calendar>(), plan("15:30", meeting, ran = remembered).due)
    }

    @Test fun movedEventFiresAStartTriggerAgain() {
        val start = CalendarEventParams(CalendarPoint.START)
        val moved = event(1, "18:00", "19:00")
        val afterMove = plan("15:05", moved, ran = plan("15:00", meeting, params = start).ran, params = start)
        assertEquals(at("18:00"), afterMove.nextWake)
        assertEquals(listOf(moved), plan("18:00", moved, ran = afterMove.ran, params = start).due)
    }

    @Test fun movedEventIsCaughtUpAfterARestart() {
        val moved = event(1, "18:00", "19:00")
        val afterMove = plan("15:05", moved, ran = setOf(meeting.ref))
        assertEquals(listOf(moved), plan("18:20", moved, ran = afterMove.ran).due)
    }

    @Test fun eventMovedIntoThePastStaysDone() {
        val moved = event(1, "14:30", "15:30")
        val afterMove = plan("14:50", moved, ran = setOf(meeting.ref))
        assertEquals(emptyList<EventData.Calendar>(), plan("15:00", moved, ran = afterMove.ran).due)
    }

    @Test fun weeklySeriesIsCaughtUpWhenLastWeekIsNoLongerListed() {
        val lastWeek = event(1, "15:00", "16:00", day = 3).ref
        assertEquals(listOf(meeting), plan("15:30", meeting, ran = setOf(lastWeek)).due)
    }

    @Test fun calendarThatIsEmptyForAMomentDoesNotRepeatEvents() {
        val afterGap = plan("15:05", ran = setOf(meeting.ref)).ran
        assertEquals(emptyList<EventData.Calendar>(), plan("15:10", meeting, ran = afterGap).due)
    }

    @Test fun oldEventsAreForgotten() =
        assertEquals(emptySet<EventRef>(), plan("15:00", ran = setOf(event(1, "14:00", "14:30", day = 8).ref)).ran)
}
