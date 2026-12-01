package io.appfactory.occludeck

import android.app.Application

class OccluDeckApplication : Application() {
    val container: AppContainer by lazy { AppContainer.create(this).also { it.seedStarterIfNeeded() } }
}
