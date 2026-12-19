package eu.clearautomate.app.core.model

enum class Problem { NO_TRIGGER, NO_ACTION, UNKNOWN_BLOCK, NEEDS_CALENDAR, EVENT_END_AT_END, BAD_VALUE }

/** [kind] and [index] name the block; both null = the macro as a whole. */
data class Finding(val kind: BlockKind?, val index: Int?, val problem: Problem)

/** Empty = the macro may be switched on. */
fun checkMacro(macro: Macro): List<Finding> = buildList {
    if (macro.triggers.isEmpty()) add(Finding(null, null, Problem.NO_TRIGGER))
    if (macro.actions.isEmpty()) add(Finding(null, null, Problem.NO_ACTION))

    val provided = macro.triggers.mapNotNull { BlockRegistry.find(it.type)?.provides }
    val triggeredAtEnd = macro.triggers.any {
        (BlockRegistry.decode(it) as? CalendarEventParams)?.point == CalendarPoint.END
    }

    fun check(kind: BlockKind, refs: List<BlockRef>) = refs.forEachIndexed { index, ref ->
        val def = BlockRegistry.find(ref.type)?.takeIf { it.kind == kind }
        val problem = if (def == null) Problem.UNKNOWN_BLOCK else problemOf(def, ref, provided, triggeredAtEnd)
        if (problem != null) add(Finding(kind, index, problem))
    }
    check(BlockKind.TRIGGER, macro.triggers)
    check(BlockKind.CONDITION, macro.conditions)
    check(BlockKind.ACTION, macro.actions)
}

private fun <P : Any> problemOf(
    def: BlockDef<P>,
    ref: BlockRef,
    provided: List<EventKind>,
    triggeredAtEnd: Boolean,
): Problem? {
    val params = BlockRegistry.decode(def, ref) ?: return Problem.UNKNOWN_BLOCK
    return when {
        !def.isValid(params) -> Problem.BAD_VALUE
        def.needs(params) == EventKind.CALENDAR && provided.any { it != EventKind.CALENDAR } -> Problem.NEEDS_CALENDAR
        params is DndOnParams && params.until == DndUntil.EVENT_END && triggeredAtEnd -> Problem.EVENT_END_AT_END
        else -> null
    }
}
