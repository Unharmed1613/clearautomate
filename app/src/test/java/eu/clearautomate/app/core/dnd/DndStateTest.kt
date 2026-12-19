package eu.clearautomate.app.core.dnd

import eu.clearautomate.app.core.model.CalendarRef
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventRef
import java.time.Instant
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DndStateTest {
    private fun at(time: String): Instant = Instant.parse("2027-01-10T$time:00Z")

    private fun event(id: Long, begin: String, end: String) = EventData.Calendar(
        EventRef(id, at(begin).toEpochMilli()), CalendarRef("a", "Work"), "Title", "", at(end).toEpochMilli(), false)

    private fun reason(event: EventData.Calendar, macro: String = "m1") = DndReason.Event(macro, event.ref, event.end)

    private val first = event(1, "15:00", "16:00")
    private val second = event(2, "15:30", "16:30")
    private val inFirst = DndState().add(reason(first))

    @Test fun staysOnUntilTheLastOverlappingEventEnds() {
        val state = inFirst.add(reason(second))
        assertTrue(state.isOn(at("16:10")))
        assertFalse(state.isOn(at("16:30")))
        assertEquals(at("16:30"), state.nextChange(at("15:40")))
        assertEquals(at("16:30"), state.nextChange(at("16:10")))
        assertNull(state.nextChange(at("16:30")))
    }

    @Test fun laterEndWinsOverDuration() {
        val state = inFirst.add(DndReason.Until("m2", at("15:20").toEpochMilli()))
        assertTrue(state.isOn(at("15:30")))
        assertFalse(state.isOn(at("16:00")))
    }

    @Test fun offSilencesRunningEventsOnly() {
        val off = inFirst.off()
        assertFalse(off.isOn(at("15:10")))
        assertFalse(off.add(reason(first)).isOn(at("15:10")))
        assertTrue(off.add(reason(second)).isOn(at("15:40")))
    }

    @Test fun calendarChangeDoesNotReviveASilencedEvent() {
        val longer = event(1, "15:00", "17:00")
        val state = inFirst.off().refresh(listOf(longer), at("15:10")).add(reason(longer))
        assertFalse(state.isOn(at("15:20")))
    }

    @Test fun silencedEventMovedWhileRunningStaysSilent() {
        val moved = event(1, "15:05", "17:00")
        val state = inFirst.off().refresh(listOf(moved), at("15:10")).add(reason(moved))
        assertFalse(state.isOn(at("15:20")))
    }

    @Test fun silencedEventMovedToTheFutureTurnsOnAgain() {
        val moved = event(1, "18:00", "19:00")
        val state = inFirst.off().refresh(listOf(moved), at("15:10")).add(reason(moved))
        assertTrue(state.isOn(at("18:10")))
    }

    @Test fun silencedEventIsForgottenWhenOver() {
        val off = inFirst.off()
        assertEquals(setOf(first.ref), off.refresh(listOf(first), at("15:59")).silenced)
        assertEquals(DndState(), off.refresh(listOf(first), at("16:00")))
        assertEquals(DndState(), off.refresh(emptyList(), at("16:00").plusSeconds(3 * 86_400)))
    }

    @Test fun movedEndIsFollowed() {
        val longer = inFirst.refresh(listOf(event(1, "15:00", "17:00")), at("15:10"))
        assertTrue(longer.isOn(at("16:30")))
        assertEquals(at("17:00"), longer.nextChange(at("15:10")))
        assertFalse(inFirst.refresh(listOf(event(1, "15:00", "15:15")), at("15:20")).isOn(at("15:20")))
    }

    @Test fun beginMovedWhileRunningKeepsTheReason() {
        val moved = event(1, "15:05", "16:30")
        assertEquals(DndState(setOf(reason(moved))), inFirst.refresh(listOf(moved), at("15:10")))
    }

    @Test fun reasonBeforeTheStartSurvivesARefresh() =
        assertEquals(inFirst, inFirst.refresh(listOf(first), at("14:50")))

    @Test fun deletedEventEndsTheMode() = assertFalse(inFirst.refresh(emptyList(), at("15:10")).isOn(at("15:10")))

    @Test fun eventMovedToTonightEndsTheMode() =
        assertFalse(inFirst.refresh(listOf(event(1, "20:00", "21:00")), at("15:10")).isOn(at("15:10")))

    @Test fun reasonOfASeriesStaysWithItsInstance() {
        val next = event(1, "18:00", "19:00")
        assertEquals(inFirst, inFirst.refresh(listOf(next, first), at("15:10")))
    }

    @Test fun otherReasonsSurviveARefreshUntilTheyExpire() {
        val state = DndState().add(DndReason.Until("m1", at("16:00").toEpochMilli())).add(DndReason.Manual("m2"))
        assertEquals(state, state.refresh(emptyList(), at("15:59")))
        assertEquals(setOf(DndReason.Manual("m2")), state.refresh(emptyList(), at("16:00")).reasons)
    }

    @Test fun disablingTheMacroEndsItsReasonsOnly() {
        val state = inFirst.add(reason(second, macro = "m2"))
        assertEquals(setOf(reason(second, macro = "m2")), state.withoutMacro("m1").reasons)
        assertFalse(inFirst.withoutMacro("m1").isOn(at("15:10")))
    }

    @Test fun manualReasonHasNoEnd() {
        val state = DndState().add(DndReason.Manual("m1"))
        assertTrue(state.isOn(at("15:00")))
        assertNull(state.nextChange(at("15:00")))
        assertNull(state.add(reason(first)).nextChange(at("15:10")))
        assertFalse(state.off().isOn(at("15:00")))
    }

    @Test fun addingTheSameEventAgainTakesTheNewEnd() {
        val longer = event(1, "15:00", "17:00")
        assertEquals(setOf(reason(longer)), inFirst.add(reason(longer)).reasons)
    }

    @Test fun survivesSerialization() {
        val state = inFirst.add(reason(second)).off().add(DndReason.Until("m1", 5)).add(DndReason.Manual("m2"))
            .add(reason(event(3, "15:00", "16:00")))
        val json = Json.encodeToString(DndState.serializer(), state)
        assertEquals(state, Json.decodeFromString(DndState.serializer(), json))
    }

    @Test fun calendarThatIsEmptyForAMomentDoesNotEndTheModeForGood() {
        val gap = inFirst.refresh(emptyList(), at("15:10"))
        assertFalse(gap.isOn(at("15:10")))
        assertTrue(gap.refresh(listOf(first), at("15:11")).isOn(at("15:11")))
    }

    @Test fun silencedEventStaysSilentAfterAnEmptyCalendar() {
        val state = inFirst.off().refresh(emptyList(), at("15:10")).refresh(listOf(first), at("15:11")).add(reason(first))
        assertFalse(state.isOn(at("15:20")))
    }

    @Test fun missingEventThatComesBackTooLateIsForgotten() {
        val gap = inFirst.refresh(emptyList(), at("15:10"))
        assertEquals(DndState(), gap.refresh(emptyList(), at("16:00")))
    }

    @Test fun switchingOffDuringAGapAlsoSilencesTheMissingEvent() {
        val state = inFirst.refresh(emptyList(), at("15:10")).off().refresh(listOf(first), at("15:11"))
        assertFalse(state.isOn(at("15:11")))
        assertFalse(state.add(reason(first)).isOn(at("15:11")))
    }

    @Test fun disabledMacroDoesNotComeBackAfterAGap() {
        val state = inFirst.refresh(emptyList(), at("15:10")).withoutMacro("m1").refresh(listOf(first), at("15:11"))
        assertFalse(state.isOn(at("15:11")))
    }
}
