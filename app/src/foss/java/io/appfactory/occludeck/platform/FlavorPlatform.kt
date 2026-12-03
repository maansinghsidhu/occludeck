package io.appfactory.occludeck.platform

import android.content.Context

/** FOSS factory: zero Google Play Services, zero Firebase. */
object FlavorPlatform {
    fun createAuth(context: Context): AccountAuthRepository = PlatformAccountAuthRepository()

    fun createVisionEngine(context: Context): DiagramVisionEngine = FossVisionEngine(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
