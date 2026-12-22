package com.breatheonline.breathe.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

private val LIST_ITEM = Regex("""^\s*[-*•]\s+""")
private val HEADING = Regex("""^\s*#{1,6}\s+""")
private val BOLD = Regex("""\*\*(.+?)\*\*|__(.+?)__""")
private val EMPHASIS = Regex("""(?<![*\w])\*(?!\s)([^*]+?)\*(?!\*)""")

/** The little Markdown the AI writes (bold, lists, headings) as styled text. */
fun simpleMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    text.lines().forEachIndexed { i, rawLine ->
        if (i > 0) append('\n')
        var line = rawLine
        val heading = HEADING.containsMatchIn(line)
        line = line.replace(HEADING, "").replace(LIST_ITEM, "• ").replace(EMPHASIS, "$1")
        var last = 0
        val start = length
        BOLD.findAll(line).forEach { m ->
            append(line.substring(last, m.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(m.groupValues[1].ifEmpty { m.groupValues[2] }) }
            last = m.range.last + 1
        }
        append(line.substring(last))
        if (heading) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), start, length)
    }
}

/** The same text without Markdown symbols, for reading aloud. */
fun plainText(text: String): String = simpleMarkdown(text).text.replace("• ", "")
