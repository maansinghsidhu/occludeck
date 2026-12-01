package io.appfactory.occludeck

import android.app.Activity
import io.appfactory.occludeck.platform.AccountAuthRepository
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AuthProviderKind
import io.appfactory.occludeck.platform.CloudSyncPayload
import io.appfactory.occludeck.platform.CloudSyncSummary
import io.appfactory.occludeck.platform.DeleteAccountOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FakeAccountAuthRepository(
    override val supportsCloudAuth: Boolean = true,
    override val isFirebaseConfigured: Boolean = true,
    initialState: AccountState = AccountState.SignedOut,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow(initialState)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _lastSyncedAtMs = MutableStateFlow<Long?>(null)
    override val lastSyncedAtMs: StateFlow<Long?> = _lastSyncedAtMs.asStateFlow()

    var storedBackup: CloudSyncPayload? = null
    var nextSignInError: String? = null
    var nextResetError: String? = null
    var nextSyncError: String? = null
    var nextFetchError: String? = null
    var requireReauthOnDelete: Boolean = false
    var nextReauthError: String? = null

    var cloudWipeCount: Int = 0
        private set
    var userDeleteCount: Int = 0
        private set
    var resetCalledWithEmail: String? = null
        private set
    var reauthGoogleCalls: Int = 0
        private set
    var reauthEmailPassword: String? = null
        private set
    var signOutCalls: Int = 0
        private set

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        nextSignInError?.let { return Result.failure(IllegalStateException(it)) }
        val signedIn =
            AccountState.SignedIn(
                uid = "fake-google-uid",
                displayName = "Ada Lovelace",
                email = "ada@occludeck.test",
                provider = "Google + Firebase",
                providerKind = AuthProviderKind.GOOGLE,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        nextSignInError?.let { return Result.failure(IllegalStateException(it)) }
        val cleanEmail = email.trim()
        val signedIn =
            AccountState.SignedIn(
                uid = "fake-email-uid",
                displayName = cleanEmail.substringBefore('@'),
                email = cleanEmail,
                provider = "Email + Firebase",
                providerKind = AuthProviderKind.EMAIL_PASSWORD,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        nextSignInError?.let { return Result.failure(IllegalStateException(it)) }
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') }
        val signedIn =
            AccountState.SignedIn(
                uid = "fake-created-uid",
                displayName = cleanName,
                email = cleanEmail,
                provider = "Email + Firebase",
                providerKind = AuthProviderKind.EMAIL_PASSWORD,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        resetCalledWithEmail = email.trim()
        nextResetError?.let { return Result.failure(IllegalStateException(it)) }
        return Result.success(Unit)
    }

    override suspend fun syncBackup(payload: CloudSyncPayload): Result<CloudSyncSummary> = when {
        _accountState.value !is AccountState.SignedIn -> Result.failure(IllegalStateException("Sign in first"))
        nextSyncError != null -> Result.failure(IllegalStateException(nextSyncError))
        else -> {
            storedBackup = payload
            _lastSyncedAtMs.value = payload.updatedAtMs
            Result.success(CloudSyncSummary(payload.updatedAtMs, payload.itemCount))
        }
    }

    override suspend fun fetchBackup(): Result<CloudSyncPayload?> = when {
        _accountState.value !is AccountState.SignedIn -> Result.failure(IllegalStateException("Sign in first"))
        nextFetchError != null -> Result.failure(IllegalStateException(nextFetchError))
        else -> Result.success(storedBackup)
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        reauthGoogleCalls++
        return nextReauthError?.let { Result.failure(IllegalStateException(it)) } ?: run {
            requireReauthOnDelete = false
            Result.success(Unit)
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        reauthEmailPassword = password
        return nextReauthError?.let { Result.failure(IllegalStateException(it)) } ?: run {
            requireReauthOnDelete = false
            Result.success(Unit)
        }
    }

    override suspend fun deleteAccount(): Result<DeleteAccountOutcome> {
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            current == null -> Result.success(DeleteAccountOutcome.Deleted)
            requireReauthOnDelete ->
                Result.success(
                    DeleteAccountOutcome.RequiresReauth(
                        providerKind = current.providerKind,
                        message = "Please verify your sign-in before deleting your cloud account.",
                    ),
                )
            else -> {
                cloudWipeCount++
                storedBackup = null
                userDeleteCount++
                _lastSyncedAtMs.value = null
                _accountState.value = AccountState.SignedOut
                Result.success(DeleteAccountOutcome.Deleted)
            }
        }
    }

    override suspend fun signOut() {
        signOutCalls++
        _lastSyncedAtMs.value = null
        _accountState.value = AccountState.SignedOut
    }
}
