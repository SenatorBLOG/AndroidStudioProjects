package com.breatheonline.breathe.utils

// The server stores user text HTML-escaped (validator.js escape). Compose shows text as is,
// so "don't" would appear as "don&#x27;t". "&amp;" must come last.
private val ENTITIES = listOf(
    "&quot;" to "\"", "&#x27;" to "'", "&lt;" to "<", "&gt;" to ">",
    "&#x2F;" to "/", "&#x5C;" to "\\", "&#96;" to "`", "&amp;" to "&",
)

fun String.unescapeHtml(): String =
    if ('&' !in this) this
    else ENTITIES.fold(this) { text, (entity, char) -> text.replace(entity, char) }
