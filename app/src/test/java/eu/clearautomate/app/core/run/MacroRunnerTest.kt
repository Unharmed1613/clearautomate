package eu.clearautomate.app.core.run

import kotlinx.coroutines.withTimeout
import eu.clearautomate.app.core.model.BlockKind
import eu.clearautomate.app.core.model.BlockRef
import eu.clearautomate.app.core.model.BlockRegistry
import eu.clearautomate.app.core.model.Blocks
import eu.clearautomate.app.core.model.EventData
import eu.clearautomate.app.core.model.IfDndParams
import eu.clearautomate.app.core.model.IfMediaParams
import eu.clearautomate.app.core.model.WaitParams
import eu.clearautomate.app.core.model.macroOf
import java.time.Duration
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MacroRunnerTest {
    private val now = Instant.parse("2027-01-10T12:00:00Z")
    private val entries = mutableListOf<LogEntry>()
    private val done = mutableListOf<String>()

    /** Waits as long as the block says; the steps show up in [done]. */
    private var action: suspend (seconds: Int, macroId: String, test: Boolean) -> ActionResult = { seconds, macroId, _ ->
        done += "$macroId start $seconds"
        delay(seconds * 1000L)
        done += "$macroId end $seconds"
        ActionResult.Done
    }
    private var condition: suspend (Any) -> Boolean = { true }
    private val disabled = mutableSetOf<String>()

    private val runner = MacroRunner(
        checker = object : ConditionChecker {
            override suspend fun holds(params: Any, event: EventData) = condition(params)
        },
        executor = object : ActionExecutor {
            override suspend fun run(params: Any, event: EventData, macroId: String, test: Boolean) =
                action((params as WaitParams).seconds, macroId, test)
        },
        log = object : RunLog {
            override suspend fun add(entry: LogEntry) { entries += entry }
        },
        isEnabled = { it !in disabled },
        now = { now },
    )

    private fun wait(seconds: Int) = BlockRegistry.ref(Blocks.wait, WaitParams(seconds))
    private fun macro(vararg actions: BlockRef, id: String = "m1", conditions: List<BlockRef> = emptyList()) =
        macroOf(actions = actions.toList(), conditions = conditions, id = id)

    private fun entry(outcome: Outcome, kind: BlockKind? = null, index: Int? = null, reason: String? = null, trigger: Int? = 0) =
        LogEntry("m1", "Test", now, trigger, outcome, kind, index, reason)

    @Test fun actionsRunInOrder() = runTest {
        runner.run(macro(wait(2), wait(1)), 0, EventData.None)
        assertEquals(listOf("m1 start 2", "m1 end 2", "m1 start 1", "m1 end 1"), done)
        assertEquals(listOf(entry(Outcome.RAN)), entries)
    }

    @Test fun failingActionDoesNotStopTheRest() = runTest {
        action = { seconds, _, _ ->
            done += "$seconds"
            if (seconds < 3) ActionResult.Failed("no access $seconds") else ActionResult.Done
        }
        runner.run(macro(wait(5), wait(1), wait(2), wait(6)), 0, EventData.None)
        assertEquals(listOf("5", "1", "2", "6"), done)
        assertEquals(listOf(entry(Outcome.RAN_WITH_ERRORS, BlockKind.ACTION, 1, "no access 1")), entries)
    }

    @Test fun exceptionInAnActionCountsAsFailure() = runTest {
        action = { seconds, _, _ -> if (seconds == 1) throw IllegalStateException("Dinner with Anna") else ActionResult.Done }
        runner.run(macro(wait(1), wait(2)), 0, EventData.None)
        assertEquals(listOf(entry(Outcome.RAN_WITH_ERRORS, BlockKind.ACTION, 0, "IllegalStateException")), entries)
    }

    @Test fun cancellationIsNotSwallowed() {
        action = { _, _, _ -> throw CancellationException("stopped") }
        assertThrows(CancellationException::class.java) {
            kotlinx.coroutines.runBlocking { runner.run(macro(wait(1)), 0, EventData.None) }
        }
        assertEquals(emptyList<LogEntry>(), entries)
    }

    @Test fun unknownActionCountsAsFailure() = runTest {
        runner.run(macro(BlockRef("future.block", 1, JsonObject(emptyMap())), wait(1)), 0, EventData.None)
        assertEquals(listOf("m1 start 1", "m1 end 1"), done)
        assertEquals(Outcome.RAN_WITH_ERRORS to 0, entries.single().let { it.outcome to it.blockIndex })
    }

    private val conditions = listOf(BlockRegistry.ref(Blocks.ifDnd, IfDndParams(false)),
        BlockRegistry.ref(Blocks.ifMedia, IfMediaParams(false)))

    @Test fun firstUnmetConditionIsLoggedAndNothingRuns() = runTest {
        condition = { it !is IfMediaParams }
        runner.run(macro(wait(1), conditions = conditions), 0, EventData.None)
        assertEquals(emptyList<String>(), done)
        assertEquals(listOf(entry(Outcome.CONDITION_NOT_MET, BlockKind.CONDITION, 1)), entries)
    }

    @Test fun conditionThatCannotBeCheckedIsNotMet() = runTest {
        condition = { throw SecurityException("secret") }
        runner.run(macro(wait(1), conditions = conditions), 0, EventData.None)
        assertEquals(listOf(entry(Outcome.CONDITION_NOT_MET, BlockKind.CONDITION, 0, "SecurityException")), entries)
    }

    @Test fun secondRunOfTheSameMacroWaits() = runTest {
        val macro = macro(wait(2), wait(1))
        repeat(2) { launch { runner.run(macro, 0, EventData.None) } }
        testScheduler.advanceUntilIdle()
        val once = listOf("m1 start 2", "m1 end 2", "m1 start 1", "m1 end 1")
        assertEquals(once + once, done)
        assertEquals(6000, currentTime)
    }

    @Test fun conditionsAreCheckedWhenTriggeredNotAfterWaiting() = runTest {
        condition = { currentTime < 1000 }
        repeat(2) { launch { runner.run(macro(wait(2), conditions = conditions), 0, EventData.None) } }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(Outcome.RAN, Outcome.RAN), entries.map { it.outcome })
    }

    @Test fun differentMacrosRunSideBySide() = runTest {
        launch { runner.run(macro(wait(2)), 0, EventData.None) }
        launch { runner.run(macro(wait(1), id = "m2"), 0, EventData.None) }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("m1 start 2", "m2 start 1", "m2 end 1", "m1 end 2"), done)
    }

    @Test fun testSkipsConditionsAndMarksActionsAsTest() = runTest {
        condition = { false }
        action = { _, _, test -> done += "test=$test"; ActionResult.Done }
        runner.test(macro(wait(1), conditions = conditions), EventData.None)
        assertEquals(listOf("test=true"), done)
        assertEquals(listOf(entry(Outcome.TESTED, trigger = null)), entries)
    }

    @Test fun failedTestNamesTheAction() = runTest {
        action = { _, _, _ -> ActionResult.Failed("no access") }
        runner.test(macro(wait(1)), EventData.None)
        assertEquals(listOf(entry(Outcome.TESTED, BlockKind.ACTION, 0, "no access", trigger = null)), entries)
    }

    @Test fun pruneKeepsThirtyDaysAndFiveHundred() {
        fun entryAt(age: Duration) = entry(Outcome.RAN).copy(at = now - age)
        val month = Duration.ofDays(30)
        assertEquals(listOf(entryAt(month)), prune(listOf(entryAt(month), entryAt(month.plusSeconds(1))), now))
        val many = (1..600L).map { entryAt(Duration.ofMinutes(it)) }
        assertEquals(many.take(500), prune(many.shuffled(), now))
    }

    @Test fun timeoutInAnActionCountsAsFailure() = runTest {
        action = { seconds, _, _ ->
            if (seconds == 1) withTimeout(10) { delay(1000) }
            done += "$seconds"
            ActionResult.Done
        }
        runner.run(macro(wait(1), wait(2)), 0, EventData.None)
        assertEquals(listOf("2"), done)
        assertEquals(listOf(entry(Outcome.RAN_WITH_ERRORS, BlockKind.ACTION, 0, "TimeoutCancellationException")), entries)
    }

    @Test fun timeoutInAConditionCountsAsNotMet() = runTest {
        condition = { withTimeout(10) { delay(1000) }; true }
        runner.run(macro(wait(1), conditions = conditions), 0, EventData.None)
        assertEquals(Outcome.CONDITION_NOT_MET to 0, entries.single().let { it.outcome to it.blockIndex })
    }

    @Test fun macroSwitchedOffWhileRunningStopsBeforeTheNextAction() = runTest {
        launch { runner.run(macro(wait(2), wait(1)), 0, EventData.None) }
        launch { delay(1000); disabled += "m1" }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("m1 start 2", "m1 end 2"), done)
        assertEquals(listOf(entry(Outcome.STOPPED, BlockKind.ACTION, 1)), entries)
    }

    @Test fun queuedRunOfASwitchedOffMacroDoesNotStart() = runTest {
        repeat(2) { launch { runner.run(macro(wait(2)), 0, EventData.None) } }
        launch { delay(1000); disabled += "m1" }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("m1 start 2", "m1 end 2"), done)
        assertEquals(listOf(Outcome.RAN, Outcome.STOPPED), entries.map { it.outcome })
    }

    @Test fun switchedOffMacroCanBeTested() = runTest {
        disabled += "m1"
        runner.test(macro(wait(1)), EventData.None)
        assertEquals(listOf("m1 start 1", "m1 end 1"), done)
    }
}
