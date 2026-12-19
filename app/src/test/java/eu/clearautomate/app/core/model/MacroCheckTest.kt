package eu.clearautomate.app.core.model

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class MacroCheckTest {
    private val none = emptyList<Finding>()
    private val manual = BlockRegistry.ref(Blocks.manual, ManualParams)
    private val dndOff = BlockRegistry.ref(Blocks.dndOff, DndOffParams)

    private fun calendar(point: CalendarPoint = CalendarPoint.BEFORE_START, lead: Int = 15) =
        BlockRegistry.ref(Blocks.calendarEvent, CalendarEventParams(point, lead))

    private fun dndOn(until: DndUntil, minutes: Int = 60) = BlockRegistry.ref(Blocks.dndOn, DndOnParams(until, minutes))

    private fun checkAction(action: BlockRef) = checkMacro(macroOf(actions = listOf(action)))
    private fun checkTrigger(trigger: BlockRef) = checkMacro(macroOf(triggers = listOf(trigger)))

    @Test fun triggerAndActionAreRequired() {
        assertEquals(listOf(Finding(null, null, Problem.NO_TRIGGER)), checkMacro(macroOf(triggers = emptyList())))
        assertEquals(listOf(Finding(null, null, Problem.NO_ACTION)), checkMacro(macroOf(actions = emptyList())))
    }

    @Test fun eventEndNeedsCalendarInEveryTrigger() {
        val macro = macroOf(listOf(calendar(), manual), actions = listOf(dndOn(DndUntil.EVENT_END)))
        assertEquals(listOf(Finding(BlockKind.ACTION, 0, Problem.NEEDS_CALENDAR)), checkMacro(macro))
        assertEquals(none, checkMacro(macro.copy(triggers = listOf(calendar()))))
    }

    @Test fun calendarConditionsNeedCalendar() {
        val conditions = listOf(BlockRegistry.ref(Blocks.ifCalendar, IfCalendarParams(listOf(CalendarRef("a", "b")))),
            BlockRegistry.ref(Blocks.ifLocation, IfLocationParams(true)))
        assertEquals(conditions.indices.map { Finding(BlockKind.CONDITION, it, Problem.NEEDS_CALENDAR) },
            checkMacro(macroOf(conditions = conditions)))
        assertEquals(none, checkMacro(macroOf(listOf(calendar()), conditions)))
    }

    @Test fun eventEndIsMeaninglessWhenTriggeredAtTheEnd() {
        val macro = macroOf(listOf(calendar(), calendar(CalendarPoint.END)), actions = listOf(dndOn(DndUntil.EVENT_END)))
        assertEquals(listOf(Finding(BlockKind.ACTION, 0, Problem.EVENT_END_AT_END)), checkMacro(macro))
    }

    @Test fun dndForDurationWorksWithAnyTrigger() {
        assertEquals(none, checkAction(dndOn(DndUntil.DURATION)))
        assertEquals(none, checkAction(dndOn(DndUntil.MANUAL)))
    }

    @Test fun blockInTheWrongPlaceIsUnknown() {
        assertEquals(listOf(Finding(BlockKind.ACTION, 1, Problem.UNKNOWN_BLOCK)),
            checkMacro(macroOf(actions = listOf(dndOff, manual))))
    }

    private val badAction = listOf(Finding(BlockKind.ACTION, 0, Problem.BAD_VALUE))
    private val badTrigger = listOf(Finding(BlockKind.TRIGGER, 0, Problem.BAD_VALUE))
    private val badCondition = listOf(Finding(BlockKind.CONDITION, 0, Problem.BAD_VALUE))

    @Test fun waitOver60SecondsIsABadValue() {
        fun check(seconds: Int) = checkAction(BlockRegistry.ref(Blocks.wait, WaitParams(seconds)))
        assertEquals(none, check(1))
        assertEquals(none, check(60))
        assertEquals(badAction, check(61))
        assertEquals(badAction, check(0))
    }

    @Test fun minutesStayWithinADay() {
        assertEquals(none, checkTrigger(calendar(lead = 1440)))
        assertEquals(badTrigger, checkTrigger(calendar(lead = 1441)))
        assertEquals(badTrigger, checkTrigger(calendar(lead = 0)))
        assertEquals(badAction, checkAction(dndOn(DndUntil.DURATION, 1441)))
        assertEquals(badTrigger, checkTrigger(BlockRegistry.ref(Blocks.timeDaily, DailyParams(1440, setOf(DayOfWeek.MONDAY)))))
        assertEquals(badTrigger, checkTrigger(BlockRegistry.ref(Blocks.contactBirthday, BirthdayParams(-1))))
        assertEquals(badCondition, checkMacro(macroOf(conditions =
            listOf(BlockRegistry.ref(Blocks.ifTime, IfTimeParams(0, 1440, setOf(DayOfWeek.MONDAY)))))))
    }

    @Test fun emptyChoicesAreBadValues() {
        assertEquals(badTrigger, checkTrigger(BlockRegistry.ref(Blocks.timeDaily, DailyParams(600, emptySet()))))
        assertEquals(badTrigger, checkTrigger(BlockRegistry.ref(Blocks.bluetoothDevice, BluetoothParams("", "", true))))
        assertEquals(badTrigger, checkTrigger(BlockRegistry.ref(Blocks.wifiNetwork, WifiParams("", true))))
        assertEquals(badAction, checkAction(BlockRegistry.ref(Blocks.appOpen, AppOpenParams("", ""))))
        assertEquals(badCondition, checkMacro(macroOf(listOf(calendar()),
            listOf(BlockRegistry.ref(Blocks.ifCalendar, IfCalendarParams(emptyList()))))))
        assertEquals(badCondition, checkMacro(macroOf(conditions =
            listOf(BlockRegistry.ref(Blocks.ifWifi, IfWifiParams("", true))))))
    }

    @Test fun notificationHasAtMostThreeButtons() {
        fun check(buttons: Int) = checkAction(BlockRegistry.ref(Blocks.notify,
            NotifyParams("Title", "", List(buttons) { NotifyButton("Open", ButtonKind.LINK, "https://example.com") })))
        assertEquals(none, check(3))
        assertEquals(badAction, check(4))
        assertEquals(badAction, checkAction(BlockRegistry.ref(Blocks.notify, NotifyParams("", ""))))
        assertEquals(badAction, checkAction(BlockRegistry.ref(Blocks.notify,
            NotifyParams("Title", "", listOf(NotifyButton("Open", ButtonKind.APP, ""))))))
    }
}
