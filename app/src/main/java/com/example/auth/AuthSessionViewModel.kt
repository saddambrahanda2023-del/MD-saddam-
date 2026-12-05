package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AuthSession"
private const val SILENT_RESTORE_TIMEOUT_MS = 6_000L
private const val AUTH_PREFS_NAME = "saddam_ai_auth_prefs"
private const val KEY_EXPLICITLY_SIGNED_OUT = "explicitly_signed_out"

enum class SessionDestination {
    SPLASH,
    LOGIN,
    HOME,
}

sealed interface SessionStatus<out U> {
    data object Checking : SessionStatus<Nothing>
    data class Authenticated<U>(val user: U) : SessionStatus<U>
    data object Unauthenticated : SessionStatus<Nothing>
}

/**
 * Stores ONLY whether the user intentionally clicked Sign Out.
 * Firebase Auth itself manages secure session tokens on disk; this flag prevents
 * Credential Manager silent auto-sign-in from immediately re-logging a user who explicitly
 * tapped Sign Out, while allowing seamless session restoration on restart when they did not.
 */
interface ExplicitSignOutStore {
    fun isExplicitlySignedOut(): Boolean
    fun setExplicitlySignedOut(signedOut: Boolean)
}

class InMemoryExplicitSignOutStore(
    initialSignedOut: Boolean = false,
) : ExplicitSignOutStore {
    private var signedOut: Boolean = initialSignedOut
    override fun isExplicitlySignedOut(): Boolean = signedOut
    override fun setExplicitlySignedOut(signedOut: Boolean) {
        this.signedOut = signedOut
    }
}

class SharedPrefsExplicitSignOutStore(
    context: Context,
) : ExplicitSignOutStore {
    private val prefs = context.applicationContext.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)

    override fun isExplicitlySignedOut(): Boolean =
        prefs.getBoolean(KEY_EXPLICITLY_SIGNED_OUT, false)

    override fun setExplicitlySignedOut(signedOut: Boolean) {
        prefs.edit().putBoolean(KEY_EXPLICITLY_SIGNED_OUT, signedOut).apply()
    }
}

/**
 * Pure, deterministic session coordinator that governs startup session restoration,
 * Login <-> Home routing, and Sign-Out transitions without UI flickers or repeated login screens.
 */
class AuthSessionCoordinator<U>(
    initialUser: U?,
    private val explicitSignOutStore: ExplicitSignOutStore = InMemoryExplicitSignOutStore(false),
) {
    private val initiallySignedOut: Boolean =
        if (initialUser != null) {
            explicitSignOutStore.setExplicitlySignedOut(false)
            false
        } else {
            explicitSignOutStore.isExplicitlySignedOut()
        }

    private val _status = MutableStateFlow<SessionStatus<U>>(
        when {
            initialUser != null -> SessionStatus.Authenticated(initialUser)
            initiallySignedOut -> SessionStatus.Unauthenticated
            else -> SessionStatus.Checking
        },
    )
    val status: StateFlow<SessionStatus<U>> = _status.asStateFlow()

    // Returning logged-in users open Home directly without waiting on the splash intro.
    private val _splashMinElapsed = MutableStateFlow(initialUser != null)
    val splashMinElapsed: StateFlow<Boolean> = _splashMinElapsed.asStateFlow()

    var hasExplicitlySignedOut: Boolean = initiallySignedOut
        private set

    var autoSignInAttempted: Boolean = initialUser != null || initiallySignedOut
        private set

    private var autoSignInInProgress: Boolean = false

    fun shouldRunSilentAutoSignIn(): Boolean =
        _status.value is SessionStatus.Checking &&
            !hasExplicitlySignedOut &&
            !autoSignInAttempted &&
            !autoSignInInProgress

    fun markAutoSignInStarted() {
        autoSignInAttempted = true
        autoSignInInProgress = true
    }

    fun onAutoSignInFinished(restoredUser: U?) {
        autoSignInInProgress = false
        if (restoredUser != null) {
            hasExplicitlySignedOut = false
            explicitSignOutStore.setExplicitlySignedOut(false)
            _splashMinElapsed.value = true
            _status.value = SessionStatus.Authenticated(restoredUser)
        } else if (_status.value !is SessionStatus.Authenticated) {
            _status.value = SessionStatus.Unauthenticated
        }
    }

    fun onAuthStateChanged(user: U?) {
        if (user != null) {
            hasExplicitlySignedOut = false
            explicitSignOutStore.setExplicitlySignedOut(false)
            autoSignInAttempted = true
            autoSignInInProgress = false
            _splashMinElapsed.value = true
            _status.value = SessionStatus.Authenticated(user)
            return
        }

        // Ignore null emissions while silent auto-sign-in is still checking on cold start.
        if (autoSignInInProgress && !hasExplicitlySignedOut) {
            return
        }

        val current = _status.value
        if (current is SessionStatus.Authenticated || hasExplicitlySignedOut) {
            _splashMinElapsed.value = true
            _status.value = SessionStatus.Unauthenticated
        } else if (autoSignInAttempted) {
            _status.value = SessionStatus.Unauthenticated
        }
    }

    /**
     * Safe foreground sync when the app returns from background: promotes/preserves any live
     * FirebaseAuth session without ever tearing down or resetting an authenticated user.
     */
    fun onForegroundSessionCheck(currentUser: U?) {
        if (currentUser != null) {
            hasExplicitlySignedOut = false
            explicitSignOutStore.setExplicitlySignedOut(false)
            autoSignInAttempted = true
            autoSignInInProgress = false
            _splashMinElapsed.value = true
            _status.value = SessionStatus.Authenticated(currentUser)
        }
    }

    fun onInteractiveSignInSuccess(user: U) {
        hasExplicitlySignedOut = false
        explicitSignOutStore.setExplicitlySignedOut(false)
        autoSignInAttempted = true
        autoSignInInProgress = false
        _splashMinElapsed.value = true
        _status.value = SessionStatus.Authenticated(user)
    }

    fun onSignOutRequested() {
        hasExplicitlySignedOut = true
        explicitSignOutStore.setExplicitlySignedOut(true)
        autoSignInAttempted = true
        autoSignInInProgress = false
    }

    fun onSignOutCompleted() {
        hasExplicitlySignedOut = true
        explicitSignOutStore.setExplicitlySignedOut(true)
        autoSignInAttempted = true
        autoSignInInProgress = false
        _splashMinElapsed.value = true
        _status.value = SessionStatus.Unauthenticated
    }

    fun onSplashMinDurationElapsed() {
        _splashMinElapsed.value = true
    }

    companion object {
        fun <U> resolveDestination(
            status: SessionStatus<U>,
            splashMinElapsed: Boolean,
        ): SessionDestination = when (status) {
            is SessionStatus.Authenticated -> SessionDestination.HOME
            is SessionStatus.Checking -> SessionDestination.SPLASH
            is SessionStatus.Unauthenticated -> {
                if (splashMinElapsed) SessionDestination.LOGIN else SessionDestination.SPLASH
            }
        }
    }
}

/**
 * Lifecycle-aware ViewModel that maintains a single stable FirebaseAuth.AuthStateListener
 * across recompositions and configuration changes, restoring persisted sessions automatically
 * and handling clean sign-out inside NonCancellable.
 */
class AuthSessionViewModel(
    private val firebaseAuth: FirebaseAuth,
    explicitSignOutStore: ExplicitSignOutStore = InMemoryExplicitSignOutStore(false),
) : ViewModel() {

    constructor() : this(Firebase.auth, InMemoryExplicitSignOutStore(false))

    private val coordinator = AuthSessionCoordinator<FirebaseUser>(
        initialUser = firebaseAuth.currentUser,
        explicitSignOutStore = explicitSignOutStore,
    )

    /**
     * Configuration-change-safe coroutine scope for interactive Google Sign-In so rotating the
     * device or resizing windows while the Google account picker is open never cancels sign-in.
     */
    val authCoroutineScope: CoroutineScope
        get() = viewModelScope

    val sessionStatus: StateFlow<SessionStatus<FirebaseUser>> = coordinator.status

    val destination: StateFlow<SessionDestination> = combine(
        coordinator.status,
        coordinator.splashMinElapsed,
    ) { status, splashDone ->
        AuthSessionCoordinator.resolveDestination(status, splashDone)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthSessionCoordinator.resolveDestination(
            coordinator.status.value,
            coordinator.splashMinElapsed.value,
        ),
    )

    private val _isSigningOut = MutableStateFlow(false)
    val isSigningOut: StateFlow<Boolean> = _isSigningOut.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        coordinator.onAuthStateChanged(auth.currentUser)
    }

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        firebaseAuth.removeAuthStateListener(authStateListener)
        super.onCleared()
    }

    fun syncSessionOnForeground() {
        coordinator.onForegroundSessionCheck(firebaseAuth.currentUser)
    }

    fun maybeRunSilentAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
    ) {
        val existingUser = firebaseAuth.currentUser
        if (existingUser != null) {
            coordinator.onAuthStateChanged(existingUser)
            return
        }
        if (!coordinator.shouldRunSilentAutoSignIn()) {
            return
        }

        coordinator.markAutoSignInStarted()
        viewModelScope.launch {
            var restoredUser: FirebaseUser? = null
            try {
                restoredUser = withTimeoutOrNull(SILENT_RESTORE_TIMEOUT_MS) {
                    performSilentAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        firebaseAuth = firebaseAuth,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Silent auto-sign-in skipped: ${e.message}")
            } finally {
                coordinator.onAutoSignInFinished(restoredUser ?: firebaseAuth.currentUser)
            }
        }
    }

    fun onSplashAnimationFinished() {
        coordinator.onSplashMinDurationElapsed()
    }

    fun onInteractiveSignInSuccess() {
        val user = firebaseAuth.currentUser
        if (user != null) {
            coordinator.onInteractiveSignInSuccess(user)
        }
    }

    fun performSignOut(
        credentialManager: CredentialManager,
        onCompleted: () -> Unit = {},
    ) {
        if (_isSigningOut.value) return
        _isSigningOut.value = true
        coordinator.onSignOutRequested()
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state during sign-out: ${e.message}")
                } finally {
                    firebaseAuth.signOut()
                    coordinator.onSignOutCompleted()
                    _isSigningOut.value = false
                    onCompleted()
                }
            }
        }
    }
}
