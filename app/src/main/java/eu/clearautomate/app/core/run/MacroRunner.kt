package eu.clearautomate.app.core.run

import eu.clearautomate.app.core.model.BlockKind
import eu.clearautomate.app.core.model.BlockRegistry
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.Macro
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ConditionChecker {
    /** [params]: the decoded parameters of a condition block. */
    suspend fun holds(params: Any, event: EventData): Boolean
}

sealed interface ActionResult {
    data object Done : ActionResult

    /** [reason] goes into the history: never message texts, contact names or event titles. */
    data class Failed(val reason: String) : ActionResult
}

interface ActionExecutor {
    /** [test]: started with "Test"; Do Not Disturb then ends by itself after a few seconds. */
    suspend fun run(params: Any, event: EventData, macroId: String, test: Boolean): ActionResult
}

enum class Outcome { RAN, RAN_WITH_ERRORS, CONDITION_NOT_MET, MISSED, TESTED, STOPPED }

/** [blockKind] and [blockIndex] name the unmet condition, the first failed action or the action it stopped before. */
data class LogEntry(
    val macroId: String,
    val macroName: String,
    val at: Instant,
    val triggerIndex: Int?,
    val outcome: Outcome,
    val blockKind: BlockKind?,
    val blockIndex: Int?,
    val reason: String?,
)

interface RunLog {
    suspend fun add(entry: LogEntry)
}

private val KEPT_FOR = Duration.ofDays(30)
private const val KEPT_ENTRIES = 500

/** What stays in the history, newest first. */
fun prune(entries: List<LogEntry>, now: Instant): List<LogEntry> =
    entries.filter { it.at >= now - KEPT_FOR }.sortedByDescending { it.at }.take(KEPT_ENTRIES)

/** Keep one instance for the whole app: it makes runs of the same macro wait for each other. */
class MacroRunner(
    private val checker: ConditionChecker,
    private val executor: ActionExecutor,
    private val log: RunLog,
    /** Asked before every action, so a macro that was switched off or deleted stops, even while it waits. */
    private val isEnabled: suspend (macroId: String) -> Boolean,
    private val now: () -> Instant,
) {
    private val running = ConcurrentHashMap<String, Mutex>()

    private class Failure(val index: Int, val reason: String?, val stopped: Boolean = false)

    /** Conditions are checked right away; the actions wait until an earlier run of this macro is done. */
    suspend fun run(macro: Macro, triggerIndex: Int, event: EventData) {
        val at = now()
        val unmet = firstUnmet(macro, event)
        if (unmet != null) {
            log.add(entry(macro, at, triggerIndex, Outcome.CONDITION_NOT_MET, BlockKind.CONDITION, unmet))
            return
        }
        val failure = runActions(macro, event, test = false)
        val outcome = when {
            failure == null -> Outcome.RAN
            failure.stopped -> Outcome.STOPPED
            else -> Outcome.RAN_WITH_ERRORS
        }
        log.add(entry(macro, at, triggerIndex, outcome, BlockKind.ACTION, failure))
    }

    /** Runs the actions only, without trigger and conditions. */
    suspend fun test(macro: Macro, event: EventData) {
        val at = now()
        val failure = runActions(macro, event, test = true)
        log.add(entry(macro, at, null, Outcome.TESTED, BlockKind.ACTION, failure))
    }

    private suspend fun firstUnmet(macro: Macro, event: EventData): Failure? {
        macro.conditions.forEachIndexed { index, ref ->
            val params = BlockRegistry.decode(ref) ?: return Failure(index, UNKNOWN_BLOCK)
            try {
                if (!checker.holds(params, event)) return Failure(index, null)
            } catch (e: CancellationException) {
                e.rethrowUnlessOwnTimeout()
                return Failure(index, e.logName())
            } catch (e: Exception) {
                return Failure(index, e.logName())
            }
        }
        return null
    }

    /** Runs all actions even if one fails and returns the first failure, or where the macro was stopped. */
    private suspend fun runActions(macro: Macro, event: EventData, test: Boolean): Failure? =
        running.getOrPut(macro.id) { Mutex() }.withLock {
            var first: Failure? = null
            macro.actions.forEachIndexed { index, ref ->
                if (!test && !isEnabled(macro.id)) return Failure(index, null, stopped = true)
                val params = BlockRegistry.decode(ref)
                val result = try {
                    if (params == null) ActionResult.Failed(UNKNOWN_BLOCK) else executor.run(params, event, macro.id, test)
                } catch (e: CancellationException) {
                    e.rethrowUnlessOwnTimeout()
                    ActionResult.Failed(e.logName())
                } catch (e: Exception) {
                    ActionResult.Failed(e.logName())
                }
                if (result is ActionResult.Failed && first == null) first = Failure(index, result.reason)
            }
            first
        }

    private fun entry(macro: Macro, at: Instant, triggerIndex: Int?, outcome: Outcome, kind: BlockKind, failure: Failure?) =
        LogEntry(macro.id, macro.name, at, triggerIndex, outcome, failure?.let { kind }, failure?.index, failure?.reason)

    /** A timeout inside a block is a normal failure; a cancelled run must end. */
    private suspend fun CancellationException.rethrowUnlessOwnTimeout() {
        if (this !is TimeoutCancellationException) throw this
        currentCoroutineContext().ensureActive()
    }

    /** Only the type: messages of exceptions may contain names or titles. */
    private fun Exception.logName() = javaClass.simpleName

    private companion object {
        const val UNKNOWN_BLOCK = "unknown block"
    }
}
