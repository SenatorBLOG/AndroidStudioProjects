package com.breatheonline.breathe.utils

import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale

private val SUPPORTED = setOf("en", "ru", "es")

/** The language the app is shown in: the one picked in the app, else the phone's. */
fun appLanguage(): String =
    supportedLanguage(AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault())

internal fun supportedLanguage(locale: Locale): String =
    locale.language.takeIf { it in SUPPORTED } ?: "en"

/** Locale for dates and weekday names: follows the app language even when the phone uses another one. */
fun appLocale(): Locale = Locale.forLanguageTag(appLanguage())
