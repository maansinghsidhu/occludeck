package io.appfactory.occludeck.ui.screens.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.platform.AccountState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val busy: Boolean = false,
    val supportsCloudAuth: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val authCompleted: Boolean = false,
)

/** Manages optional Google & Email/Password sign-in, account creation, and password resets. */
class AuthViewModel(private val container: AppContainer) : ViewModel() {
    private val form = MutableStateFlow(AuthUiState())

    val state: StateFlow<AuthUiState> =
        combine(form, container.auth.accountState) { cur, account ->
            cur.copy(
                supportsCloudAuth = container.auth.supportsCloudAuth,
                isFirebaseConfigured = container.auth.isFirebaseConfigured,
                accountState = account,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            AuthUiState(
                supportsCloudAuth = container.auth.supportsCloudAuth,
                isFirebaseConfigured = container.auth.isFirebaseConfigured,
                accountState = container.auth.accountState.value,
            ),
        )

    fun setMode(mode: AuthMode) {
        form.update {
            it.copy(
                mode = mode,
                emailError = null,
                passwordError = null,
                bannerMessage = null,
                bannerIsError = false,
            )
        }
    }

    fun updateDisplayName(value: String) = form.update { it.copy(displayName = value) }

    fun updateEmail(value: String) = form.update { it.copy(email = value, emailError = null, bannerMessage = null) }

    fun updatePassword(value: String) =
        form.update { it.copy(password = value, passwordError = null, bannerMessage = null) }

    fun togglePasswordVisible() = form.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun clearBanner() = form.update { it.copy(bannerMessage = null, bannerIsError = false) }

    fun consumeAuthCompleted() =
        form.update { it.copy(authCompleted = false, bannerMessage = null, bannerIsError = false) }

    fun signInWithGoogle(activity: Activity?) {
        if (form.value.busy) return
        viewModelScope.launch {
            form.update { it.copy(busy = true, bannerMessage = null, bannerIsError = false) }
            val result = container.auth.signInWithGoogle(activity)
            result.fold(
                onSuccess = { signedIn ->
                    form.update {
                        it.copy(
                            busy = false,
                            authCompleted = true,
                            bannerMessage = "Signed in as ${signedIn.displayName}",
                            bannerIsError = false,
                        )
                    }
                },
                onFailure = { err ->
                    form.update {
                        it.copy(
                            busy = false,
                            bannerMessage = err.message ?: "Google sign-in could not be completed.",
                            bannerIsError = true,
                        )
                    }
                },
            )
        }
    }

    fun submitEmailAuth() {
        val cur = form.value
        if (cur.busy) return
        val emailErr = validateEmail(cur.email)
        val passErr = validatePassword(cur.password)
        if (emailErr != null || passErr != null) {
            form.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }
        viewModelScope.launch {
            form.update { it.copy(busy = true, bannerMessage = null, bannerIsError = false) }
            val result =
                if (cur.mode == AuthMode.SIGN_IN) {
                    container.auth.signInWithEmail(cur.email, cur.password)
                } else {
                    container.auth.createAccountWithEmail(cur.displayName, cur.email, cur.password)
                }
            result.fold(
                onSuccess = { signedIn ->
                    form.update {
                        it.copy(
                            busy = false,
                            password = "",
                            authCompleted = true,
                            bannerMessage = "Signed in as ${signedIn.displayName}",
                            bannerIsError = false,
                        )
                    }
                },
                onFailure = { err ->
                    form.update {
                        it.copy(
                            busy = false,
                            bannerMessage = err.message ?: "Authentication failed. Please try again.",
                            bannerIsError = true,
                        )
                    }
                },
            )
        }
    }

    fun sendPasswordReset(targetEmail: String) {
        if (form.value.busy) return
        val emailErr = validateEmail(targetEmail)
        if (emailErr != null) {
            form.update { it.copy(bannerMessage = emailErr, bannerIsError = true) }
            return
        }
        viewModelScope.launch {
            form.update { it.copy(busy = true, bannerMessage = null, bannerIsError = false) }
            val result = container.auth.sendPasswordReset(targetEmail)
            result.fold(
                onSuccess = {
                    val note =
                        if (container.auth.isFirebaseConfigured) {
                            "Password reset link sent to ${targetEmail.trim()}."
                        } else {
                            "Preview mode: password reset simulated for ${targetEmail.trim()}."
                        }
                    form.update { it.copy(busy = false, bannerMessage = note, bannerIsError = false) }
                },
                onFailure = { err ->
                    form.update {
                        it.copy(
                            busy = false,
                            bannerMessage = err.message ?: "Could not send password reset email.",
                            bannerIsError = true,
                        )
                    }
                },
            )
        }
    }

    internal companion object {
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        private const val MIN_PASSWORD_LEN = 6

        fun validateEmail(raw: String): String? {
            val trimmed = raw.trim()
            return when {
                trimmed.isEmpty() -> "Enter your email address."
                !EMAIL_REGEX.matches(trimmed) -> "Enter a valid email address."
                else -> null
            }
        }

        fun validatePassword(raw: String): String? = when {
            raw.isEmpty() -> "Enter your password."
            raw.length < MIN_PASSWORD_LEN -> "Password must be at least $MIN_PASSWORD_LEN characters."
            else -> null
        }
    }
}
