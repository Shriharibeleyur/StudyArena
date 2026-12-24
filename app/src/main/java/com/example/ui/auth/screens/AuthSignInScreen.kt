package com.example.ui.auth.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.ui.auth.AuthBannerType
import com.example.ui.auth.AuthDevDiagnosticsPanel
import com.example.ui.auth.AuthInlineBanner
import com.example.ui.auth.AuthLoadingButton
import com.example.ui.auth.AuthTextLinkRow
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.GoogleAuthOutlineButton
import com.example.ui.auth.NeonAuthResponsiveShell
import com.example.ui.auth.NeonAuthTextField
import com.example.ui.auth.SocialDivider
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.requiresEmailVerification
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.launch

@Composable
fun AuthSignInScreen(
    credentialManager: CredentialManager,
    onSignedInVerified: () -> Unit,
    onRequiresVerification: () -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    infoMessage: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }

    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    fun submitSignIn() {
        if (isSubmitting || isGoogleLoading) return
        bannerError = null
        emailError = when {
            email.isBlank() -> "Please enter your email address."
            !AuthValidation.isValidEmail(email) -> "Please enter a valid email address."
            else -> null
        }
        passwordError = if (password.isEmpty()) "Please enter your password." else null
        if (emailError != null || passwordError != null) return

        focusManager.clearFocus()
        isSubmitting = true
        AuthVerificationCoordinator.setSigningIn(true)
        scope.launch {
            try {
                val result = StudyArenaAuthService.signInWithEmail(
                    context = context,
                    email = email,
                    password = password,
                    rememberMe = rememberMe
                )
                result.onSuccess { user ->
                    password = ""
                    if (requiresEmailVerification(user)) {
                        onRequiresVerification()
                    } else {
                        onSignedInVerified()
                    }
                }.onFailure { err ->
                    bannerError = err.message ?: "Incorrect email or password."
                }
            } finally {
                isSubmitting = false
                AuthVerificationCoordinator.setSigningIn(false)
            }
        }
    }

    NeonAuthResponsiveShell {
        Text(
            text = "Welcome back!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Continue your StudyArena journey.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (!infoMessage.isNullOrBlank()) {
            AuthInlineBanner(
                message = infoMessage,
                type = AuthBannerType.SUCCESS,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (!bannerError.isNullOrBlank()) {
            AuthInlineBanner(
                message = bannerError!!,
                type = AuthBannerType.ERROR,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        NeonAuthTextField(
            value = email,
            onValueChange = {
                email = it
                if (emailError != null) emailError = null
                if (bannerError != null) bannerError = null
            },
            label = "Email address",
            placeholder = "student@example.com",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            enabled = !isSubmitting && !isGoogleLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            testTag = "login_email_input"
        )
        Spacer(modifier = Modifier.height(12.dp))

        NeonAuthTextField(
            value = password,
            onValueChange = {
                password = it
                if (passwordError != null) passwordError = null
                if (bannerError != null) bannerError = null
            },
            label = "Password",
            placeholder = "Enter your password",
            leadingIcon = Icons.Rounded.Lock,
            errorText = passwordError,
            isPassword = true,
            passwordVisible = passwordVisible,
            onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
            enabled = !isSubmitting && !isGoogleLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(onDone = { submitSignIn() }),
            testTag = "login_password_input"
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(
                        enabled = !isSubmitting && !isGoogleLoading,
                        role = Role.Checkbox,
                        onClick = { rememberMe = !rememberMe }
                    )
                    .padding(end = 8.dp)
                    .testTag("login_remember_me_row")
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    enabled = !isSubmitting && !isGoogleLoading,
                    colors = CheckboxDefaults.colors(
                        checkedColor = PrimaryViolet,
                        checkmarkColor = Color.White,
                        uncheckedColor = TextSecondaryDark
                    )
                )
                Text(
                    text = "Remember me",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }

            TextButton(
                onClick = onNavigateForgotPassword,
                enabled = !isSubmitting && !isGoogleLoading,
                modifier = Modifier.testTag("login_forgot_password_button")
            ) {
                Text(
                    text = "Forgot password?",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SecondaryCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AuthLoadingButton(
            text = "Sign In",
            loadingText = "Signing in...",
            isLoading = isSubmitting,
            enabled = !isGoogleLoading,
            onClick = ::submitSignIn,
            testTag = "login_submit_button"
        )

        Spacer(modifier = Modifier.height(18.dp))
        SocialDivider("Or continue with")
        Spacer(modifier = Modifier.height(14.dp))

        GoogleAuthOutlineButton(
            isLoading = isGoogleLoading,
            enabled = !isSubmitting,
            onClick = {
                bannerError = null
                isGoogleLoading = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isGoogleLoading = false
                        onSignedInVerified()
                    },
                    onAuthError = { msg ->
                        isGoogleLoading = false
                        bannerError = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isGoogleLoading = false
                        bannerError = "Sign-in was cancelled. Select a Google account to enter StudyArena."
                    }
                )
            },
            testTag = "google_sign_in_button"
        )

        Spacer(modifier = Modifier.height(14.dp))
        AuthTextLinkRow(
            prefix = "Don't have an account?",
            actionLabel = "Sign up",
            onClick = onNavigateRegister,
            testTag = "login_to_register_link"
        )

        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthDevDiagnosticsPanel(initiallyExpanded = false)
        }
    }
}
