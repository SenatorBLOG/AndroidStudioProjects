package com.breatheonline.breathe.utils

import java.io.IOException

/** What to show the user for a failure: never a raw technical message, always their language. */
fun userMessage(error: Throwable, fallback: String): String = when (error) {
    is IOException -> tr("No connection. Check the internet and try again.")
    else           -> fallback
}
