package com.breatheonline.breathe.widget

import android.content.Context
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.breatheonline.breathe.R

/**
 * Long-press the app icon: start breathing, box breathing or sleep. Published from code
 * rather than shortcuts.xml, so the debug build (its own package) gets them too.
 */
object AppShortcuts {
    fun publish(context: Context) {
        val icon = IconCompat.createWithResource(context, R.mipmap.ic_launcher_round)
        val list = listOf(
            Triple(OpenTarget.BREATHE, R.string.shortcut_breathe, 0),
            Triple(OpenTarget.BOX, R.string.shortcut_box, 1),
            Triple(OpenTarget.SLEEP, R.string.shortcut_sleep, 2),
        ).map { (key, label, rank) ->
            ShortcutInfoCompat.Builder(context, key)
                .setShortLabel(context.getString(label))
                .setIcon(icon)
                .setRank(rank)
                .setIntent(OpenTarget.intent(context, key))
                .build()
        }
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, list) }
    }
}
