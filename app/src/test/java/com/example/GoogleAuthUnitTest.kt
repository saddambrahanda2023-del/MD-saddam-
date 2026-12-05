package com.example

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.auth.buildInteractiveGoogleSignInRequest
import com.example.auth.buildSilentAutoSignInRequest
import com.example.auth.mapAuthErrorMessage
import com.example.core.AppLanguage
import com.example.core.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthUnitTest {

    @Test(expected = IllegalArgumentException::class)
    fun `interactive sign in rejects blank server client id fail-fast`() {
        buildInteractiveGoogleSignInRequest("   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `silent auto sign in rejects blank server client id fail-fast`() {
        buildSilentAutoSignInRequest("")
    }

    @Test
    fun `error mapper returns clear localized English and Hindi errors`() {
        val enCancel = mapAuthErrorMessage(GetCredentialCancellationException("dismissed"), AppLanguage.ENGLISH)
        val hiCancel = mapAuthErrorMessage(GetCredentialCancellationException("dismissed"), AppLanguage.HINDI)
        val enNoAccount = mapAuthErrorMessage(NoCredentialException("none"), AppLanguage.ENGLISH)
        val hiNoAccount = mapAuthErrorMessage(NoCredentialException("none"), AppLanguage.HINDI)
        val enInterrupted = mapAuthErrorMessage(GetCredentialInterruptedException("retry"), AppLanguage.ENGLISH)
        val enProvider = mapAuthErrorMessage(GetCredentialProviderConfigurationException("missing"), AppLanguage.ENGLISH)

        assertTrue(enCancel.contains("cancelled", ignoreCase = true))
        assertTrue(hiCancel.contains("Google"))
        assertTrue(enNoAccount.contains("Google account", ignoreCase = true))
        assertTrue(hiNoAccount.contains("Google खाता"))
        assertTrue(enInterrupted.contains("interrupted", ignoreCase = true))
        assertTrue(enProvider.contains("Play Services", ignoreCase = true))
    }

    @Test
    fun `bilingual auth copy provides both English and Hindi login and create account labels`() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertEquals("SADDAM AI PRO", en.brandTitle)
        assertEquals("SADDAM AI PRO", hi.brandTitle)
        assertEquals("Continue with Google", en.continueWithGoogle)
        assertEquals("Create Account", en.signUpAction)
        assertTrue(hi.continueWithGoogle.contains("Google"))
        assertTrue(hi.signUpAction.isNotBlank())
    }
}
