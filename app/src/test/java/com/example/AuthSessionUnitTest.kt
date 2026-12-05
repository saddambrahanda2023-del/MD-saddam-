package com.example

import com.example.auth.AuthSessionCoordinator
import com.example.auth.InMemoryExplicitSignOutStore
import com.example.auth.SessionDestination
import com.example.auth.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSessionUnitTest {

    @Test
    fun `reopening app with persisted firebase user opens home screen directly`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator(initialUser = "uid_saddam_123", explicitSignOutStore = store)

        val status = coordinator.status.value
        val destination = AuthSessionCoordinator.resolveDestination(status, coordinator.splashMinElapsed.value)

        assertTrue(status is SessionStatus.Authenticated)
        assertEquals("uid_saddam_123", (status as SessionStatus.Authenticated).user)
        assertEquals(SessionDestination.HOME, destination)
        assertFalse(coordinator.shouldRunSilentAutoSignIn())
        assertFalse(store.isExplicitlySignedOut())
    }

    @Test
    fun `cold start without cached user checks silent restore before showing login`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)

        // Starts in Checking -> Splash (never flashes Login prematurely)
        assertEquals(SessionStatus.Checking, coordinator.status.value)
        assertEquals(
            SessionDestination.SPLASH,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )
        assertTrue(coordinator.shouldRunSilentAutoSignIn())

        // Silent restore starts; transient null AuthStateListener emissions are ignored while checking
        coordinator.markAutoSignInStarted()
        coordinator.onAuthStateChanged(null)
        assertEquals(SessionStatus.Checking, coordinator.status.value)
        assertEquals(
            SessionDestination.SPLASH,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, splashMinElapsed = true),
        )

        // Silent restore completes with no session + splash finished -> Login Screen
        coordinator.onAutoSignInFinished(restoredUser = null)
        coordinator.onSplashMinDurationElapsed()
        assertEquals(SessionStatus.Unauthenticated, coordinator.status.value)
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )
        assertFalse(coordinator.shouldRunSilentAutoSignIn())
    }

    @Test
    fun `cold start silent session restore opens home directly without flashing login`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)

        coordinator.markAutoSignInStarted()
        coordinator.onAutoSignInFinished(restoredUser = "uid_restored_456")

        assertEquals(SessionStatus.Authenticated("uid_restored_456"), coordinator.status.value)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )
        assertFalse(store.isExplicitlySignedOut())
    }

    @Test
    fun `interactive login transitions immediately to home and ignores duplicate callbacks`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)
        coordinator.markAutoSignInStarted()
        coordinator.onAutoSignInFinished(null)
        coordinator.onSplashMinDurationElapsed()
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )

        // Interactive Google Sign-In succeeds
        coordinator.onInteractiveSignInSuccess("uid_google_789")
        assertEquals(SessionStatus.Authenticated("uid_google_789"), coordinator.status.value)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )
        assertFalse(store.isExplicitlySignedOut())

        // Subsequent AuthStateListener emission with same user keeps Home steady
        coordinator.onAuthStateChanged("uid_google_789")
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )
    }

    @Test
    fun `logout persists explicit sign out across restart and blocks immediate auto re-login`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator(initialUser = "uid_saddam_123", explicitSignOutStore = store)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )

        // Explicit sign-out starts and completes
        coordinator.onSignOutRequested()
        coordinator.onSignOutCompleted()

        assertTrue(coordinator.hasExplicitlySignedOut)
        assertTrue(store.isExplicitlySignedOut())
        assertFalse(coordinator.shouldRunSilentAutoSignIn())
        assertEquals(SessionStatus.Unauthenticated, coordinator.status.value)
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )

        // App restarts after explicit logout -> skips silent auto-sign-in and goes cleanly to Login
        val restartedAfterLogout = AuthSessionCoordinator<String>(
            initialUser = null,
            explicitSignOutStore = store,
        )
        assertTrue(restartedAfterLogout.hasExplicitlySignedOut)
        assertFalse(restartedAfterLogout.shouldRunSilentAutoSignIn())
        assertEquals(SessionStatus.Unauthenticated, restartedAfterLogout.status.value)
        restartedAfterLogout.onSplashMinDurationElapsed()
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(
                restartedAfterLogout.status.value,
                restartedAfterLogout.splashMinElapsed.value,
            ),
        )
    }

    @Test
    fun `re-login after logout clears explicit sign out flag and persists across subsequent restarts`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = true)

        // 1. User opens app while signed out -> Login Screen
        val loginSession = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)
        loginSession.onSplashMinDurationElapsed()
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(loginSession.status.value, loginSession.splashMinElapsed.value),
        )

        // 2. User logs in again -> explicit sign-out flag cleared, immediately opens Home
        loginSession.onInteractiveSignInSuccess("uid_relogged_555")
        assertFalse(store.isExplicitlySignedOut())
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(loginSession.status.value, loginSession.splashMinElapsed.value),
        )

        // 3. App restarts with cached Firebase user -> opens Home directly
        val warmRestart = AuthSessionCoordinator(initialUser = "uid_relogged_555", explicitSignOutStore = store)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(warmRestart.status.value, warmRestart.splashMinElapsed.value),
        )

        // 4. Even if local Firebase cache was cleared without explicit sign-out, silent restore is eligible
        val cacheClearedRestart = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)
        assertTrue(cacheClearedRestart.shouldRunSilentAutoSignIn())
        cacheClearedRestart.markAutoSignInStarted()
        cacheClearedRestart.onAutoSignInFinished("uid_relogged_555")
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(
                cacheClearedRestart.status.value,
                cacheClearedRestart.splashMinElapsed.value,
            ),
        )
    }

    @Test
    fun `foreground resume preserves authenticated session and promotes restored firebase user`() {
        val store = InMemoryExplicitSignOutStore(initialSignedOut = false)
        val coordinator = AuthSessionCoordinator(initialUser = "uid_active_777", explicitSignOutStore = store)

        // Foreground resume with live user keeps Home without resetting state
        coordinator.onForegroundSessionCheck("uid_active_777")
        assertEquals(SessionStatus.Authenticated("uid_active_777"), coordinator.status.value)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )

        // Foreground resume with null does NOT prematurely destroy an active authenticated session
        coordinator.onForegroundSessionCheck(null)
        assertEquals(SessionStatus.Authenticated("uid_active_777"), coordinator.status.value)
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(coordinator.status.value, coordinator.splashMinElapsed.value),
        )

        // Late AuthStateListener emission after temporary unauthenticated state immediately promotes to Home
        val delayedCoordinator = AuthSessionCoordinator<String>(initialUser = null, explicitSignOutStore = store)
        delayedCoordinator.markAutoSignInStarted()
        delayedCoordinator.onAutoSignInFinished(null)
        delayedCoordinator.onSplashMinDurationElapsed()
        assertEquals(
            SessionDestination.LOGIN,
            AuthSessionCoordinator.resolveDestination(
                delayedCoordinator.status.value,
                delayedCoordinator.splashMinElapsed.value,
            ),
        )
        delayedCoordinator.onAuthStateChanged("uid_late_888")
        assertEquals(
            SessionDestination.HOME,
            AuthSessionCoordinator.resolveDestination(
                delayedCoordinator.status.value,
                delayedCoordinator.splashMinElapsed.value,
            ),
        )
    }
}
