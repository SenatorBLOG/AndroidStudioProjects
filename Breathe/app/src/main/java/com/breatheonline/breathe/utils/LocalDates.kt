package com.breatheonline.breathe.utils

import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatter for an English-order [pattern], reordered for the app language ("Dec 21" / "21 дек."). */
fun localDateFormat(pattern: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(localDatePattern(pattern, appLanguage()), Locale.getDefault())

internal fun localDatePattern(pattern: String, language: String): String = when {
    language == "en"          -> pattern
    pattern == "MMM d"        -> "d MMM"
    pattern == "MMM d, HH:mm" -> "d MMM, HH:mm"
    pattern == "MMM d, yyyy"  -> "d MMM yyyy"
    pattern == "EEE, MMM d"   -> "EEE, d MMM"
    pattern == "EEEE, MMM d"  -> "EEEE, d MMMM"
    pattern == "M/d"          -> if (language == "ru") "d.MM" else "d/M"
    else                      -> pattern
}
