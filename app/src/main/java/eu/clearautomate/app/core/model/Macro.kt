package eu.clearautomate.app.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** A block as it is stored. Kept as raw JSON, so blocks this version does not know survive. */
@Serializable
data class BlockRef(val type: String, val version: Int, val params: JsonObject)

@Serializable
data class Macro(
    val id: String,
    val name: String,
    val enabled: Boolean,
    /** Any one of them starts the macro. */
    val triggers: List<BlockRef>,
    /** All of them must hold at that moment. */
    val conditions: List<BlockRef>,
    /** Run in order. */
    val actions: List<BlockRef>,
)

/** What a trigger knows about the event that started the macro. */
enum class EventKind { NONE, CALENDAR, CONTACT, DEVICE, NETWORK }

/** Names a calendar without its id: ids change between phones. */
@Serializable
data class CalendarRef(val account: String, val name: String)

/**
 * One instance of a calendar event; [begin] in epoch millis tells the instances of a series apart.
 * [seriesId]: ORIGINAL_ID if Android has one, otherwise EVENT_ID. An instance edited on its own gets a new EVENT_ID,
 * but must count as the same event.
 */
@Serializable
data class EventRef(val seriesId: Long, val begin: Long)

sealed interface EventData {
    /** Android reports all-day events in UTC; convert begin and end with allDayToLocal first. */
    data class Calendar(
        val ref: EventRef,
        val calendar: CalendarRef,
        val title: String,
        val location: String,
        /** Epoch millis. */
        val end: Long,
        val allDay: Boolean,
    ) : EventData

    data class Birthday(val contactKey: String, val fullName: String, val phone: String?) : EventData
    data class Device(val name: String) : EventData
    data class Network(val ssid: String) : EventData
    data object None : EventData
}
