package eu.clearautomate.app.core.run

import eu.clearautomate.app.core.model.CalendarRef
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventKind
import eu.clearautomate.app.core.model.EventRef
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceholdersTest {
    private val berlin = ZoneId.of("Europe/Berlin")
    private fun event(title: String = "Dentist", location: String = "Main St 1") = EventData.Calendar(
        EventRef(1, Instant.parse("2027-01-10T14:00:00Z").toEpochMilli()), CalendarRef("a", "Work"), title, location,
        Instant.parse("2027-01-10T15:30:00Z").toEpochMilli(), false)

    private fun fill(text: String, event: EventData) = fill(text, event, berlin, Locale.GERMANY)

    @Test fun onlySharedPlaceholdersAreOffered() {
        val calendar = setOf(Placeholder.EVENT, Placeholder.PLACE, Placeholder.START, Placeholder.END)
        assertEquals(calendar, offeredPlaceholders(listOf(EventKind.CALENDAR)))
        assertEquals(calendar, offeredPlaceholders(listOf(EventKind.CALENDAR, EventKind.CALENDAR)))
        assertEquals(setOf(Placeholder.FIRST_NAME, Placeholder.FULL_NAME), offeredPlaceholders(listOf(EventKind.CONTACT)))
        assertEquals(emptySet<Placeholder>(), offeredPlaceholders(listOf(EventKind.CALENDAR, EventKind.NONE)))
        assertEquals(emptySet<Placeholder>(), offeredPlaceholders(emptyList()))
    }

    @Test fun valuesAreFilledIn() {
        assertEquals("Dentist, Main St 1, 15:00 to 16:30",
            fill("{{event}}, {{place}}, {{start}} to {{end}}", event()))
        assertEquals("Hi Anna (Anna Muster)",
            fill("Hi {{first_name}} ({{full_name}})", EventData.Birthday("k", "Anna Muster", null)))
        assertEquals("Car / Example", fill("{{device}}", EventData.Device("Car")) + " / " +
            fill("{{network}}", EventData.Network("Example")))
    }

    @Test fun missingValueBecomesEmpty() {
        assertEquals("Ort: ", fill("Ort: {{place}}", event(location = "")))
        assertEquals("Hi !", fill("Hi {{first_name}}!", EventData.None))
    }

    @Test fun placeholderInsideAValueIsNotFilledAgain() =
        assertEquals("{{place}} \$1", fill("{{event}}", event(title = "{{place}} \$1")))

    @Test fun otherBracesStay() = assertEquals("{{x}} {first_name}", fill("{{x}} {first_name}", event()))
}
