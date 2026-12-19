package eu.clearautomate.app.core.model

import java.time.DayOfWeek
import kotlinx.serialization.Serializable

// Parameters of every block. Changing a class here changes the stored format: raise the block's version and migrate.

private const val MINUTES_PER_DAY = 24 * 60
private val minuteOfDayRange = 0 until MINUTES_PER_DAY
private val durationRange = 1..MINUTES_PER_DAY

enum class CalendarPoint { BEFORE_START, START, END }

@Serializable
data class CalendarEventParams(
    val point: CalendarPoint,
    /** Only used with [CalendarPoint.BEFORE_START]. */
    val leadMinutes: Int = 15,
    val includeAllDay: Boolean = false,
)

@Serializable
data class DailyParams(val minuteOfDay: Int, val weekdays: Set<DayOfWeek>)

@Serializable
data class BirthdayParams(val minuteOfDay: Int = 600)

@Serializable
data class BluetoothParams(val address: String, val name: String, val connected: Boolean)

@Serializable
data class WifiParams(val ssid: String, val connected: Boolean)

@Serializable
data object ManualParams

/** May span midnight; the weekday is the one the span begins on. Equal minutes mean the whole day. */
@Serializable
data class IfTimeParams(val fromMinute: Int, val toMinute: Int, val weekdays: Set<DayOfWeek>)

@Serializable
data class IfCalendarParams(val calendars: List<CalendarRef>)

@Serializable
data class IfLocationParams(val present: Boolean)

@Serializable
data class IfWifiParams(val ssid: String, val connected: Boolean)

@Serializable
data class IfDndParams(val active: Boolean)

@Serializable
data class IfMediaParams(val playing: Boolean)

enum class DndUntil { EVENT_END, DURATION, MANUAL }

@Serializable
data class DndOnParams(
    val until: DndUntil,
    /** Only used with [DndUntil.DURATION]. */
    val minutes: Int = 60,
)

@Serializable
data object DndOffParams

@Serializable
data class AppOpenParams(val packageName: String, val label: String)

@Serializable
data class MediaControlParams(
    val play: Boolean,
    /** Null = whichever app played last. */
    val packageName: String? = null,
)

enum class ButtonKind { APP, LINK, MESSAGE }

@Serializable
data class NotifyButton(
    val label: String,
    val kind: ButtonKind,
    /** Package name, link or message text, depending on [kind]. */
    val value: String,
)

@Serializable
data class NotifyParams(val title: String, val text: String, val buttons: List<NotifyButton> = emptyList())

@Serializable
data class MessageParams(val text: String)

@Serializable
data class WaitParams(val seconds: Int)

object Blocks {
    val calendarEvent = BlockDef("calendar.event", 1, BlockKind.TRIGGER, CalendarEventParams.serializer(),
        provides = EventKind.CALENDAR, isValid = { it.leadMinutes in durationRange })
    val timeDaily = BlockDef("time.daily", 1, BlockKind.TRIGGER, DailyParams.serializer(),
        isValid = { it.minuteOfDay in minuteOfDayRange && it.weekdays.isNotEmpty() })
    val contactBirthday = BlockDef("contact.birthday", 1, BlockKind.TRIGGER, BirthdayParams.serializer(),
        provides = EventKind.CONTACT, isValid = { it.minuteOfDay in minuteOfDayRange })
    val bluetoothDevice = BlockDef("bluetooth.device", 1, BlockKind.TRIGGER, BluetoothParams.serializer(),
        provides = EventKind.DEVICE, isValid = { it.address.isNotBlank() })
    val wifiNetwork = BlockDef("wifi.network", 1, BlockKind.TRIGGER, WifiParams.serializer(),
        provides = EventKind.NETWORK, isValid = { it.ssid.isNotEmpty() })
    val manual = BlockDef("manual", 1, BlockKind.TRIGGER, ManualParams.serializer())

    val ifTime = BlockDef("if.time", 1, BlockKind.CONDITION, IfTimeParams.serializer(),
        isValid = { it.fromMinute in minuteOfDayRange && it.toMinute in minuteOfDayRange && it.weekdays.isNotEmpty() })
    val ifCalendar = BlockDef("if.calendar", 1, BlockKind.CONDITION, IfCalendarParams.serializer(),
        needs = { EventKind.CALENDAR }, isValid = { it.calendars.isNotEmpty() })
    val ifLocation = BlockDef("if.location", 1, BlockKind.CONDITION, IfLocationParams.serializer(),
        needs = { EventKind.CALENDAR })
    val ifWifi = BlockDef("if.wifi", 1, BlockKind.CONDITION, IfWifiParams.serializer(),
        isValid = { it.ssid.isNotEmpty() })
    val ifDnd = BlockDef("if.dnd", 1, BlockKind.CONDITION, IfDndParams.serializer())
    val ifMedia = BlockDef("if.media", 1, BlockKind.CONDITION, IfMediaParams.serializer())

    val dndOn = BlockDef("dnd.on", 1, BlockKind.ACTION, DndOnParams.serializer(),
        needs = { if (it.until == DndUntil.EVENT_END) EventKind.CALENDAR else EventKind.NONE },
        isValid = { it.minutes in durationRange })
    val dndOff = BlockDef("dnd.off", 1, BlockKind.ACTION, DndOffParams.serializer())
    val appOpen = BlockDef("app.open", 1, BlockKind.ACTION, AppOpenParams.serializer(),
        isValid = { it.packageName.isNotBlank() })
    val mediaControl = BlockDef("media.control", 1, BlockKind.ACTION, MediaControlParams.serializer(),
        isValid = { it.packageName?.isBlank() != true })
    val notify = BlockDef("notify", 1, BlockKind.ACTION, NotifyParams.serializer(), isValid = { p ->
        (p.title.isNotBlank() || p.text.isNotBlank()) && p.buttons.size <= 3 &&
            p.buttons.all { it.label.isNotBlank() && it.value.isNotBlank() }
    })
    val messagePrepare = BlockDef("message.prepare", 1, BlockKind.ACTION, MessageParams.serializer())
    val wait = BlockDef("wait", 1, BlockKind.ACTION, WaitParams.serializer(), isValid = { it.seconds in 1..60 })
}
