package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.example.auth.buildInteractiveGoogleSignInRequest
import com.example.auth.buildSilentAutoSignInRequest
import com.example.auth.mapAuthErrorMessage
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SignupScreen
import com.example.ui.theme.SaddamAiProTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleLoginFlowRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `firebase config resources resolve non-empty web client id and named firestore database id`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val webClientId = context.getString(R.string.default_web_client_id)
        val firestoreDbId = context.getString(R.string.firestore_database_id)
        val appName = context.getString(R.string.app_name)

        assertEquals("Saddam AI Pro", appName)
        assertTrue("default_web_client_id must be generated from google-services.json", webClientId.isNotBlank())
        assertTrue("firestore_database_id must be configured", firestoreDbId.isNotBlank())
    }

    @Test
    fun `android 16 credential requests carry strictly one option each`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = context.getString(R.string.default_web_client_id)

        val interactiveRequest = buildInteractiveGoogleSignInRequest(clientId)
        assertEquals(1, interactiveRequest.credentialOptions.size)
        assertTrue(interactiveRequest.credentialOptions.first() is GetSignInWithGoogleOption)

        val silentRequest = buildSilentAutoSignInRequest(clientId)
        assertEquals(1, silentRequest.credentialOptions.size)
        assertTrue(silentRequest.credentialOptions.first() is GetGoogleIdOption)
    }

    @Test
    fun `auth error mapper produces clear bilingual messages for cancel and missing account`() {
        val enCancel = mapAuthErrorMessage(GetCredentialCancellationException("dismissed"), AppLanguage.ENGLISH)
        val hiCancel = mapAuthErrorMessage(GetCredentialCancellationException("dismissed"), AppLanguage.HINDI)
        val enNoCred = mapAuthErrorMessage(NoCredentialException("none"), AppLanguage.ENGLISH)
        val hiNoCred = mapAuthErrorMessage(NoCredentialException("none"), AppLanguage.HINDI)

        assertTrue(enCancel.contains("cancelled", ignoreCase = true))
        assertTrue(hiCancel.contains("Google"))
        assertTrue(enNoCred.contains("Google account", ignoreCase = true))
        assertTrue(hiNoCred.contains("Google खाता"))
    }

    @Test
    fun `login screen displays error on failure and transitions to home on successful google sign in`() {
        var navigatedHome = false
        var shouldSucceed = false

        composeTestRule.setContent {
            var isSignedIn by remember { mutableStateOf(false) }
            SaddamAiProTheme {
                if (!isSignedIn) {
                    LoginScreen(
                        copy = AppStrings.forLanguage(AppLanguage.ENGLISH),
                        selectedLanguage = AppLanguage.ENGLISH,
                        onSelectLanguage = {},
                        onAuthSuccess = {
                            navigatedHome = true
                            isSignedIn = true
                        },
                        onNavigateToSignup = {},
                        onGoogleSignInOverride = { onSuccess, onError, _ ->
                            if (shouldSucceed) {
                                onSuccess()
                            } else {
                                onError("Network error. Please check your internet connection.")
                            }
                        },
                    )
                } else {
                    Text(
                        text = "SADDAM AI PRO HOME",
                        modifier = Modifier.testTag("home_reached"),
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("login_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_login_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Failure surfaces clear error banner and keeps button ready for retry
        composeTestRule.onNodeWithTag("error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Network error. Please check your internet connection.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_login_button").assertIsEnabled()

        // Retry with success transitions automatically to Home
        shouldSucceed = true
        composeTestRule.onNodeWithTag("google_login_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(navigatedHome)
        composeTestRule.onNodeWithTag("home_reached").assertIsDisplayed()
    }

    @Test
    fun `create account screen captures display name and hindi preference before google sign up`() {
        var preparedName: String? = null
        var preparedLanguage: AppLanguage? = null
        var signupCompleted = false

        composeTestRule.setContent {
            var route by remember { mutableStateOf("login") }
            var lang by remember { mutableStateOf(AppLanguage.ENGLISH) }
            val copy = AppStrings.forLanguage(lang)

            SaddamAiProTheme(isHindi = lang == AppLanguage.HINDI) {
                if (route == "login") {
                    LoginScreen(
                        copy = copy,
                        selectedLanguage = lang,
                        onSelectLanguage = { lang = it },
                        onAuthSuccess = {},
                        onNavigateToSignup = { route = "signup" },
                    )
                } else {
                    SignupScreen(
                        copy = copy,
                        selectedLanguage = lang,
                        onSelectLanguage = { lang = it },
                        onPrepareSignupProfile = { name, preferred ->
                            preparedName = name
                            preparedLanguage = preferred
                        },
                        onSignupSuccess = { _, _ ->
                            signupCompleted = true
                        },
                        onNavigateToLogin = { route = "login" },
                        onGoogleSignInOverride = { _, onSuccess, _, _ ->
                            onSuccess()
                        },
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("switch_to_signup_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("signup_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("signup_name_input").performTextInput("Saddam Khan")
        composeTestRule.onNodeWithTag("signup_lang_hi").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("google_signup_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Saddam Khan", preparedName)
        assertEquals(AppLanguage.HINDI, preparedLanguage)
        assertTrue(signupCompleted)
    }
}
