package io.appfactory.occludeck.data.prefs

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.occludeck.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private val Context.settingsStore by preferencesDataStore(name = "occludeck_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val haptics: Boolean = true,
    val starterSeeded: Boolean = false,
    val defaultHideAll: Boolean = false,
    val studyOrderNote: String = "due-first",
)

class SettingsRepository(private val context: Context, private val persist: Boolean = true) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicKey = booleanPreferencesKey("dynamic_color")
    private val hapticsKey = booleanPreferencesKey("haptics")
    private val seededKey = booleanPreferencesKey("starter_seeded")
    private val hideAllKey = booleanPreferencesKey("default_hide_all")
    private val orderKey = stringPreferencesKey("order")
    private val memorySettings = MutableStateFlow(UserSettings())

    val settings: Flow<UserSettings> =
        if (persist) {
            context.settingsStore.data.map { p ->
                val rawTheme = p[themeModeKey]
                val parsedTheme =
                    rawTheme?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
                UserSettings(
                    themeMode = parsedTheme,
                    dynamicColor = p[dynamicKey] ?: false,
                    haptics = p[hapticsKey] ?: true,
                    starterSeeded = p[seededKey] ?: false,
                    defaultHideAll = p[hideAllKey] ?: false,
                    studyOrderNote = p[orderKey] ?: "due-first",
                )
            }
        } else {
            memorySettings.asStateFlow()
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        memorySettings.update { it.copy(themeMode = mode) }
        if (persist) context.settingsStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        memorySettings.update { it.copy(dynamicColor = enabled) }
        if (persist) context.settingsStore.edit { it[dynamicKey] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        memorySettings.update { it.copy(haptics = enabled) }
        if (persist) context.settingsStore.edit { it[hapticsKey] = enabled }
    }

    suspend fun setDefaultHideAll(enabled: Boolean) {
        memorySettings.update { it.copy(defaultHideAll = enabled) }
        if (persist) context.settingsStore.edit { it[hideAllKey] = enabled }
    }

    suspend fun markStarterSeeded() {
        memorySettings.update { it.copy(starterSeeded = true) }
        if (persist) context.settingsStore.edit { it[seededKey] = true }
    }
}
