package io.appfactory.occludeck

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.data.prefs.UserSettings
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.ui.AppRoot
import io.appfactory.occludeck.ui.theme.AppFactoryTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as OccluDeckApplication).container
        if (savedInstanceState == null) {
            handleLaunchIntent(intent, container)
        }
        setContent {
            val userSettings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme =
                when (userSettings.themeMode) {
                    ThemeMode.SYSTEM -> systemDark
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            LaunchedEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            AppFactoryTheme(darkTheme = darkTheme, dynamicColor = userSettings.dynamicColor) {
                AppRoot(container = container)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val container = (application as OccluDeckApplication).container
        handleLaunchIntent(intent, container)
    }

    private fun handleLaunchIntent(intent: Intent?, container: AppContainer) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: return
                container.scope.launch {
                    val saved = container.images.importUri(uri)
                    if (saved != null) {
                        container.offerLaunchTarget(LaunchIntentTarget.OpenImage(saved))
                    }
                }
            }
            ACTION_STUDY -> container.offerLaunchTarget(LaunchIntentTarget.StudyDue)
            ACTION_NEW_DIAGRAM -> container.offerLaunchTarget(LaunchIntentTarget.NewDiagram)
        }
    }

    companion object {
        const val ACTION_STUDY = "io.appfactory.occludeck.action.STUDY"
        const val ACTION_NEW_DIAGRAM = "io.appfactory.occludeck.action.NEW_DIAGRAM"
    }
}
