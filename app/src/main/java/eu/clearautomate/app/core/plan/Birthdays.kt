package eu.clearautomate.app.core.plan

import eu.clearautomate.app.core.model.EventData
import java.time.DateTimeException
import java.time.LocalDate
import java.time.MonthDay

/** [raw]: the date as Android stores it. */
data class ContactBirthday(val contactKey: String, val fullName: String, val phone: String?, val raw: String)

private val birthdayFormat = Regex("""(?:\d{4}|-)-(\d{2})-(\d{2})""")

/** Reads "1990-05-04" and "--05-04"; anything else is null. */
fun parseBirthday(raw: String): MonthDay? {
    val (month, day) = birthdayFormat.matchEntire(raw)?.destructured ?: return null
    return try {
        MonthDay.of(month.toInt(), day.toInt())
    } catch (_: DateTimeException) {
        null
    }
}

/** In years without one, 29 February counts as 28 February. */
fun birthdaysOn(day: LocalDate, contacts: List<ContactBirthday>): List<EventData.Birthday> =
    contacts.filter { parseBirthday(it.raw)?.atYear(day.year) == day }
        .distinctBy { it.contactKey }
        .map { EventData.Birthday(it.contactKey, it.fullName, it.phone) }

fun firstName(fullName: String): String = fullName.trim().split(Regex("\\s+")).first()
