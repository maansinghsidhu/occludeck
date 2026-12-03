package io.appfactory.occludeck.platform

import android.app.Activity

/** Flavor-isolated in-app review helper (no-op on FOSS, Play Core In-App Review on Play). */
interface InAppReviewHelper {
    fun requestReviewIfEligible(activity: Activity)
}
