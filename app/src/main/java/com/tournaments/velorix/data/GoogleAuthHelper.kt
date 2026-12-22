package com.tournaments.velorix.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.tournaments.velorix.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun attemptSilentGoogleSignIn(context: Context): Boolean {
    val activity = context.findActivity() ?: return false
    val webClientId = context.getString(R.string.default_web_client_id)
    if (webClientId.isBlank()) return false
    return try {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        signInFirebaseWithCredential(result.credential)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
        false
    }
}

suspend fun interactiveGoogleSignIn(context: Context): Result<Unit> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("Unable to locate Activity context."))
    val webClientId = context.getString(R.string.default_web_client_id)
    if (webClientId.isBlank()) {
        return Result.failure(IllegalStateException("Google Sign-In client ID is missing."))
    }
    val startedAt = System.currentTimeMillis()
    return try {
        // Exactly one credential option per request for API 36 responsiveness
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val ok = signInFirebaseWithCredential(result.credential)
        if (ok) Result.success(Unit)
        else Result.failure(IllegalStateException("Unsupported Google credential type."))
    } catch (e: GetCredentialCancellationException) {
        val elapsedMs = System.currentTimeMillis() - startedAt
        val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            ?: e.localizedMessage?.takeIf { it.isNotBlank() }
        Log.w(TAG, "Google Sign-In cancelled (${elapsedMs}ms): $detail", e)
        if (elapsedMs < 1500L || !detail.isNullOrBlank()) {
            val hint = buildString {
                append("Google Sign-In was rejected by Play Services")
                if (!detail.isNullOrBlank()) append(" ($detail)")
                append(". Verify this APK's SHA-1 is registered in Firebase Console, or sign in with Email.")
            }
            Result.failure(IllegalStateException(hint, e))
        } else {
            Result.failure(e)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            ?: e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: e.type
        Log.e(TAG, "Credential Manager sign-in failed: $detail", e)
        Result.failure(IllegalStateException("Google Sign-In failed ($detail).", e))
    } catch (e: Exception) {
        Log.e(TAG, "Firebase Google sign-in failed", e)
        Result.failure(e)
    }
}

private suspend fun signInFirebaseWithCredential(credential: androidx.credentials.Credential): Boolean {
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        Firebase.auth.signInWithCredential(firebaseCred).await()
        return true
    }
    return false
}

suspend fun safeGoogleSignOut(context: Context) {
    withContext(NonCancellable) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Credential state clear warning: ${e.message}")
        }
        Firebase.auth.signOut()
    }
}

suspend fun signInWithEmailPassword(identifier: String, password: String): Result<Unit> {
    val cleanId = identifier.trim()
    if (cleanId.isBlank() || password.isBlank()) {
        return Result.failure(IllegalArgumentException("Please enter your email and password."))
    }
    if (!cleanId.contains("@")) {
        return Result.failure(IllegalArgumentException("Enter a valid email address, or tap Sign in with Google below."))
    }
    return try {
        Firebase.auth.signInWithEmailAndPassword(cleanId, password).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = e.localizedMessage ?: "Sign-in failed."
        val friendly = if (msg.contains("CONFIGURATION_NOT_FOUND", true) || msg.contains("OPERATION_NOT_ALLOWED", true)) {
            "Email sign-in is disabled on this arena server. Please tap Sign in with Google below."
        } else msg
        Result.failure(IllegalStateException(friendly, e))
    }
}

suspend fun registerWithEmailPassword(identifier: String, password: String): Result<Unit> {
    val cleanId = identifier.trim()
    if (!cleanId.contains("@")) {
        return Result.failure(IllegalArgumentException("Please enter a valid email address to register."))
    }
    if (password.length < 6) {
        return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
    }
    return try {
        Firebase.auth.createUserWithEmailAndPassword(cleanId, password).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = e.localizedMessage ?: "Registration failed."
        val friendly = if (msg.contains("CONFIGURATION_NOT_FOUND", true) || msg.contains("OPERATION_NOT_ALLOWED", true)) {
            "Use Sign in with Google below to instantly create your Velorix account."
        } else msg
        Result.failure(IllegalStateException(friendly, e))
    }
}

suspend fun sendPasswordReset(email: String): Result<Unit> {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@")) {
        return Result.failure(IllegalArgumentException("Enter your registered email address first."))
    }
    return try {
        Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to send password reset email.", e))
    }
}
