package io.appfactory.occludeck.platform

import android.content.Context

/** Play factory: bundled ML Kit Text Recognition v2 + optional Google/Firebase sign-in. */
object FlavorPlatform {
    fun createAuth(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createVisionEngine(context: Context): DiagramVisionEngine = PlayMlKitVisionEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
