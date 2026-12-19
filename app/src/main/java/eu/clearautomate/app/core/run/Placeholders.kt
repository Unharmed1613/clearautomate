package eu.clearautomate.app.core.run

import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventKind
import eu.clearautomate.app.core.plan.firstName
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Stored in texts as {{key}}, whatever the language; the app shows them by name. */
enum class Placeholder(val kind: EventKind) {
    FIRST_NAME(EventKind.CONTACT),
    FULL_NAME(EventKind.CONTACT),
    EVENT(EventKind.CALENDAR),
    PLACE(EventKind.CALENDAR),
    START(EventKind.CALENDAR),
    END(EventKind.CALENDAR),
    DEVICE(EventKind.DEVICE),
    NETWORK(EventKind.NETWORK);

    val key: String = name.lowercase(Locale.ROOT)
}

private val placeholders = Placeholder.entries.associateBy { it.key }
private val pattern = Regex("""\{\{(\w+)\}\}""")

/** Only those that every trigger of the macro can fill. */
fun offeredPlaceholders(triggers: List<EventKind>): Set<Placeholder> =
    Placeholder.entries.filterTo(mutableSetOf()) { placeholder ->
        triggers.isNotEmpty() && triggers.all { it == placeholder.kind }
    }

/** A placeholder without a value becomes empty. Values are not searched for placeholders again. */
fun fill(text: String, event: EventData, zone: ZoneId, locale: Locale): String {
    fun time(millis: Long) =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(Instant.ofEpochMilli(millis).atZone(zone))

    fun value(placeholder: Placeholder): String? = when (placeholder) {
        Placeholder.FIRST_NAME -> (event as? EventData.Birthday)?.let { firstName(it.fullName) }
        Placeholder.FULL_NAME -> (event as? EventData.Birthday)?.fullName
        Placeholder.EVENT -> (event as? EventData.Calendar)?.title
        Placeholder.PLACE -> (event as? EventData.Calendar)?.location
        Placeholder.START -> (event as? EventData.Calendar)?.let { time(it.ref.begin) }
        Placeholder.END -> (event as? EventData.Calendar)?.let { time(it.end) }
        Placeholder.DEVICE -> (event as? EventData.Device)?.name
        Placeholder.NETWORK -> (event as? EventData.Network)?.ssid
    }
    return pattern.replace(text) { match ->
        placeholders[match.groupValues[1]]?.let { value(it).orEmpty() } ?: match.value
    }
}
