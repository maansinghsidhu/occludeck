package io.appfactory.occludeck.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderKind {
    GOOGLE,
    EMAIL_PASSWORD,
    LOCAL,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val providerKind: AuthProviderKind = AuthProviderKind.LOCAL,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

data class CloudSyncPayload(
    val updatedAtMs: Long,
    val itemCount: Int,
    val payloadJson: String,
    val preferences: Map<String, Any>,
)

data class CloudSyncSummary(val updatedAtMs: Long, val itemCount: Int)

sealed interface DeleteAccountOutcome {
    data object Deleted : DeleteAccountOutcome

    data class RequiresReauth(val providerKind: AuthProviderKind, val message: String) : DeleteAccountOutcome
}

/**
 * Optional Google OAuth, Email/Password & Cloud Sync abstraction.
 * Never blocks offline-first launch; `foss` exposes offline-only local status with zero GMS/Firebase,
 * and `play` isolates Identity Platform tenant Auth + named Firestore behind this interface.
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val lastSyncedAtMs: StateFlow<Long?>
    val supportsCloudAuth: Boolean
    val isFirebaseConfigured: Boolean

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun syncBackup(payload: CloudSyncPayload): Result<CloudSyncSummary>

    suspend fun fetchBackup(): Result<CloudSyncPayload?>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithEmail(password: String): Result<Unit>

    suspend fun deleteAccount(): Result<DeleteAccountOutcome>

    suspend fun signOut()

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)
}
