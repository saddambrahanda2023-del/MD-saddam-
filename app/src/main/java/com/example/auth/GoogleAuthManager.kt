package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.core.AppLanguage
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Builds an Android 16 (API 36) compliant interactive Google Sign-In request carrying
 * strictly ONE credential option (GetSignInWithGoogleOption) so the account chooser bottom sheet
 * stays responsive and opens the full Google account selector.
 */
fun buildInteractiveGoogleSignInRequest(serverClientId: String): GetCredentialRequest {
    require(serverClientId.isNotBlank()) { "serverClientId must not be blank" }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = serverClientId).build()
    return GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
}

/**
 * Builds a silent auto-sign-in request carrying strictly ONE credential option (GetGoogleIdOption)
 * for previously authorized accounts on cold startup.
 */
fun buildSilentAutoSignInRequest(serverClientId: String): GetCredentialRequest {
    require(serverClientId.isNotBlank()) { "serverClientId must not be blank" }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(serverClientId)
        .setAutoSelectEnabled(true)
        .build()
    return GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
}

fun mapAuthErrorMessage(
    exception: Throwable,
    language: AppLanguage = AppLanguage.ENGLISH,
): String {
    val isHindi = language == AppLanguage.HINDI
    return when (exception) {
        is GetCredentialCancellationException ->
            if (isHindi) {
                "Google साइन-इन रद्द किया गया। जारी रखने के लिए कृपया एक खाता चुनें।"
            } else {
                "Sign-in was cancelled. Please select a Google account to continue."
            }

        is NoCredentialException ->
            if (isHindi) {
                "इस डिवाइस पर कोई Google खाता नहीं मिला। कृपया Android सेटिंग्स में Google खाता जोड़ें और फिर प्रयास करें।"
            } else {
                "No Google account found on this device. Please add a Google account in Android Settings and try again."
            }

        is GetCredentialInterruptedException ->
            if (isHindi) {
                "साइन-इन बाधित हो गया। कृपया पुनः प्रयास करें।"
            } else {
                "Sign-in was interrupted. Please tap Continue with Google again."
            }

        is GetCredentialProviderConfigurationException ->
            if (isHindi) {
                "इस डिवाइस पर Google Play Services उपलब्ध या अपडेट नहीं हैं।"
            } else {
                "Google Play Services Credential Manager is unavailable or needs an update on this device."
            }

        is GoogleIdTokenParsingException ->
            if (isHindi) {
                "Google पहचान टोकन सत्यापित नहीं हो सका। कृपया पुनः प्रयास करें।"
            } else {
                "Unable to verify Google ID token. Please try signing in again."
            }

        is FirebaseNetworkException ->
            if (isHindi) {
                "नेटवर्क त्रुटि। कृपया अपना इंटरनेट कनेक्शन जाँचें और पुनः प्रयास करें।"
            } else {
                "Network error. Please check your internet connection and try again."
            }

        is FirebaseAuthException ->
            if (isHindi) {
                "प्रमाणीकरण विफल रहा (${exception.errorCode})। कृपया पुनः प्रयास करें।"
            } else {
                "Authentication failed (${exception.errorCode}): ${exception.localizedMessage ?: "Please try again."}"
            }

        else ->
            exception.localizedMessage?.takeIf { it.isNotBlank() }
                ?: if (isHindi) "साइन-इन विफल रहा। कृपया पुनः प्रयास करें।" else "Sign in failed. Please try again."
    }
}

/**
 * Structured suspend silent auto-sign-in using strictly ONE GetGoogleIdOption per request.
 * Uses NonCancellable for the Firebase token exchange so Activity recreation never drops
 * an in-progress session restoration.
 */
suspend fun performSilentAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    firebaseAuth: FirebaseAuth = Firebase.auth,
): FirebaseUser? {
    firebaseAuth.currentUser?.let { return it }

    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
        Log.w(TAG, "default_web_client_id not found during auto sign-in", e)
        return null
    }
    val activity = context.findActivity() ?: return null
    val request = buildSilentAutoSignInRequest(clientId)

    return try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            withContext(NonCancellable) {
                firebaseAuth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                    .user ?: firebaseAuth.currentUser
            }
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.d(TAG, "No previously authorized Google credential for silent restore")
        null
    } catch (e: Exception) {
        Log.w(TAG, "Silent auto-sign-in did not restore a session: ${e.message}")
        null
    }
}

/**
 * Silent auto-sign-in on startup using a single GetGoogleIdOption per request.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    scope.launch {
        val restoredUser = performSilentAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            firebaseAuth = Firebase.auth,
        )
        if (restoredUser != null) {
            onAuthSuccess()
        } else {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive Google Sign-In using a single GetSignInWithGoogleOption per request.
 * Opens the Google account selection sheet and signs in securely with Firebase Auth.
 * Wraps Firebase credential exchange in NonCancellable so configuration changes while
 * the account picker closes never cancel the Firebase Auth session write.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    language: AppLanguage = AppLanguage.ENGLISH,
    customDisplayName: String? = null,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String) -> Unit = {},
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(
            if (language == AppLanguage.HINDI) {
                "Google साइन-इन कॉन्फ़िगरेशन अधूरा है (default_web_client_id नहीं मिला)।"
            } else {
                "Google Sign-In configuration missing: default_web_client_id not found."
            },
        )
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError(
            if (language == AppLanguage.HINDI) {
                "वर्तमान स्क्रीन से साइन-इन प्रारंभ नहीं किया जा सका।"
            } else {
                "Unable to launch Google Sign-In from current screen."
            },
        )
        return
    }
    val request = buildInteractiveGoogleSignInRequest(clientId)
    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                withContext(NonCancellable) {
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()

                    val cleanName = customDisplayName?.trim()?.take(80)?.takeIf { it.isNotBlank() }
                    if (cleanName != null) {
                        try {
                            authResult.user?.updateProfile(
                                userProfileChangeRequest { displayName = cleanName },
                            )?.await()
                        } catch (profileErr: Exception) {
                            Log.w(TAG, "Optional FirebaseUser displayName sync failed", profileErr)
                        }
                    }
                }
                onAuthSuccess()
            } else {
                onAuthError(
                    if (language == AppLanguage.HINDI) {
                        "अमान्य Google क्रेडेंशियल प्राप्त हुआ।"
                    } else {
                        "Unexpected credential type returned from Google."
                    },
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled(mapAuthErrorMessage(e, language))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(mapAuthErrorMessage(e, language))
        }
    }
}

/**
 * Clears Credential Manager state and signs out of FirebaseAuth inside NonCancellable.
 */
fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
