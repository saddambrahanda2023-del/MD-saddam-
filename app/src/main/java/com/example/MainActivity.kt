package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthSessionViewModel
import com.example.auth.SessionDestination
import com.example.auth.SessionStatus
import com.example.auth.SharedPrefsExplicitSignOutStore
import com.example.core.AppLanguage
import com.example.core.AppPreferencesController
import com.example.core.AppStrings
import com.example.core.AppThemeMode
import com.example.core.SharedPrefsAppPreferencesStore
import com.example.core.configureAppCheck
import com.example.ui.DashboardShell
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SignupScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SaddamAiProTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private enum class AuthRoute {
    LOGIN,
    SIGNUP,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge with dark royal transparent system bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            SaddamAiProApp()
        }
    }
}

@Composable
fun SaddamAiProApp() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val preferencesController = remember(context) {
        AppPreferencesController(SharedPrefsAppPreferencesStore(context))
    }
    val appPreferences by preferencesController.preferences.collectAsStateWithLifecycle()

    // ViewModel-scoped single AuthStateListener + persisted explicit sign-out flag survives
    // recompositions, configuration changes, and app restarts.
    val authSessionViewModel: AuthSessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AuthSessionViewModel(
                    firebaseAuth = Firebase.auth,
                    explicitSignOutStore = SharedPrefsExplicitSignOutStore(app.applicationContext),
                )
            }
        },
    )
    val sessionStatus by authSessionViewModel.sessionStatus.collectAsStateWithLifecycle()
    val destination by authSessionViewModel.destination.collectAsStateWithLifecycle()
    val isSigningOut by authSessionViewModel.isSigningOut.collectAsStateWithLifecycle()

    var authRoute by rememberSaveable { mutableStateOf(AuthRoute.LOGIN) }
    var selectedLanguageCode by rememberSaveable { mutableStateOf(appPreferences.preferredLanguageCode) }
    var pendingDisplayName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingLanguageCode by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedLanguage = remember(selectedLanguageCode) { AppLanguage.fromCode(selectedLanguageCode) }
    val copy = remember(selectedLanguage) { AppStrings.forLanguage(selectedLanguage) }

    LaunchedEffect(appPreferences.themeMode) {
        val isDark = appPreferences.themeMode == AppThemeMode.DARK
        activity?.enableEdgeToEdge(
            statusBarStyle = if (isDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (isDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
        )
    }

    // Keep live FirebaseAuth state synced on warm resume without ever dropping a valid session.
    DisposableEffect(lifecycleOwner, authSessionViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                authSessionViewModel.syncSessionOnForeground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Wait for the first Compose frame to commit before invoking CredentialManager so
    // MainActivity's initial SurfaceSyncGroup transaction finishes without stalling.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        authSessionViewModel.maybeRunSilentAutoSignIn(
            context = context,
            credentialManager = credentialManager,
        )
    }

    SaddamAiProTheme(
        isHindi = selectedLanguage == AppLanguage.HINDI,
        themeMode = appPreferences.themeMode,
        royalPreset = appPreferences.royalPreset,
        fontSize = appPreferences.fontSize,
    ) {
        when (destination) {
            SessionDestination.SPLASH -> {
                SplashScreen(
                    copy = copy,
                    onSplashFinished = { authSessionViewModel.onSplashAnimationFinished() },
                )
            }

            SessionDestination.LOGIN -> {
                when (authRoute) {
                    AuthRoute.LOGIN -> {
                        LoginScreen(
                            copy = copy,
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = { lang ->
                                selectedLanguageCode = lang.code
                                preferencesController.setPreferredLanguage(lang)
                            },
                            authScope = authSessionViewModel.authCoroutineScope,
                            onBeforeAuth = {
                                pendingDisplayName = null
                                pendingLanguageCode = selectedLanguage.code
                            },
                            onAuthSuccess = {
                                authRoute = AuthRoute.LOGIN
                                authSessionViewModel.onInteractiveSignInSuccess()
                            },
                            onNavigateToSignup = {
                                authRoute = AuthRoute.SIGNUP
                            },
                        )
                    }

                    AuthRoute.SIGNUP -> {
                        SignupScreen(
                            copy = copy,
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = { lang ->
                                selectedLanguageCode = lang.code
                                preferencesController.setPreferredLanguage(lang)
                            },
                            authScope = authSessionViewModel.authCoroutineScope,
                            onPrepareSignupProfile = { name, lang ->
                                pendingDisplayName = name.ifBlank { null }
                                pendingLanguageCode = lang.code
                                selectedLanguageCode = lang.code
                                preferencesController.setPreferredLanguage(lang)
                            },
                            onCancelSignupProfile = {
                                pendingDisplayName = null
                                pendingLanguageCode = null
                            },
                            onSignupSuccess = { name, lang ->
                                pendingDisplayName = name.ifBlank { null }
                                pendingLanguageCode = lang.code
                                selectedLanguageCode = lang.code
                                preferencesController.setPreferredLanguage(lang)
                                authRoute = AuthRoute.LOGIN
                                authSessionViewModel.onInteractiveSignInSuccess()
                            },
                            onNavigateToLogin = {
                                authRoute = AuthRoute.LOGIN
                            },
                        )
                    }
                }
            }

            SessionDestination.HOME -> {
                val authenticatedUser = (sessionStatus as? SessionStatus.Authenticated)?.user
                if (authenticatedUser != null) {
                    // Key composition by uid so signing out or switching accounts disposes old state cleanly.
                    key(authenticatedUser.uid) {
                        DashboardShell(
                            currentUser = authenticatedUser,
                            pendingDisplayName = pendingDisplayName,
                            pendingLanguage = pendingLanguageCode?.let { AppLanguage.fromCode(it) },
                            appPreferences = appPreferences,
                            preferencesController = preferencesController,
                            isSigningOut = isSigningOut,
                            onLanguageSynced = { lang ->
                                selectedLanguageCode = lang.code
                                preferencesController.setPreferredLanguage(lang)
                            },
                            onRequestSignOut = {
                                authSessionViewModel.performSignOut(
                                    credentialManager = credentialManager,
                                    onCompleted = {
                                        pendingDisplayName = null
                                        pendingLanguageCode = null
                                        authRoute = AuthRoute.LOGIN
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060E26)
@Composable
private fun SplashScreenPreview() {
    SaddamAiProTheme {
        SplashScreen(
            copy = AppStrings.forLanguage(AppLanguage.ENGLISH),
            onSplashFinished = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060E26)
@Composable
private fun LoginScreenPreview() {
    SaddamAiProTheme {
        LoginScreen(
            copy = AppStrings.forLanguage(AppLanguage.ENGLISH),
            selectedLanguage = AppLanguage.ENGLISH,
            onSelectLanguage = {},
            onAuthSuccess = {},
            onNavigateToSignup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF060E26)
@Composable
private fun SignupScreenPreview() {
    SaddamAiProTheme {
        SignupScreen(
            copy = AppStrings.forLanguage(AppLanguage.ENGLISH),
            selectedLanguage = AppLanguage.ENGLISH,
            onSelectLanguage = {},
            onSignupSuccess = { _, _ -> },
            onNavigateToLogin = {},
        )
    }
}
