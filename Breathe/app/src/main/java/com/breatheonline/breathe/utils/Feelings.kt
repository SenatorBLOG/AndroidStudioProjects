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

/**
 * Themes the server's note analysis may return (a fixed English list in api/routes/nlp.js).
 * Shown in the journal and the meditation stats in the app language.
 */
private val THEME_TEXT: Map<String, Translation> = mapOf(
    "anxiety"     to Translation("Тревога", "Ansiedad"),
    "stress"      to Translation("Стресс", "Estrés"),
    "calm"        to Translation("Спокойствие", "Calma"),
    "gratitude"   to Translation("Благодарность", "Gratitud"),
    "focus"       to Translation("Сосредоточенность", "Concentración"),
    "fatigue"     to Translation("Усталость", "Cansancio"),
    "sadness"     to Translation("Грусть", "Tristeza"),
    "joy"         to Translation("Радость", "Alegría"),
    "overwhelm"   to Translation("Перегруженность", "Agobio"),
    "peace"       to Translation("Умиротворение", "Paz"),
    "frustration" to Translation("Раздражение", "Frustración"),
    "hope"        to Translation("Надежда", "Esperanza"),
    "tension"     to Translation("Напряжение", "Tensión"),
    "relief"      to Translation("Облегчение", "Alivio"),
    "clarity"     to Translation("Ясность", "Claridad"),
)

internal val THEME_KEYS: Set<String> get() = THEME_TEXT.keys

internal fun themeLabel(key: String, language: String = appLanguage()): String {
    val text = THEME_TEXT[key.trim().lowercase()]
    return when (language) {
        "ru" -> text?.ru
        "es" -> text?.es
        else -> null
    } ?: key.trim().replaceFirstChar { it.uppercase() }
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
