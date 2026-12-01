package io.appfactory.occludeck.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.occludeck.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Google OAuth (Credential Manager), Email/Password Auth, and isolated Named Firestore sync.
 * Strictly binds `tenantId = BuildConfig.FIREBASE_TENANT_ID` ("occludeck-4ss37") and named database
 * `BuildConfig.FIRESTORE_DATABASE_ID` ("occludeck"), with clean Local Preview fallback when
 * `src/play/google-services.json` is absent in public CI.
 */
@Suppress("TooManyFunctions")
class PlatformAccountAuthRepository(
    private val context: Context,
    private val clock: () -> Long = System::currentTimeMillis,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _lastSyncedAtMs = MutableStateFlow<Long?>(null)
    override val lastSyncedAtMs: StateFlow<Long?> = _lastSyncedAtMs.asStateFlow()

    private var previewBackup: CloudSyncPayload? = null
    private var lastConfirmedReauthMs: Long = 0L

    override val supportsCloudAuth: Boolean = true

    override val isFirebaseConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    private val isGoogleConfigured: Boolean
        get() = isFirebaseConfigured && resolveWebClientId().isNotBlank()

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun tenantFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { "occludeck" }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    init {
        if (isFirebaseConfigured) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState(fallbackProvider = resolveProviderKind(user))
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        if (!isGoogleConfigured) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Google Preview User",
                    email = "preview@occludeck.local",
                    provider = "Google OAuth (Preview)",
                    providerKind = AuthProviderKind.GOOGLE,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            lastConfirmedReauthMs = clock()
            return Result.success(preview)
        }
        if (activity == null) {
            return Result.failure(IllegalStateException("Google sign-in requires an active screen."))
        }
        return runAuthCall("Google sign-in failed. Please try again.") {
            val googleCred = requestGoogleIdCredential(activity)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Could not complete Google sign-in." }
            lastConfirmedReauthMs = clock()
            user.toSignedInState(
                fallbackProvider = AuthProviderKind.GOOGLE,
                fallbackName = googleCred.displayName,
                fallbackEmail = googleCred.id,
            ).also { _accountState.value = it }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        if (!isFirebaseConfigured) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-user",
                    displayName = cleanEmail.substringBefore('@').ifBlank { "Preview Scholar" },
                    email = cleanEmail,
                    provider = "Email (Preview)",
                    providerKind = AuthProviderKind.EMAIL_PASSWORD,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            lastConfirmedReauthMs = clock()
            return Result.success(preview)
        }
        return runAuthCall("Could not sign in with email and password.") {
            val authResult = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Could not complete email sign-in." }
            lastConfirmedReauthMs = clock()
            user.toSignedInState(fallbackProvider = AuthProviderKind.EMAIL_PASSWORD).also { _accountState.value = it }
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') }
        if (!isFirebaseConfigured) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-user",
                    displayName = cleanName,
                    email = cleanEmail,
                    provider = "Email (Preview)",
                    providerKind = AuthProviderKind.EMAIL_PASSWORD,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            lastConfirmedReauthMs = clock()
            return Result.success(preview)
        }
        return runAuthCall("Could not create your account.") {
            val authResult = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(authResult.user) { "Account creation did not return a user." }
            if (cleanName.isNotBlank()) {
                val update = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                runCatching { user.updateProfile(update).await() }
            }
            lastConfirmedReauthMs = clock()
            user.toSignedInState(
                fallbackProvider = AuthProviderKind.EMAIL_PASSWORD,
                fallbackName = cleanName,
                fallbackEmail = cleanEmail,
            ).also { _accountState.value = it }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!isFirebaseConfigured) {
            return Result.success(Unit)
        }
        return runAuthCall("Could not send password reset email.") {
            tenantAuth().sendPasswordResetEmail(cleanEmail).await()
        }
    }

    override suspend fun syncBackup(payload: CloudSyncPayload): Result<CloudSyncSummary> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to sync your study desk."))
        if (current.isPreviewSession || !isFirebaseConfigured) {
            previewBackup = payload
            _lastSyncedAtMs.value = payload.updatedAtMs
            return Result.success(CloudSyncSummary(payload.updatedAtMs, payload.itemCount))
        }
        return runAuthCall("Cloud sync failed. Your local decks remain safe.") {
            val db = tenantFirestore()
            val userRef = db.collection("users").document(current.uid)
            val backupDoc =
                mapOf(
                    "updatedAtMs" to payload.updatedAtMs,
                    "payloadJson" to payload.payloadJson,
                    "itemCount" to payload.itemCount,
                )
            val prefMap = payload.preferences.toMutableMap().apply { put("updatedAtMs", payload.updatedAtMs) }
            userRef.collection("backups").document(DOC_LATEST_BACKUP).set(backupDoc).await()
            userRef.collection("preferences").document(DOC_APP_PREFS).set(prefMap).await()
            _lastSyncedAtMs.value = payload.updatedAtMs
            CloudSyncSummary(payload.updatedAtMs, payload.itemCount)
        }
    }

    override suspend fun fetchBackup(): Result<CloudSyncPayload?> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to restore a cloud backup."))
        if (current.isPreviewSession || !isFirebaseConfigured) {
            return Result.success(previewBackup)
        }
        return runAuthCall("Could not fetch cloud backup.") {
            val db = tenantFirestore()
            val snap = db.collection("users").document(current.uid)
                .collection("backups")
                .document(DOC_LATEST_BACKUP)
                .get()
                .await()
            val payloadJson = if (snap.exists()) snap.getString("payloadJson") else null
            if (payloadJson == null) {
                null
            } else {
                val updatedAtMs = snap.getLong("updatedAtMs") ?: 0L
                val itemCount = (snap.getLong("itemCount") ?: 0L).toInt()
                _lastSyncedAtMs.value = updatedAtMs
                CloudSyncPayload(
                    updatedAtMs = updatedAtMs,
                    itemCount = itemCount,
                    payloadJson = payloadJson,
                    preferences = emptyMap(),
                )
            }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("No signed-in account found."))
        if (current.isPreviewSession || !isGoogleConfigured) {
            lastConfirmedReauthMs = clock()
            return Result.success(Unit)
        }
        val activeActivity = activity
            ?: return Result.failure(IllegalStateException("Google verification requires an active screen."))
        val user = tenantAuth().currentUser
            ?: return Result.failure(IllegalStateException("Your session expired. Please sign in again."))
        return runAuthCall("Could not verify your Google account.") {
            val googleCred = requestGoogleIdCredential(activeActivity)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            user.reauthenticate(firebaseCred).await()
            lastConfirmedReauthMs = clock()
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("No signed-in account found."))
        if (current.isPreviewSession || !isFirebaseConfigured) {
            lastConfirmedReauthMs = clock()
            return Result.success(Unit)
        }
        val user = tenantAuth().currentUser
            ?: return Result.failure(IllegalStateException("Your session expired. Please sign in again."))
        val email = user.email ?: current.email
        return runAuthCall("Password verification failed.") {
            val cred = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(cred).await()
            lastConfirmedReauthMs = clock()
        }
    }

    override suspend fun deleteAccount(): Result<DeleteAccountOutcome> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.success(DeleteAccountOutcome.Deleted)
        if (current.isPreviewSession || !isFirebaseConfigured) {
            previewBackup = null
            _lastSyncedAtMs.value = null
            _accountState.value = AccountState.SignedOut
            return Result.success(DeleteAccountOutcome.Deleted)
        }
        val user = tenantAuth().currentUser
        return when {
            user == null -> {
                _lastSyncedAtMs.value = null
                _accountState.value = AccountState.SignedOut
                Result.success(DeleteAccountOutcome.Deleted)
            }
            // Verify recent authentication BEFORE wiping Firestore data so orphaned half-deleted states never occur.
            needsRecentLogin(user) ->
                Result.success(
                    DeleteAccountOutcome.RequiresReauth(
                        providerKind = current.providerKind,
                        message = "Please verify your sign-in before deleting your cloud account and backups.",
                    ),
                )
            else -> performAccountDeletion(user, current.providerKind)
        }
    }

    private suspend fun performAccountDeletion(
        user: FirebaseUser,
        providerKind: AuthProviderKind,
    ): Result<DeleteAccountOutcome> = runCatching {
        wipeUserFirestoreData(user.uid)
        user.delete().await()
        lastConfirmedReauthMs = 0L
        _lastSyncedAtMs.value = null
        _accountState.value = AccountState.SignedOut
        DeleteAccountOutcome.Deleted as DeleteAccountOutcome
    }.recoverCatching { err ->
        if (err is CancellationException) throw err
        if (err is FirebaseAuthRecentLoginRequiredException) {
            DeleteAccountOutcome.RequiresReauth(
                providerKind = providerKind,
                message = FirebaseErrorMapper.toUserMessage(err),
            )
        } else {
            throw IllegalStateException(FirebaseErrorMapper.toUserMessage(err), err)
        }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            tenantAuth().signOut()
        }
        lastConfirmedReauthMs = 0L
        _lastSyncedAtMs.value = null
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun requestGoogleIdCredential(activity: Activity): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(resolveWebClientId())
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val credentialManager = CredentialManager.create(activity)
        val response = credentialManager.getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private suspend fun wipeUserFirestoreData(uid: String) {
        val db = tenantFirestore()
        val userDoc = db.collection("users").document(uid)
        for (sub in listOf("backups", "preferences")) {
            val docs = userDoc.collection(sub).get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
        }
    }

    private fun needsRecentLogin(user: FirebaseUser): Boolean {
        val now = clock()
        val hasRecentReauth = lastConfirmedReauthMs > 0L && now - lastConfirmedReauthMs <= RECENT_AUTH_WINDOW_MS
        val signInTs = user.metadata?.lastSignInTimestamp
        return !hasRecentReauth && (signInTs == null || now - signInTs > RECENT_AUTH_WINDOW_MS)
    }

    private suspend fun <T> runAuthCall(fallback: String, block: suspend () -> T): Result<T> =
        runCatching { block() }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (err is CancellationException) throw err
                Result.failure(IllegalStateException(FirebaseErrorMapper.toUserMessage(err, fallback), err))
            },
        )

    private fun resolveProviderKind(user: FirebaseUser): AuthProviderKind =
        if (user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
            AuthProviderKind.GOOGLE
        } else {
            AuthProviderKind.EMAIL_PASSWORD
        }

    private fun FirebaseUser.toSignedInState(
        fallbackProvider: AuthProviderKind,
        fallbackName: String? = null,
        fallbackEmail: String? = null,
    ): AccountState.SignedIn {
        val kind = resolveProviderKind(this).takeIf { providerData.size > 1 } ?: fallbackProvider
        val label = if (kind == AuthProviderKind.GOOGLE) "Google + Firebase" else "Email + Firebase"
        val resolvedEmail = email ?: fallbackEmail.orEmpty()
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: resolvedEmail.substringBefore('@').ifBlank { "OccluDeck User" }
        return AccountState.SignedIn(
            uid = uid,
            displayName = resolvedName,
            email = resolvedEmail,
            provider = label,
            providerKind = kind,
            isPreviewSession = false,
        )
    }

    private companion object {
        const val DOC_LATEST_BACKUP = "latest"
        const val DOC_APP_PREFS = "app_settings"
        const val RECENT_AUTH_WINDOW_MS = 4 * 60 * 1000L
    }
}
