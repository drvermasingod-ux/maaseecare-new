package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    // A restored Firebase custom-token session is already canonical. Never silently
    // create a second Firebase Google UID here; Google login must go through the Worker.
    if (Firebase.auth.currentUser != null) onAuthSuccess() else onUnauthenticated()
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activity = context as? Activity
            if (activity == null) {
                onAuthError("Unable to start Google Sign-In from non-Activity context")
                return@launch
            }
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            val diag = buildAuthDiagnostic(
                context = context,
                errorCode = "GOOGLE_SIGN_IN_CANCELLED_OR_DISMISSED",
                provider = "google",
                throwable = e
            )
            Log.w("Auth", diag, e)
            // Only treat a genuine user dismissal as "cancelled". Other dismissal-like
            // failures (WebView/popup-blocked, COOP/redirect, origin/domain or config
            // errors) are surfaced as actionable errors instead of masking them.
            if (isUserDismissal(e)) {
                onAuthCancelled()
            } else {
                onAuthError(e.localizedMessage ?: "Google sign-in was interrupted. Please try again, or continue with Email & Password.")
            }
        } catch (e: Exception) {
            val diag = buildAuthDiagnostic(
                context = context,
                errorCode = e::class.simpleName ?: "GOOGLE_SIGN_IN_FAILED",
                provider = "google",
                throwable = e
            )
            Log.e("Auth", diag, e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

suspend fun signInWithWorkerCustomToken(customToken: String): Result<Unit> {
    if (customToken.isBlank()) {
        return Result.failure(IllegalArgumentException("Missing custom authentication token."))
    }
    return try {
        Firebase.auth.signInWithCustomToken(customToken).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e("Auth", "Custom token sign-in failed", e)
        Result.failure(e)
    }
}

data class VerifiedGoogleAccount(
    val email: String,
    val displayName: String,
    val idToken: String
)

fun verifyGoogleAccountOnlyForSignup(
    context: Context,
    credentialManager: CredentialManager,
    onVerified: (VerifiedGoogleAccount) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
    onCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activity = context as? Activity
            if (activity == null) {
                onError("Unable to verify Google account from non-Activity context")
                return@launch
            }
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                onVerified(
                    VerifiedGoogleAccount(
                        email = googleCred.id,
                        displayName = googleCred.displayName.orEmpty(),
                        idToken = googleCred.idToken
                    )
                )
            } else {
                onError("Unexpected credential type during Gmail verification")
            }
        } catch (e: GetCredentialCancellationException) {
            val diag = buildAuthDiagnostic(
                context = context,
                errorCode = "GMAIL_VERIFICATION_CANCELLED_OR_DISMISSED",
                provider = "google",
                throwable = e
            )
            Log.w("Auth", diag, e)
            if (isUserDismissal(e)) {
                onCancelled()
            } else {
                onError(e.localizedMessage ?: "Gmail verification was interrupted. Please try again, or continue with Email & Password.")
            }
        } catch (e: Exception) {
            val diag = buildAuthDiagnostic(
                context = context,
                errorCode = e::class.simpleName ?: "GMAIL_VERIFICATION_FAILED",
                provider = "google",
                throwable = e
            )
            Log.e("Auth", diag, e)
            onError(e.localizedMessage ?: "Gmail verification failed")
        }
    }
}

fun isUserDismissal(e: GetCredentialCancellationException): Boolean {
    val msg = (e.message ?: "").lowercase()
    // Credential Manager uses these messages for a genuine user dismissal.
    return msg.contains("cancel") || msg.contains("dismiss") || msg.contains("user")
}

fun buildAuthDiagnostic(
    context: Context,
    errorCode: String,
    provider: String,
    throwable: Throwable
): String {
    val ua = System.getProperty("http.agent") ?: ""
    val isWebView = ua.contains("WebView", ignoreCase = true) ||
        context.javaClass.name.contains("WebView", ignoreCase = true)
    // Best-effort detection of an APK wrapper / standalone PWA shell.
    val isStandalone = try {
        context is Activity && context.intent?.categories?.contains("android.intent.category.LAUNCHER") == true
    } catch (_: Exception) {
        false
    }
    return "AuthDiagnostic{errorCode=$errorCode, provider=$provider, origin=${context.packageName}, " +
        "userAgent=$ua, isWebView=$isWebView, isStandalone=$isStandalone, " +
        "throwable=${throwable::class.simpleName}: ${throwable.message}}"
}

suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> {
    if (idToken.isBlank()) {
        return Result.failure(IllegalArgumentException("Missing Google ID token."))
    }
    return try {
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e("Auth", "Google ID token sign-in failed", e)
        Result.failure(e)
    }
}

