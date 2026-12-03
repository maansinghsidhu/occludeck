package io.appfactory.occludeck.platform

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/** Play implementation backed by Google Play In-App Review API. */
class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) {
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful && !activity.isFinishing && !activity.isDestroyed) {
                manager.launchReviewFlow(activity, request.result)
            }
        }
    }
}
