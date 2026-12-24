package com.example.ui.auth.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.StudyArenaRepository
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
import com.example.ui.auth.PasswordStrengthMeter
import com.example.ui.auth.SocialDivider
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.VerificationDispatchStatus
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.launch

@Composable
fun AuthRegisterScreen(
    credentialManager: CredentialManager,
    onRegisteredNeedsVerification: (VerificationDispatchStatus) -> Unit,
    onGoogleSignedIn: () -> Unit,
    onNavigateSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }

    var usernameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var termsError by remember { mutableStateOf<String?>(null) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    val evaluation = remember(password) { AuthValidation.evaluatePassword(password) }
    val matchState = remember(password, confirmPassword) {
        if (confirmPassword.isEmpty()) null else AuthValidation.passwordsMatch(password, confirmPassword)
    }

    fun submitRegister() {
        if (isSubmitting || isGoogleLoading) return
        bannerError = null

        usernameError = when {
            username.trim().length < AuthValidation.MIN_USERNAME_LENGTH ->
                "Username must be at least 2 characters."
            username.trim().length > AuthValidation.MAX_USERNAME_LENGTH ->
                "Username must be 40 characters or fewer."
            else -> null
        }
        emailError = when {
            email.isBlank() -> "Please enter your email address."
            !AuthValidation.isValidEmail(email) -> "Please enter a valid email address."
            else -> null
        }
        passwordError = when {
            password.isEmpty() -> "Please create a password."
            !evaluation.isValid -> "Your password does not meet the requirements."
            else -> null
        }
        confirmError = when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            !AuthValidation.passwordsMatch(password, confirmPassword) -> "Both passwords must match."
            else -> null
        }
        termsError = if (!acceptedTerms) {
            "Please accept the Terms of Service and Privacy Policy to continue."
        } else null

        if (listOf(usernameError, emailError, passwordError, confirmError, termsError).any { it != null }) {
            return
        }

        focusManager.clearFocus()
        isSubmitting = true
        AuthVerificationCoordinator.setRegistering(true)
        val safeUsername = username.trim()
        scope.launch {
            try {
                val result = StudyArenaAuthService.registerWithEmail(
                    context = context,
                    username = safeUsername,
                    email = email,
                    password = password
                )
                result.onSuccess { outcome ->
                    // Clear passwords from memory immediately after account creation
                    password = ""
                    confirmPassword = ""

                    // Safe profile initialization — runs AFTER sendEmailVerification() has already completed
                    // so Firestore errors can NEVER interrupt or cancel verification email dispatch.
                    try {
                        StudyArenaRepository(context.applicationContext).ensureUserProfile(safeUsername)
                    } catch (_: Exception) {
                        // Safe recovery happens inside StudyArenaAppShell after verification
                    }

                    onRegisteredNeedsVerification(outcome.verificationStatus)
                }.onFailure { err ->
                    bannerError = err.message ?: "We couldn't create your account. Try signing in or resetting your password."
                }
            } finally {
                isSubmitting = false
                AuthVerificationCoordinator.setRegistering(false)
            }
        }
    }

    NeonAuthResponsiveShell {
        Text(
            text = "Create your account",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Join StudyArena and start your learning journey.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        if (!bannerError.isNullOrBlank()) {
            AuthInlineBanner(
                message = bannerError!!,
                type = AuthBannerType.ERROR,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        NeonAuthTextField(
            value = username,
            onValueChange = {
                if (it.length <= AuthValidation.MAX_USERNAME_LENGTH) {
                    username = it
                    usernameError = null
                    bannerError = null
                }
            },
            label = "Username",
            placeholder = "Your arena name",
            leadingIcon = Icons.Rounded.Person,
            errorText = usernameError,
            enabled = !isSubmitting && !isGoogleLoading,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            testTag = "register_username_input"
        )
        Spacer(modifier = Modifier.height(12.dp))

        NeonAuthTextField(
            value = email,
            onValueChange = {
                email = it
                emailError = null
                bannerError = null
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
            testTag = "register_email_input"
        )
        Spacer(modifier = Modifier.height(12.dp))

        NeonAuthTextField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null
                bannerError = null
            },
            label = "Password",
            placeholder = "Create a strong password",
            leadingIcon = Icons.Rounded.Lock,
            errorText = passwordError,
            isPassword = true,
            passwordVisible = passwordVisible,
            onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
            enabled = !isSubmitting && !isGoogleLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            testTag = "register_password_input"
        )
        Spacer(modifier = Modifier.height(8.dp))

        PasswordStrengthMeter(evaluation = evaluation)
        Spacer(modifier = Modifier.height(12.dp))

        NeonAuthTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                confirmError = null
                bannerError = null
            },
            label = "Confirm password",
            placeholder = "Re-enter your password",
            leadingIcon = Icons.Rounded.Lock,
            errorText = confirmError ?: if (matchState == false) "Both passwords must match." else null,
            isPassword = true,
            passwordVisible = confirmVisible,
            onTogglePasswordVisibility = { confirmVisible = !confirmVisible },
            enabled = !isSubmitting && !isGoogleLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(onDone = { submitRegister() }),
            testTag = "register_confirm_password_input"
        )

        if (matchState == true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectEmerald)
                Text(
                    text = "Passwords match",
                    style = MaterialTheme.typography.labelSmall,
                    color = CorrectEmerald
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = !isSubmitting && !isGoogleLoading,
                    role = Role.Checkbox,
                    onClick = {
                        acceptedTerms = !acceptedTerms
                        termsError = null
                    }
                )
                .testTag("register_terms_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = acceptedTerms,
                onCheckedChange = {
                    acceptedTerms = it
                    termsError = null
                },
                enabled = !isSubmitting && !isGoogleLoading,
                colors = CheckboxDefaults.colors(
                    checkedColor = PrimaryViolet,
                    checkmarkColor = Color.White,
                    uncheckedColor = TextSecondaryDark
                )
            )
            Text(
                text = "I acknowledge the Terms of Service and Privacy Policy. Passwords are encrypted securely by Firebase.",
                style = MaterialTheme.typography.labelSmall,
                color = if (termsError != null) ErrorRed else TextSecondaryDark
            )
        }

        if (!termsError.isNullOrBlank()) {
            Text(
                text = termsError!!,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AuthLoadingButton(
            text = "Create Account",
            loadingText = "Creating account...",
            isLoading = isSubmitting,
            enabled = !isGoogleLoading,
            onClick = ::submitRegister,
            testTag = "register_submit_button"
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
                        onGoogleSignedIn()
                    },
                    onAuthError = { msg ->
                        isGoogleLoading = false
                        bannerError = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isGoogleLoading = false
                        bannerError = "Sign-in was cancelled. Select a Google account to continue."
                    }
                )
            },
            testTag = "register_google_sign_in_button"
        )

        Spacer(modifier = Modifier.height(14.dp))
        AuthTextLinkRow(
            prefix = "Already have an account?",
            actionLabel = "Sign in",
            onClick = onNavigateSignIn,
            testTag = "register_to_login_link"
        )

        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthDevDiagnosticsPanel(initiallyExpanded = false)
        }
    }
}
