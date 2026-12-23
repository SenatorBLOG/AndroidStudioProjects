package com.breatheonline.breathe.utils

/**
 * How-do-you-feel chips after a session. The keys stay English: they are saved in the
 * session notes ("… | Feelings: calm, focused") that the website reads too.
 * Russian and Spanish use nouns so the words don't depend on the user's gender.
 */
private val FEELING_TEXT: Map<String, Translation> = mapOf(
    "focused"    to Translation("Собранность", "Concentración"),
    "calm"       to Translation("Спокойствие", "Calma"),
    "energized"  to Translation("Бодрость", "Energía"),
    "drowsy"     to Translation("Сонливость", "Somnolencia"),
    "distracted" to Translation("Рассеянность", "Distracción"),
    "peaceful"   to Translation("Умиротворение", "Paz"),
    "anxious"    to Translation("Тревога", "Ansiedad"),
    "refreshed"  to Translation("Свежесть", "Frescura"),
)

internal val FEELING_KEYS: Set<String> get() = FEELING_TEXT.keys

internal fun feelingLabel(key: String, language: String = appLanguage()): String {
    val text = FEELING_TEXT[key.lowercase()]
    return when (language) {
        "ru" -> text?.ru
        "es" -> text?.es
        else -> null
    } ?: key.replaceFirstChar { it.uppercase() }
}

private const val FEELINGS_MARKER = "Feelings: "

/** Session notes as saved ("<text> | Feelings: calm, focused"), with the feelings in the app language. */
internal fun readableNotes(notes: String, language: String = appLanguage()): String =
    notes.split(" | ").joinToString("\n") { part ->
        if (part.startsWith(FEELINGS_MARKER)) {
            val feelings = part.removePrefix(FEELINGS_MARKER).split(",").map { it.trim() }.filter { it.isNotEmpty() }
            translate("Feelings: %1\$s", language, feelings.joinToString(", ") { feelingLabel(it, language) })
        } else part
    }
