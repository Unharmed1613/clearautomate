package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.EventData
import java.time.LocalDate
import java.time.MonthDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BirthdaysTest {
    private fun contact(raw: String, key: String = "k1") = ContactBirthday(key, "Anna Muster", "+49 30 000000", raw)
    private fun on(day: String, vararg contacts: ContactBirthday) =
        birthdaysOn(LocalDate.parse(day), contacts.toList()).map { it.contactKey }

    @Test fun birthdayIsFoundWithAndWithoutYear() {
        assertEquals(MonthDay.of(5, 4), parseBirthday("1990-05-04"))
        assertEquals(MonthDay.of(5, 4), parseBirthday("--05-04"))
        assertEquals(listOf(EventData.Birthday("k1", "Anna Muster", "+49 30 000000")),
            birthdaysOn(LocalDate.parse("2027-05-04"), listOf(contact("1990-05-04"))))
        assertEquals(emptyList<String>(), on("2027-05-05", contact("1990-05-04")))
    }

    @Test fun leapDayBirthdayFallsOnFeb28InOtherYears() {
        val leap = contact("--02-29")
        assertEquals(listOf("k1"), on("2027-02-28", leap))
        assertEquals(emptyList<String>(), on("2028-02-28", leap))
        assertEquals(listOf("k1"), on("2028-02-29", leap))
    }

    @Test fun unreadableBirthdayIsSkipped() {
        for (raw in listOf("", "04.05.1990", "--13-40", "1990-02-30", "soon")) assertNull(raw, parseBirthday(raw))
        assertEquals(listOf("k2"), on("2027-05-04", contact("04.05.1990"), contact("--05-04", "k2")))
    }

    @Test fun contactWithTwoEntriesIsReportedOnce() =
        assertEquals(listOf("k1"), on("2027-05-04", contact("1990-05-04"), contact("--05-04")))

    @Test fun firstNameIsTheFirstWord() {
        assertEquals("Anna", firstName("  Anna Maria Muster "))
        assertEquals("", firstName(""))
    }
}
