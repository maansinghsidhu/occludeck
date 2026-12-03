package io.appfactory.occludeck.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.BuildConfig
import io.appfactory.occludeck.R
import io.appfactory.occludeck.data.backup.CloudBackupCodec
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.data.prefs.UserSettings
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.AuthProviderKind
import io.appfactory.occludeck.platform.CloudSyncPayload
import io.appfactory.occludeck.platform.DeleteAccountOutcome
import io.appfactory.occludeck.platform.DistributionInfo
import io.appfactory.occludeck.platform.EntitlementSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ReauthPromptState(val providerKind: AuthProviderKind, val message: String, val errorMessage: String? = null)

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val billingLive: Boolean = BuildConfig.BILLING_ENABLED,
    val userSettings: UserSettings = UserSettings(),
    val accountState: AccountState = AccountState.SignedOut,
    val lastSyncedAtMs: Long? = null,
    val supportsCloudAuth: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val visionEngineName: String = "",
    val appVersionLabel: String = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val reauthPrompt: ReauthPromptState? = null,
    val busy: Boolean = false,
    val statusMessage: String? = null,
)

sealed interface PreferenceChange {
    data class Theme(val mode: ThemeMode) : PreferenceChange

    data class DynamicColor(val enabled: Boolean) : PreferenceChange

    data class Haptics(val enabled: Boolean) : PreferenceChange

    data class DefaultHideAll(val enabled: Boolean) : PreferenceChange
}

private data class SettingsExtraState(
    val lastSyncedAtMs: Long?,
    val reauthPrompt: ReauthPromptState?,
    val busy: Boolean,
    val statusMessage: String?,
)

/** Manages Free/Pro preview toggle, theme & occlusion defaults, backups, cloud sync, logout, and deletion. */
@Suppress("TooManyFunctions")
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val busy = MutableStateFlow(false)
    private val status = MutableStateFlow<String?>(null)
    private val reauthPrompt = MutableStateFlow<ReauthPromptState?>(null)

    private val extraFlow =
        combine(
            container.auth.lastSyncedAtMs,
            reauthPrompt,
            busy,
            status,
        ) { syncedAt, reauth, isBusy, msg ->
            SettingsExtraState(syncedAt, reauth, isBusy, msg)
        }

    val state: StateFlow<SettingsUiState> =
        combine(
            container.entitlements.tier,
            container.entitlements.source,
            container.settings.settings,
            container.auth.accountState,
            extraFlow,
        ) { tier, source, prefs, account, extra ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                billingLive = container.entitlements.isBillingLive,
                userSettings = prefs,
                accountState = account,
                lastSyncedAtMs = extra.lastSyncedAtMs,
                supportsCloudAuth = container.auth.supportsCloudAuth,
                isFirebaseConfigured = container.auth.isFirebaseConfigured,
                distributionChannel = DistributionInfo.CHANNEL,
                visionEngineName = container.vision.engineName,
                reauthPrompt = extra.reauthPrompt,
                busy = extra.busy,
                statusMessage = extra.statusMessage,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsUiState(
                supportsCloudAuth = container.auth.supportsCloudAuth,
                isFirebaseConfigured = container.auth.isFirebaseConfigured,
                visionEngineName = container.vision.engineName,
            ),
        )

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(container.context).getString(id, *args)

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            container.entitlements.setPreviewTier(tier)
            status.value =
                if (tier == AppTier.PRO) {
                    str(R.string.settings_msg_pro_preview_active)
                } else {
                    str(R.string.settings_msg_switched_free)
                }
        }
    }

    fun restorePurchases() {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            container.entitlements.refreshEntitlements()
            status.value =
                if (container.entitlements.tier.value == AppTier.PRO) {
                    str(R.string.settings_msg_pro_confirmed)
                } else {
                    str(R.string.settings_msg_no_pro_purchase)
                }
            busy.value = false
        }
    }

    fun updatePreference(change: PreferenceChange) {
        viewModelScope.launch {
            when (change) {
                is PreferenceChange.Theme -> container.settings.setThemeMode(change.mode)
                is PreferenceChange.DynamicColor -> container.settings.setDynamicColor(change.enabled)
                is PreferenceChange.Haptics -> container.settings.setHaptics(change.enabled)
                is PreferenceChange.DefaultHideAll -> container.settings.setDefaultHideAll(change.enabled)
            }
        }
    }

    fun syncNow() {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val currentPrefs = container.settings.settings.first()
            val (json, cardCount) =
                withContext(Dispatchers.IO) {
                    container.cloudBackup.buildSnapshotJson(currentPrefs)
                }
            if (!CloudBackupCodec.fitsCloudLimit(json)) {
                status.value = str(R.string.settings_msg_cloud_limit)
                busy.value = false
                return@launch
            }
            val nowMs = System.currentTimeMillis()
            val payload =
                CloudSyncPayload(
                    updatedAtMs = nowMs,
                    itemCount = cardCount,
                    payloadJson = json,
                    preferences =
                    mapOf(
                        "themeMode" to currentPrefs.themeMode.name,
                        "dynamicColor" to currentPrefs.dynamicColor,
                        "haptics" to currentPrefs.haptics,
                        "defaultHideAll" to currentPrefs.defaultHideAll,
                    ),
                )
            val result = container.auth.syncBackup(payload)
            status.value =
                result.fold(
                    onSuccess = { str(R.string.settings_msg_synced_cards, it.itemCount) },
                    onFailure = { it.message ?: str(R.string.settings_msg_sync_failed) },
                )
            busy.value = false
        }
    }

    fun restoreFromCloud() {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val fetchRes = container.auth.fetchBackup()
            status.value =
                if (fetchRes.isFailure) {
                    fetchRes.exceptionOrNull()?.message ?: str(R.string.settings_msg_fetch_failed)
                } else {
                    val payload = fetchRes.getOrNull()
                    if (payload == null) {
                        str(R.string.settings_msg_no_cloud_backup)
                    } else {
                        CloudBackupCodec.decode(payload.payloadJson).mapCatching { snapshot ->
                            withContext(Dispatchers.IO) { container.cloudBackup.restoreSnapshot(snapshot) }
                        }.fold(
                            onSuccess = { str(R.string.settings_msg_restored_cards, it.addedDecks, it.addedCards) },
                            onFailure = { str(R.string.settings_msg_restore_format_failed) },
                        )
                    }
                }
            busy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.auth.signOut()
            status.value = str(R.string.settings_msg_signed_out)
        }
    }

    fun deleteAccount() {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val res = container.auth.deleteAccount()
            res.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        DeleteAccountOutcome.Deleted -> {
                            reauthPrompt.value = null
                            status.value = str(R.string.settings_msg_account_deleted)
                        }
                        is DeleteAccountOutcome.RequiresReauth -> {
                            reauthPrompt.value = ReauthPromptState(outcome.providerKind, outcome.message)
                        }
                    }
                },
                onFailure = { err ->
                    status.value = err.message ?: str(R.string.settings_msg_delete_failed)
                },
            )
            busy.value = false
        }
    }

    fun reauthenticateAndDelete(activity: Activity?, password: String?) {
        val prompt = reauthPrompt.value
        if (busy.value || prompt == null) return
        viewModelScope.launch {
            busy.value = true
            val reauthRes =
                if (prompt.providerKind == AuthProviderKind.GOOGLE) {
                    container.auth.reauthenticateWithGoogle(activity)
                } else {
                    container.auth.reauthenticateWithEmail(password.orEmpty())
                }
            if (reauthRes.isFailure) {
                reauthPrompt.value =
                    prompt.copy(
                        errorMessage = reauthRes.exceptionOrNull()?.message ?: str(R.string.settings_msg_reauth_failed),
                    )
            } else {
                container.auth.deleteAccount().fold(
                    onSuccess = { outcome ->
                        when (outcome) {
                            DeleteAccountOutcome.Deleted -> {
                                reauthPrompt.value = null
                                status.value = str(R.string.settings_msg_account_deleted)
                            }
                            is DeleteAccountOutcome.RequiresReauth -> {
                                reauthPrompt.value =
                                    ReauthPromptState(
                                        outcome.providerKind,
                                        outcome.message,
                                        str(R.string.settings_msg_reauth_again),
                                    )
                            }
                        }
                    },
                    onFailure = { err ->
                        reauthPrompt.value =
                            prompt.copy(
                                errorMessage = err.message ?: str(R.string.settings_msg_delete_failed),
                            )
                    },
                )
            }
            busy.value = false
        }
    }

    fun dismissReauthPrompt() {
        reauthPrompt.value = null
    }

    fun exportAll(context: Context, uri: Uri) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val res =
                runCatching {
                    val cards = container.cards.allCards()
                    val names = container.decks.decks().associate { it.id to it.name }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            container.apkgExporter.export(cards, names, out)
                        } ?: error(str(R.string.settings_msg_export_write_error))
                    }
                }
            status.value =
                res.fold(
                    onSuccess = { str(R.string.settings_msg_exported_apkg, it) },
                    onFailure = { it.message ?: str(R.string.settings_msg_export_failed) },
                )
            busy.value = false
        }
    }

    fun importApkg(context: Context, uri: Uri) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val res =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            container.apkgImporter.import(stream).getOrThrow()
                        } ?: error(str(R.string.settings_msg_import_read_error))
                    }
                }
            status.value =
                res.fold(
                    onSuccess = { str(R.string.settings_msg_imported_apkg, it.cards, it.decks) },
                    onFailure = { it.message ?: str(R.string.settings_msg_import_failed) },
                )
            busy.value = false
        }
    }

    fun exportJsonBackup(context: Context, uri: Uri) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val prefs = container.settings.settings.first()
            val res =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val (json, count) = container.cloudBackup.buildSnapshotJson(prefs)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error(str(R.string.settings_msg_json_write_error))
                        count
                    }
                }
            status.value =
                res.fold(
                    onSuccess = { str(R.string.settings_msg_exported_json, it) },
                    onFailure = { it.message ?: str(R.string.settings_msg_json_failed) },
                )
            busy.value = false
        }
    }

    fun clearCache(context: Context) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            val freedKb =
                withContext(Dispatchers.IO) {
                    val bytes = folderSize(context.cacheDir)
                    context.cacheDir.listFiles()?.forEach { child -> child.deleteRecursively() }
                    (bytes / 1024L).coerceAtLeast(0L)
                }
            status.value = str(R.string.settings_msg_cache_cleared, freedKb)
            busy.value = false
        }
    }

    fun clearStatus() {
        status.value = null
    }

    private fun folderSize(file: File?): Long = when {
        file == null || !file.exists() -> 0L
        file.isFile -> file.length()
        else -> file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }
}
