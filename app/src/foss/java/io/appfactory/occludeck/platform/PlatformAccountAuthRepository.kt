package io.appfactory.occludeck.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 * Cloud sign-in and sync are intentionally disabled so zero proprietary SDKs are ever linked.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    private val _lastSyncedAtMs = MutableStateFlow<Long?>(null)
    override val lastSyncedAtMs: StateFlow<Long?> = _lastSyncedAtMs.asStateFlow()
    override val supportsCloudAuth: Boolean = false
    override val isFirebaseConfigured: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Study Desk",
                email = "offline@local.device",
                provider = "Local Only (FOSS)",
                providerKind = AuthProviderKind.LOCAL,
                isPreviewSession = true,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(IllegalStateException("Cloud accounts are disabled in the FOSS offline edition."))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(IllegalStateException("Cloud accounts are disabled in the FOSS offline edition."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(IllegalStateException("Password reset is unavailable in the FOSS offline edition."))

    override suspend fun syncBackup(payload: CloudSyncPayload): Result<CloudSyncSummary> =
        Result.failure(IllegalStateException("Use Anki .apkg or JSON export for offline backups in the FOSS edition."))

    override suspend fun fetchBackup(): Result<CloudSyncPayload?> = Result.success(null)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccount(): Result<DeleteAccountOutcome> {
        _accountState.value = AccountState.SignedOut
        _lastSyncedAtMs.value = null
        return Result.success(DeleteAccountOutcome.Deleted)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
