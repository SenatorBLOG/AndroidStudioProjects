package com.breatheonline.breathe.widget

import android.content.Context
import android.content.Intent
import com.breatheonline.breathe.MainActivity
import com.breatheonline.breathe.ui.screens.Route

/**
 * Screens the home-screen widget and launcher shortcuts can open. MainActivity is exported,
 * so an intent only names one of these keys and never a route of its own.
 */
object OpenTarget {
    const val EXTRA = "com.breatheonline.breathe.OPEN"

    const val BREATHE = "breathe"
    const val BOX = "box"
    const val SLEEP = "sleep"

    fun routeFor(key: String?): String? = when (key) {
        BREATHE -> Route.MEDITATION
        BOX     -> "breathe/box"
        SLEEP   -> Route.history("sleep")
        else    -> null
    }

    fun intent(context: Context, key: String): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(EXTRA, key)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
}
