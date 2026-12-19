package eu.clearautomate.app.core.plan

import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable

/** [since]: epoch millis of the last change. */
@Serializable
data class Connection(val connected: Boolean, val since: Long)

/**
 * Sorts out short drops and connections that existed already.
 * Store [known] and pass it in again: the app may be started anew for every event.
 */
class ConnectionFilter(
    private val minGap: Duration = Duration.ofMinutes(2),
    known: Map<String, Connection> = emptyMap(),
) {
    private val connections = known.toMutableMap()
    val known: Map<String, Connection> get() = connections.toMap()

    fun onDisconnected(id: String, at: Instant) {
        connections[id] = Connection(false, at.toEpochMilli())
    }

    /** True if this is a new connection. */
    fun onConnected(id: String, at: Instant): Boolean {
        val last = connections.put(id, Connection(true, at.toEpochMilli())) ?: return true
        if (last.connected) return false
        // A negative gap means the clock was set back.
        return Duration.ofMillis(at.toEpochMilli() - last.since).let { it.isNegative || it >= minGap }
    }

    /**
     * Takes over what is really connected, without triggering anything. Call it when the app starts, after a reboot
     * and when a macro is switched on: otherwise a disconnect the app missed would block that device for good.
     */
    fun sync(connected: Set<String>, at: Instant) {
        for (id in connections.keys + connected) {
            if (connections[id]?.connected != (id in connected)) {
                connections[id] = Connection(id in connected, at.toEpochMilli())
            }
        }
    }
}
