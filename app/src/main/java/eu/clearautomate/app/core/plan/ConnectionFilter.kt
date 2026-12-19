package eu.clearautomate.app.core.plan

import java.time.Duration
import java.time.Instant

/**
 * Sorts out short drops and connections that are reported twice.
 * Store [lastSeen] and pass it in again: the app may be started anew for every event.
 */
class ConnectionFilter(
    private val minGap: Duration = Duration.ofMinutes(2),
    lastSeen: Map<String, Instant> = emptyMap(),
) {
    private val seen = lastSeen.toMutableMap()
    val lastSeen: Map<String, Instant> get() = seen.toMap()

    fun onDisconnected(id: String, at: Instant) {
        seen[id] = at
    }

    /** True if this is a new connection. */
    fun onConnected(id: String, at: Instant): Boolean {
        val last = seen.put(id, at) ?: return true
        // A negative gap means the clock was set back.
        return Duration.between(last, at).let { it.isNegative || it >= minGap }
    }
}
