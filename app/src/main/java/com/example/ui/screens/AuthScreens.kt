package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.registerWithEmailPassword
import com.example.auth.sendPasswordReset
import com.example.auth.signInWithEmailPassword
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalEmblemBadge
import com.example.ui.components.RoyalErrorBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBlueSurface
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SubtleRoyalBorder
import com.example.ui.theme.SuccessEmerald
import kotlinx.coroutines.CoroutineScope

@Composable
fun LoginScreen(
    copy: AppCopy,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    onNavigateToSignup: () -> Unit,
    authScope: CoroutineScope? = null,
    onBeforeAuth: () -> Unit = {},
    onGoogleSignInOverride: ((onSuccess: () -> Unit, onError: (String) -> Unit, onCancelled: (String) -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val localScope = rememberCoroutineScope()
    val effectiveScope = authScope ?: localScope
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var resetEmailDraft by rememberSaveable { mutableStateOf("") }
    var isResetSending by remember { mutableStateOf(false) }

    RoyalBackdrop(modifier = Modifier.testTag("login_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LanguageTogglePill(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            RoyalEmblemBadge(size = 96.dp)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = copy.brandTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = CinzelFontFamily,
                    letterSpacing = 2.5.sp,
                    brush = RoyalBrushes.goldShimmerGradient,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RoyalBlueSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = copy.loginTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryWhite,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = copy.loginSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    FeatureHighlightsRow(selectedLanguage = selectedLanguage)

                    Spacer(modifier = Modifier.height(24.dp))

                    if (infoMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RoyalBlueCard.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                        ) {
                            Text(
                                text = infoMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessEmerald,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (errorMessage != null) {
                        RoyalErrorBanner(
                            message = errorMessage!!,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }

                    RoyalGoldButton(
                        text = copy.continueWithGoogle,
                        loading = isLoading,
                        enabled = !isLoading && !isEmailLoading,
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isLoading = true
                            onBeforeAuth()
                            val handleSuccess: () -> Unit = {
                                onAuthSuccess()
                                isLoading = false
                            }
                            val handleError: (String) -> Unit = { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                            val handleCancelled: (String) -> Unit = { cancelMsg ->
                                isLoading = false
                                errorMessage = cancelMsg
                            }
                            if (onGoogleSignInOverride != null) {
                                onGoogleSignInOverride(handleSuccess, handleError, handleCancelled)
                            } else {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    language = selectedLanguage,
                                    onAuthSuccess = handleSuccess,
                                    onAuthError = handleError,
                                    scope = effectiveScope,
                                    onAuthCancelled = handleCancelled,
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = GoldInk,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        modifier = Modifier.testTag("google_login_button"),
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Divider for Email & Password Sign-In
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HorizontalDivider(
                            color = SubtleRoyalBorder,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = copy.emailAuthDivider,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        HorizontalDivider(
                            color = SubtleRoyalBorder,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 120) email = it },
                        label = { Text(copy.emailLabel) },
                        placeholder = { Text("name@example.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = GoldImperial,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= 128) password = it },
                        label = { Text(copy.passwordLabel) },
                        placeholder = { Text("••••••••") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = GoldImperial,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("login_toggle_password"),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(id = R.string.cd_toggle_password),
                                    tint = GoldChampagne,
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = {
                                resetEmailDraft = email.trim()
                                showResetDialog = true
                            },
                            modifier = Modifier.testTag("forgot_password_button"),
                        ) {
                            Text(
                                text = copy.forgotPasswordAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldChampagne,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isEmailLoading = true
                            onBeforeAuth()
                            signInWithEmailPassword(
                                email = email,
                                password = password,
                                language = selectedLanguage,
                                scope = effectiveScope,
                                onSuccess = {
                                    password = ""
                                    isEmailLoading = false
                                    onAuthSuccess()
                                },
                                onError = { msg ->
                                    isEmailLoading = false
                                    errorMessage = msg
                                },
                            )
                        },
                        enabled = !isLoading && !isEmailLoading && email.isNotBlank() && password.isNotBlank(),
                        border = BorderStroke(1.2.dp, GoldImperial),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("email_login_button"),
                    ) {
                        Text(
                            text = if (isEmailLoading) "..." else copy.signInWithEmailAction,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = GoldChampagne.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.googleAuthBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (showResetDialog) {
                AlertDialog(
                    onDismissRequest = { if (!isResetSending) showResetDialog = false },
                    containerColor = RoyalBlueSurface,
                    titleContentColor = GoldChampagne,
                    textContentColor = IvoryWhite,
                    title = { Text(text = copy.forgotPasswordDialogTitle) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = copy.forgotPasswordDialogBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist,
                            )
                            OutlinedTextField(
                                value = resetEmailDraft,
                                onValueChange = { if (it.length <= 120) resetEmailDraft = it },
                                label = { Text(copy.emailLabel) },
                                placeholder = { Text("name@example.com") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = authFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reset_password_email_input"),
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showResetDialog = false },
                            enabled = !isResetSending,
                        ) {
                            Text(text = copy.cancelAction, color = SilverMist)
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                isResetSending = true
                                errorMessage = null
                                sendPasswordReset(
                                    email = resetEmailDraft,
                                    language = selectedLanguage,
                                    scope = effectiveScope,
                                    onSuccess = {
                                        isResetSending = false
                                        showResetDialog = false
                                        infoMessage = copy.forgotPasswordSentNotice
                                    },
                                    onError = { msg ->
                                        isResetSending = false
                                        showResetDialog = false
                                        errorMessage = msg
                                    },
                                )
                            },
                            enabled = !isResetSending && resetEmailDraft.isNotBlank(),
                            modifier = Modifier.testTag("reset_password_confirm"),
                        ) {
                            Text(
                                text = copy.forgotPasswordSendAction,
                                color = GoldImperial,
                            )
                        }
                    },
                    modifier = Modifier.testTag("forgot_password_dialog"),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = copy.noAccountPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                )
                TextButton(
                    onClick = onNavigateToSignup,
                    modifier = Modifier.testTag("switch_to_signup_button"),
                ) {
                    Text(
                        text = copy.signUpAction,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldImperial,
                    )
                }
            }
        }
    }
}

@Composable
fun SignupScreen(
    copy: AppCopy,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSignupSuccess: (displayName: String, preferredLanguage: AppLanguage) -> Unit,
    onNavigateToLogin: () -> Unit,
    authScope: CoroutineScope? = null,
    onPrepareSignupProfile: (displayName: String, preferredLanguage: AppLanguage) -> Unit = { _, _ -> },
    onCancelSignupProfile: () -> Unit = {},
    onGoogleSignInOverride: ((customDisplayName: String?, onSuccess: () -> Unit, onError: (String) -> Unit, onCancelled: (String) -> Unit) -> Unit)? = null,
) {
    BackHandler { onNavigateToLogin() }

    val context = LocalContext.current
    val localScope = rememberCoroutineScope()
    val effectiveScope = authScope ?: localScope
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    RoyalBackdrop(modifier = Modifier.testTag("signup_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoyalEmblemBadge(size = 42.dp)
                LanguageTogglePill(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RoyalBlueSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = copy.signupTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldChampagne,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = copy.signupSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 80) displayName = it },
                        label = { Text(copy.displayNameLabel) },
                        placeholder = { Text(copy.displayNamePlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = GoldImperial,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldImperial,
                            unfocusedBorderColor = SubtleRoyalBorder,
                            focusedLabelColor = GoldChampagne,
                            unfocusedLabelColor = SilverMist,
                            focusedTextColor = IvoryWhite,
                            unfocusedTextColor = IvoryWhite,
                            cursorColor = GoldImperial,
                            focusedContainerColor = RoyalBlueCard.copy(alpha = 0.7f),
                            unfocusedContainerColor = RoyalBlueCard.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_name_input"),
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = copy.selectLanguageLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldChampagne,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == selectedLanguage
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) RoyalSapphire else RoyalBlueCard.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (selected) 1.6.dp else 1.dp,
                                    color = if (selected) GoldImperial else SubtleRoyalBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectLanguage(lang) }
                                    .testTag("signup_lang_${lang.code}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) GoldChampagne else IvoryWhite,
                                        )
                                        Text(
                                            text = lang.englishName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SilverMist,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = GoldImperial,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    if (errorMessage != null) {
                        RoyalErrorBanner(
                            message = errorMessage!!,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }

                    RoyalGoldButton(
                        text = copy.createAccountWithGoogle,
                        loading = isLoading,
                        enabled = !isLoading && !isEmailLoading,
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            val trimmedName = displayName.trim()
                            // Store pending profile BEFORE sign-in completes so AuthStateListener
                            // passes it cleanly into DashboardShell with zero race condition.
                            onPrepareSignupProfile(trimmedName, selectedLanguage)

                            val handleSuccess: () -> Unit = {
                                onSignupSuccess(trimmedName, selectedLanguage)
                                isLoading = false
                            }
                            val handleError: (String) -> Unit = { msg ->
                                isLoading = false
                                onCancelSignupProfile()
                                errorMessage = msg
                            }
                            val handleCancelled: (String) -> Unit = { cancelMsg ->
                                isLoading = false
                                onCancelSignupProfile()
                                errorMessage = cancelMsg
                            }
                            if (onGoogleSignInOverride != null) {
                                onGoogleSignInOverride(
                                    trimmedName.ifBlank { null },
                                    handleSuccess,
                                    handleError,
                                    handleCancelled,
                                )
                            } else {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    language = selectedLanguage,
                                    customDisplayName = trimmedName.ifBlank { null },
                                    onAuthSuccess = handleSuccess,
                                    onAuthError = handleError,
                                    scope = effectiveScope,
                                    onAuthCancelled = handleCancelled,
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GoldInk,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        modifier = Modifier.testTag("google_signup_button"),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HorizontalDivider(color = SubtleRoyalBorder, modifier = Modifier.weight(1f))
                        Text(
                            text = copy.emailAuthDivider,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        HorizontalDivider(color = SubtleRoyalBorder, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 120) email = it },
                        label = { Text(copy.emailLabel) },
                        placeholder = { Text("name@example.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = GoldImperial,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_email_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= 128) password = it },
                        label = { Text(copy.passwordLabel) },
                        placeholder = { Text("••••••••") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = GoldImperial,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("signup_toggle_password"),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(id = R.string.cd_toggle_password),
                                    tint = GoldChampagne,
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_password_input"),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            isEmailLoading = true
                            val trimmedName = displayName.trim()
                            onPrepareSignupProfile(trimmedName, selectedLanguage)
                            registerWithEmailPassword(
                                displayName = trimmedName,
                                email = email,
                                password = password,
                                language = selectedLanguage,
                                scope = effectiveScope,
                                onSuccess = {
                                    password = ""
                                    isEmailLoading = false
                                    onSignupSuccess(trimmedName, selectedLanguage)
                                },
                                onError = { msg ->
                                    isEmailLoading = false
                                    onCancelSignupProfile()
                                    errorMessage = msg
                                },
                            )
                        },
                        enabled = !isLoading && !isEmailLoading && email.isNotBlank() && password.isNotBlank(),
                        border = BorderStroke(1.2.dp, GoldImperial),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("email_signup_button"),
                    ) {
                        Text(
                            text = if (isEmailLoading) "..." else copy.createEmailAccountAction,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = copy.haveAccountPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                )
                TextButton(
                    onClick = onNavigateToLogin,
                    modifier = Modifier.testTag("switch_to_login_button"),
                ) {
                    Text(
                        text = copy.logInAction,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldImperial,
                    )
                }
            }
        }
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldImperial,
    unfocusedBorderColor = SubtleRoyalBorder,
    focusedLabelColor = GoldChampagne,
    unfocusedLabelColor = SilverMist,
    focusedTextColor = IvoryWhite,
    unfocusedTextColor = IvoryWhite,
    cursorColor = GoldImperial,
    focusedContainerColor = RoyalBlueCard.copy(alpha = 0.7f),
    unfocusedContainerColor = RoyalBlueCard.copy(alpha = 0.5f),
)

@Composable
private fun FeatureHighlightsRow(selectedLanguage: AppLanguage) {
    val isHindi = selectedLanguage == AppLanguage.HINDI
    val items = listOf(
        Icons.Rounded.AutoAwesome to if (isHindi) "AI चैट" else "AI Chat",
        Icons.Rounded.Language to if (isHindi) "हिंदी / EN" else "EN / हिंदी",
        Icons.Rounded.Shield to if (isHindi) "क्लाउड सिंक" else "Cloud Sync",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (icon, label) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RoyalBlueCard.copy(alpha = 0.7f))
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = GoldImperial,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldChampagne,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
