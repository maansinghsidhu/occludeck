package io.appfactory.occludeck.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.BuildConfig
import io.appfactory.occludeck.data.prefs.UserSettings
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.DistributionInfo
import io.appfactory.occludeck.platform.EntitlementSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val billingLive: Boolean = BuildConfig.BILLING_ENABLED,
    val userSettings: UserSettings = UserSettings(),
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val visionEngineName: String = "",
    val busy: Boolean = false,
    val statusMessage: String? = null,
)

sealed interface PreferenceChange {
    data class DynamicColor(val enabled: Boolean) : PreferenceChange

    data class Haptics(val enabled: Boolean) : PreferenceChange

    data class DefaultHideAll(val enabled: Boolean) : PreferenceChange
}

/** Manages Free/Pro preview toggle, theme & occlusion defaults, Anki .apkg backup, and optional auth. */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val busy = MutableStateFlow(false)
    private val status = MutableStateFlow<String?>(null)

    val state: StateFlow<SettingsUiState> =
        combine(
            container.entitlements.tier,
            container.entitlements.source,
            container.settings.settings,
            container.auth.accountState,
            combine(busy, status) { b, s -> b to s },
        ) { tier, source, prefs, account, busyPair ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                billingLive = container.entitlements.isBillingLive,
                userSettings = prefs,
                accountState = account,
                isFirebaseConfigured = container.auth.isFirebaseConfigured,
                distributionChannel = DistributionInfo.CHANNEL,
                visionEngineName = container.vision.engineName,
                busy = busyPair.first,
                statusMessage = busyPair.second,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsUiState(visionEngineName = container.vision.engineName),
        )

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            container.entitlements.setPreviewTier(tier)
            status.value =
                if (tier == AppTier.PRO) {
                    "Pro Preview active: Auto-Occlusion, Snap Notes, Batch Builder & Voice Recall unlocked"
                } else {
                    "Switched to Free tier"
                }
        }
    }

    fun updatePreference(change: PreferenceChange) {
        viewModelScope.launch {
            when (change) {
                is PreferenceChange.DynamicColor -> container.settings.setDynamicColor(change.enabled)
                is PreferenceChange.Haptics -> container.settings.setHaptics(change.enabled)
                is PreferenceChange.DefaultHideAll -> container.settings.setDefaultHideAll(change.enabled)
            }
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            busy.value = true
            val res = container.auth.signIn(activity)
            busy.value = false
            status.value =
                res.fold(
                    onSuccess = { "Signed in as ${it.displayName}" },
                    onFailure = { it.message ?: "Sign-in cancelled" },
                )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.auth.signOut()
            status.value = "Signed out (all local decks remain on device)"
        }
    }

    fun exportAll(context: Context, uri: Uri) {
        viewModelScope.launch {
            busy.value = true
            val res =
                runCatching {
                    val cards = container.cards.allCards()
                    val names = container.decks.decks().associate { it.id to it.name }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            container.apkgExporter.export(cards, names, out)
                        } ?: error("Cannot write selected file")
                    }
                }
            busy.value = false
            status.value =
                res.fold(
                    onSuccess = { "Exported $it Anki note(s) to .apkg" },
                    onFailure = { it.message ?: "Export failed" },
                )
        }
    }

    fun importApkg(context: Context, uri: Uri) {
        viewModelScope.launch {
            busy.value = true
            val res =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            container.apkgImporter.import(stream).getOrThrow()
                        } ?: error("Cannot open selected file")
                    }
                }
            busy.value = false
            status.value =
                res.fold(
                    onSuccess = { "Imported ${it.cards} card(s) across ${it.decks} deck(s)" },
                    onFailure = { it.message ?: "Import failed" },
                )
        }
    }

    fun clearStatus() {
        status.value = null
    }
}
