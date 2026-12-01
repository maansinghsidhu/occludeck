package io.appfactory.occludeck.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Converts Firebase Auth, Firestore, and Credential Manager failures into clear user-facing copy. */
internal object FirebaseErrorMapper {
    fun toUserMessage(error: Throwable, fallback: String = "Something went wrong. Please try again."): String =
        when (error) {
            is GetCredentialCancellationException -> "Google sign-in was cancelled."
            is NoCredentialException -> "No Google account was found on this device. Try Email & Password instead."
            is FirebaseNetworkException -> "You appear to be offline. Check your connection and try again."
            is FirebaseAuthWeakPasswordException -> "Choose a stronger password (at least 6 characters)."
            is FirebaseAuthUserCollisionException ->
                "An account with this email already exists. Try signing in instead."
            is FirebaseAuthInvalidUserException ->
                "No account matches that email address. Double-check or create a new account."
            is FirebaseAuthInvalidCredentialsException ->
                "Email or password is incorrect. Double-check your details or tap Forgot Password."
            is FirebaseAuthRecentLoginRequiredException ->
                "For your security, please verify your sign-in before deleting your account."
            is FirebaseAuthException -> mapAuthCode(error.errorCode, fallback)
            is FirebaseFirestoreException -> mapFirestoreCode(error.code)
            else -> error.message?.takeIf { it.isNotBlank() && !it.contains("Exception") } ?: fallback
        }

    private fun mapAuthCode(code: String, fallback: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method isn't enabled yet. Try Google or Preview mode."
        else -> fallback
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Cloud sync is unreachable offline. Your local decks are safe."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Cloud sync permission denied. Please sign out and sign back in."
        else -> "Cloud sync could not complete right now. Your local decks remain safe."
    }
}
