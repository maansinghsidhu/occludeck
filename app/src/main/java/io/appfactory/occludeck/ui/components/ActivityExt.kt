package io.appfactory.occludeck.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Unwraps nested [ContextWrapper]s to locate the hosting [Activity], if any. */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
