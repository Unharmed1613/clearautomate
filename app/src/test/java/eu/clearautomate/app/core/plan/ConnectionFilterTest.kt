package eu.clearautomate.app.core.plan

import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionFilterTest {
    private val filter = ConnectionFilter()
    private fun at(second: Long): Instant = Instant.ofEpochSecond(1_000_000 + second)

    @Test fun firstConnectionIsNew() = assertTrue(filter.onConnected("car", at(0)))

    @Test fun shortDropIsNotANewConnection() {
        filter.onDisconnected("car", at(0))
        assertFalse(filter.onConnected("car", at(119)))
        filter.onDisconnected("car", at(200))
        assertTrue(filter.onConnected("car", at(320)))
    }

    @Test fun sameConnectionReportedTwiceCountsOnce() {
        assertTrue(filter.onConnected("car", at(0)))
        assertFalse(filter.onConnected("car", at(1)))
    }

    @Test fun devicesDoNotAffectEachOther() {
        filter.onDisconnected("car", at(0))
        assertTrue(filter.onConnected("headphones", at(1)))
    }

    @Test fun clockSetBackDoesNotBlock() {
        filter.onDisconnected("car", at(5000))
        assertTrue(filter.onConnected("car", at(0)))
    }

    @Test fun stateCanBeStoredAndRestored() {
        filter.onDisconnected("car", at(0))
        assertFalse(ConnectionFilter(known = filter.known).onConnected("car", at(60)))
    }

    @Test fun connectionThatNeverDroppedIsNotNewWhenReportedAgain() {
        filter.onConnected("home", at(0))
        assertFalse(filter.onConnected("home", at(600)))
    }

    @Test fun existingConnectionFoundAtStartIsNotNew() {
        filter.sync(setOf("home"), at(0))
        assertFalse(filter.onConnected("home", at(600)))
    }

    @Test fun missedDisconnectIsRepairedBySync() {
        filter.onConnected("car", at(0))
        filter.sync(emptySet(), at(1000))
        assertTrue(filter.onConnected("car", at(1120)))
    }

    @Test fun syncDoesNotRestartTheGap() {
        filter.onDisconnected("car", at(0))
        filter.sync(emptySet(), at(100))
        assertTrue(filter.onConnected("car", at(120)))
    }
}
