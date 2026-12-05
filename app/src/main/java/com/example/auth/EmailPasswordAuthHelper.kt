package com.example.auth

import com.example.core.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/**
 * Validates an email address format before submitting to Firebase Authentication.
 */
fun validateEmail(email: String, language: AppLanguage): String? {
    val trimmed = email.trim()
    if (trimmed.isEmpty() || !EMAIL_REGEX.matches(trimmed)) {
        return if (language == AppLanguage.HINDI) {
            "कृपया एक मान्य ईमेल पता दर्ज करें।"
        } else {
            "Please enter a valid email address."
        }
    }
    return null
}

/**
 * Validates password strength (minimum 6 characters as required by Firebase Authentication).
 */
fun validatePassword(password: String, language: AppLanguage): String? {
    if (password.length < 6) {
        return if (language == AppLanguage.HINDI) {
            "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।"
        } else {
            "Password must be at least 6 characters."
        }
    }
    return null
}

/**
 * Pure bilingual mapper for Firebase Authentication error codes and network failures.
 * Never exposes sensitive credentials or internal stack traces.
 */
fun mapEmailAuthErrorCode(
    errorCode: String?,
    isNetworkError: Boolean,
    language: AppLanguage,
): String {
    val isHindi = language == AppLanguage.HINDI
    if (isNetworkError) {
        return if (isHindi) {
            "नेटवर्क त्रुटि। कृपया अपना इंटरनेट कनेक्शन जाँचें और पुनः प्रयास करें।"
        } else {
            "Network error. Please check your internet connection and try again."
        }
    }
    return when (errorCode) {
        "ERROR_WEAK_PASSWORD" -> if (isHindi) {
            "यह पासवर्ड बहुत कमजोर है। कृपया कम से कम 6 अक्षरों का मजबूत पासवर्ड चुनें।"
        } else {
            "Password is too weak. Please choose a stronger password (6+ characters)."
        }

        "ERROR_EMAIL_ALREADY_IN_USE" -> if (isHindi) {
            "इस ईमेल से पहले से एक खाता मौजूद है। कृपया साइन इन करें या Google से जारी रखें।"
        } else {
            "An account with this email already exists. Please sign in or continue with Google."
        }

        "ERROR_USER_NOT_FOUND" -> if (isHindi) {
            "इस ईमेल से कोई खाता नहीं मिला। कृपया नया खाता बनाएँ या Google से लॉगिन करें।"
        } else {
            "No account was found for this email. Please register or sign in with Google."
        }

        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_EMAIL" -> if (isHindi) {
            "ईमेल या पासवर्ड गलत है। कृपया पुनः जाँचें।"
        } else {
            "Incorrect email or password. Please check and try again."
        }

        "ERROR_OPERATION_NOT_ALLOWED" -> if (isHindi) {
            "ईमेल/पासवर्ड साइन-इन अभी Firebase Console में सक्षम नहीं है। कृपया Google से जारी रखें।"
        } else {
            "Email/Password sign-in is not yet enabled in Firebase Console. Please continue with Google or enable Email/Password in Firebase Auth."
        }

        "ERROR_TOO_MANY_REQUESTS" -> if (isHindi) {
            "बहुत अधिक प्रयास। कृपया कुछ देर बाद पुनः प्रयास करें।"
        } else {
            "Too many attempts. Please wait a moment and try again."
        }

        else -> if (isHindi) {
            "साइन-इन पूरा नहीं हो सका। कृपया पुनः प्रयास करें।"
        } else {
            "Sign-in could not be completed. Please try again."
        }
    }
}

/**
 * Maps Firebase Auth and network exceptions into friendly bilingual error messages.
 * Never exposes sensitive credentials or internal stack traces.
 */
fun mapEmailAuthError(error: Throwable, language: AppLanguage): String {
    val isNetwork = error is FirebaseNetworkException
    val code = when (error) {
        is FirebaseAuthWeakPasswordException -> "ERROR_WEAK_PASSWORD"
        is FirebaseAuthUserCollisionException -> "ERROR_EMAIL_ALREADY_IN_USE"
        is FirebaseAuthInvalidUserException -> "ERROR_USER_NOT_FOUND"
        is FirebaseAuthInvalidCredentialsException -> "ERROR_INVALID_CREDENTIAL"
        is FirebaseAuthException -> error.errorCode
        else -> null
    }
    return mapEmailAuthErrorCode(errorCode = code, isNetworkError = isNetwork, language = language)
}

/**
 * Signs in an existing user using real Firebase Authentication Email & Password.
 * Never logs or persists raw passwords locally.
 */
fun signInWithEmailPassword(
    email: String,
    password: String,
    language: AppLanguage,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    firebaseAuth: FirebaseAuth = Firebase.auth,
) {
    validateEmail(email, language)?.let { onError(it); return }
    validatePassword(password, language)?.let { onError(it); return }

    scope.launch {
        try {
            firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            onSuccess()
        } catch (t: Throwable) {
            onError(mapEmailAuthError(t, language))
        }
    }
}

/**
 * Registers a new user with real Firebase Authentication Email & Password,
 * updates their display name if provided, and sends a verification email.
 */
fun registerWithEmailPassword(
    displayName: String,
    email: String,
    password: String,
    language: AppLanguage,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    firebaseAuth: FirebaseAuth = Firebase.auth,
) {
    validateEmail(email, language)?.let { onError(it); return }
    validatePassword(password, language)?.let { onError(it); return }

    scope.launch {
        try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            val trimmedName = displayName.trim()
            if (user != null && trimmedName.isNotEmpty()) {
                runCatching {
                    user.updateProfile(
                        userProfileChangeRequest { this.displayName = trimmedName },
                    ).await()
                }
            }
            if (user != null && !user.isEmailVerified) {
                runCatching { user.sendEmailVerification().await() }
            }
            onSuccess()
        } catch (t: Throwable) {
            onError(mapEmailAuthError(t, language))
        }
    }
}

/**
 * Sends a real Firebase password reset email.
 */
fun sendPasswordReset(
    email: String,
    language: AppLanguage,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    firebaseAuth: FirebaseAuth = Firebase.auth,
) {
    validateEmail(email, language)?.let { onError(it); return }

    scope.launch {
        try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            onSuccess()
        } catch (t: Throwable) {
            onError(mapEmailAuthError(t, language))
        }
    }
}

/**
 * Resends the Firebase email verification link for the currently signed-in email/password account.
 */
fun resendEmailVerification(
    language: AppLanguage,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    firebaseAuth: FirebaseAuth = Firebase.auth,
) {
    val user = firebaseAuth.currentUser
    if (user == null) {
        onError(
            if (language == AppLanguage.HINDI) "कोई सक्रिय खाता नहीं मिला।" else "No signed-in account found.",
        )
        return
    }
    scope.launch {
        try {
            user.sendEmailVerification().await()
            onSuccess()
        } catch (t: Throwable) {
            onError(mapEmailAuthError(t, language))
        }
    }
}
