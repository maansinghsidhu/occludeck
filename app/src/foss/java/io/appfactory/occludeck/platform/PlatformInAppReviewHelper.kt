package io.appfactory.occludeck.platform

import android.app.Activity

/** FOSS no-op implementation: zero Google Play Services dependencies. */
class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) = Unit
}
