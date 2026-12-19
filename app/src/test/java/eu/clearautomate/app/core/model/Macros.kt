package eu.clearautomate.app.core.model

/** Short ways to build macros in tests. */
fun macroOf(
    triggers: List<BlockRef> = listOf(BlockRegistry.ref(Blocks.manual, ManualParams)),
    conditions: List<BlockRef> = emptyList(),
    actions: List<BlockRef> = listOf(BlockRegistry.ref(Blocks.dndOff, DndOffParams)),
    id: String = "m1",
    enabled: Boolean = true,
) = Macro(id, "Test", enabled, triggers, conditions, actions)
