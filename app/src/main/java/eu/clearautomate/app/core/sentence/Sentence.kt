package eu.clearautomate.app.core.sentence

import eu.clearautomate.app.core.model.BlockKind

/** What one block adds to the sentence. Braces in [text] mark the tappable words; build it with [phraseText]. */
data class Phrase(val text: String, val kind: BlockKind, val index: Int)

/** [or], [and] and [comma] include their spaces. [more] describes the actions left out, e.g. "6 more steps". */
data class Connectors(
    val sentence: String,
    val sentenceWithIf: String,
    /** Several triggers and conditions: makes clear that the conditions apply to every trigger. */
    val sentenceWithOrIf: String,
    val or: String,
    val and: String,
    val comma: String,
    val more: (Int) -> String,
)

/** A piece of the finished sentence; [kind] and [index] name the block to open, null = plain text. */
data class Part(val text: String, val kind: BlockKind?, val index: Int?)

private val placeholder = Regex("""%(\d)\$[sd]""")

/** Fills a phrase from strings.xml. Values keep their own braces, they never become tappable marks. */
fun phraseText(template: String, vararg args: Any): String = placeholder.replace(template) { match ->
    args[match.groupValues[1].toInt() - 1].toString().replace(Regex("""[\\{}]""")) { "\\" + it.value }
}

/**
 * Empty while a trigger or an action is missing.
 * [maxActions] lets the screen shorten the sentence until it fits four lines; at least one action is shown.
 */
fun buildSentence(
    triggers: List<Phrase>,
    conditions: List<Phrase>,
    actions: List<Phrase>,
    connectors: Connectors,
    maxActions: Int = Int.MAX_VALUE,
): List<Part> {
    if (triggers.isEmpty() || actions.isEmpty()) return emptyList()
    val shown = actions.take(maxActions.coerceAtLeast(1)).map(::parts)
    val left = actions.size - shown.size
    val steps = if (left == 0) shown else shown + listOf(listOf(plain(connectors.more(left))))

    val slots = listOfNotNull(
        triggers.map(::parts).join(connectors.or, connectors.or),
        conditions.takeIf { it.isNotEmpty() }?.map(::parts)?.join(connectors.and, connectors.and),
        steps.join(connectors.comma, connectors.and),
    )
    val template = when {
        conditions.isEmpty() -> connectors.sentence
        triggers.size == 1 -> connectors.sentenceWithIf
        else -> connectors.sentenceWithOrIf
    }
    return merge(fillSlots(template, slots))
}

private fun plain(text: String) = Part(text, null, null)

private fun List<List<Part>>.join(separator: String, last: String): List<Part> = flatMapIndexed { index, parts ->
    when (index) {
        0 -> parts
        lastIndex -> listOf(plain(last)) + parts
        else -> listOf(plain(separator)) + parts
    }
}

private fun fillSlots(template: String, slots: List<List<Part>>): List<Part> = buildList {
    var end = 0
    for (match in placeholder.findAll(template)) {
        add(plain(template.substring(end, match.range.first)))
        addAll(slots[match.groupValues[1].toInt() - 1])
        end = match.range.last + 1
    }
    add(plain(template.substring(end)))
}

private fun parts(phrase: Phrase): List<Part> = buildList {
    val text = StringBuilder()
    fun flush(tappable: Boolean) {
        if (text.isEmpty()) return
        add(if (tappable) Part(text.toString(), phrase.kind, phrase.index) else plain(text.toString()))
        text.clear()
    }
    var escaped = false
    for (char in phrase.text) {
        when {
            escaped -> { text.append(char); escaped = false }
            char == '\\' -> escaped = true
            char == '{' -> flush(tappable = false)
            char == '}' -> flush(tappable = true)
            else -> text.append(char)
        }
    }
    flush(tappable = false)
}

/** Joins neighbouring plain parts. */
private fun merge(parts: List<Part>): List<Part> = parts.fold(mutableListOf()) { merged, part ->
    val last = merged.lastOrNull()
    when {
        part.text.isEmpty() -> Unit
        last != null && last.kind == null && part.kind == null -> merged[merged.lastIndex] = plain(last.text + part.text)
        else -> merged += part
    }
    merged
}
