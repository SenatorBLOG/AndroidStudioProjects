package com.breatheonline.breathe.review

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview

/** Shows Google Play's in-app rating sheet. Any failure is ignored: the user is never blocked. */
object InAppReview {
    suspend fun launch(activity: Activity) {
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReview()
            manager.launchReview(activity, info)
        }
    }
}
