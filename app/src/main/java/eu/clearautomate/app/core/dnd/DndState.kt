package eu.clearautomate.app.core.dnd

import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.EventRef
import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable

/** Why Do Not Disturb is on. Times in epoch millis. */
@Serializable
sealed interface DndReason {
    val macroId: String

    @Serializable
    data class Event(override val macroId: String, val ref: EventRef, val end: Long) : DndReason

    @Serializable
    data class Until(override val macroId: String, val at: Long) : DndReason

    @Serializable
    data class Manual(override val macroId: String) : DndReason
}

private val SILENCE_KEPT = Duration.ofDays(2)

/** The mode is on as long as at least one reason holds. Stored, so it survives a restart. */
@Serializable
data class DndState(
    val reasons: Set<DndReason> = emptySet(),
    /** Events the mode was switched off for; they do not switch it on again. */
    val silenced: Set<EventRef> = emptySet(),
    /** Reasons whose event is not in the calendar right now. They do not count, but hold again if it comes back. */
    val missing: Set<DndReason.Event> = emptySet(),
) {
    /** Ignored if its event is silenced. The same event again only updates the end. */
    fun add(reason: DndReason): DndState {
        if (reason !is DndReason.Event) return copy(reasons = reasons + reason)
        if (reason.ref in silenced) return this
        val others = reasons.filterNot { it is DndReason.Event && it.macroId == reason.macroId && it.ref == reason.ref }
        return copy(
            reasons = others.toSet() + reason,
            missing = missing.filterTo(mutableSetOf()) { it.macroId != reason.macroId || it.ref != reason.ref },
        )
    }

    /** Switched off, by a macro or by hand: clears all reasons and silences their events. */
    fun off(): DndState =
        DndState(silenced = silenced + (reasons.filterIsInstance<DndReason.Event>() + missing).map { it.ref })

    /** Switch the macro off first, so a run in progress cannot add a reason afterwards. */
    fun withoutMacro(macroId: String): DndState = copy(
        reasons = reasons.filterTo(mutableSetOf()) { it.macroId != macroId },
        missing = missing.filterTo(mutableSetOf()) { it.macroId != macroId },
    )

    /**
     * Follows the calendar and drops what is over.
     * [events]: all instances that are running or begin within a day, whatever the triggers ignore.
     */
    fun refresh(events: List<EventData.Calendar>, now: Instant): DndState {
        val listed = events.mapTo(HashSet()) { it.ref }
        val (byEvent, others) = (reasons + missing).partition { it is DndReason.Event }
        val found = mutableSetOf<DndReason>()
        val lost = mutableSetOf<DndReason.Event>()
        for (reason in byEvent.filterIsInstance<DndReason.Event>()) {
            val event = events.current(reason.ref, now)
            when {
                event != null -> found += reason.copy(ref = event.ref, end = event.end)
                reason.ref !in listed && reason.holds(now) -> lost += reason
            }
        }
        val keepSince = (now - SILENCE_KEPT).toEpochMilli()
        return DndState(
            reasons = found + others.filter { it.holds(now) },
            silenced = silenced.mapNotNullTo(mutableSetOf()) { ref ->
                events.current(ref, now)?.ref ?: ref.takeIf { it !in listed && it.begin >= keepSince }
            },
            missing = lost,
        )
    }

    fun isOn(now: Instant): Boolean = reasons.any { it.holds(now) }

    /** When the mode goes off by itself; null = off, or on without an end. */
    fun nextChange(now: Instant): Instant? {
        val ends = reasons.filter { it.holds(now) }.map { it.endsAt() ?: return null }
        return ends.maxOrNull()?.let(Instant::ofEpochMilli)
    }
}

private fun DndReason.endsAt(): Long? = when (this) {
    is DndReason.Event -> end
    is DndReason.Until -> at
    is DndReason.Manual -> null
}

private fun DndReason.holds(now: Instant): Boolean = endsAt().let { it == null || now.toEpochMilli() < it }

/** The event behind [ref] unless it is over. If its begin changed: the instance running now, if there is one. */
private fun List<EventData.Calendar>.current(ref: EventRef, now: Instant): EventData.Calendar? {
    val millis = now.toEpochMilli()
    firstOrNull { it.ref == ref }?.let { return it.takeIf { event -> millis < event.end } }
    return firstOrNull { it.ref.seriesId == ref.seriesId && it.ref.begin <= millis && millis < it.end }
}
