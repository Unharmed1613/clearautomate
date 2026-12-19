package eu.clearautomate.app.core.plan

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class AllDayTest {
    private fun localMidnight(utc: String, zone: String) =
        Instant.ofEpochMilli(allDayToLocal(Instant.parse(utc).toEpochMilli(), ZoneId.of(zone))).toString()

    @Test fun allDayEventsBeginAtLocalMidnight() {
        assertEquals("2027-01-09T23:00:00Z", localMidnight("2027-01-10T00:00:00Z", "Europe/Berlin"))
        assertEquals("2027-07-09T22:00:00Z", localMidnight("2027-07-10T00:00:00Z", "Europe/Berlin"))
        assertEquals("2027-01-10T05:00:00Z", localMidnight("2027-01-10T00:00:00Z", "America/New_York"))
    }
}
