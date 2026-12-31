package com.breatheonline.breathe.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Breathe's Instagram. Opens in the Instagram app when it is installed, otherwise in the browser. */
const val INSTAGRAM_HANDLE = "@breatheonline.app"
const val INSTAGRAM_URL = "https://www.instagram.com/breatheonline.app/"

/** [from] says where in the app the tap came from, so visits can be told apart. */
fun openInstagram(context: Context, from: String) {
    val uri = Uri.parse("$INSTAGRAM_URL?utm_source=android_app&utm_medium=$from")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser and no Instagram: nothing can open the link
    }
}
