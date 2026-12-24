package com.example.ui.auth.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.auth.AuthBannerType
import com.example.ui.auth.AuthEnvelopeVisual
import com.example.ui.auth.AuthInlineBanner
import com.example.ui.auth.AuthLoadingButton
import com.example.ui.auth.AuthLockVisual
import com.example.ui.auth.AuthSuccessCheckVisual
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.NeonAuthResponsiveShell
import com.example.ui.auth.NeonAuthTextField
import com.example.ui.auth.PasswordStrengthMeter
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.InputBg
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------- FORGOT PASSWORD (/forgot-password) ----------------

@Composable
fun AuthForgotPasswordScreen(
    initialEmail: String = "",
    onResetRequested: (emailMasked: String, emailForResend: String) -> Unit,
    onBackToSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf(initialEmail) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    fun submit() {
        if (isSubmitting) return
        bannerError = null
        emailError = when {
            email.isBlank() -> "Please enter your email address."
            !AuthValidation.isValidEmail(email) -> "Please enter a valid email address."
            else -> null
        }
        if (emailError != null) return

        focusManager.clearFocus()
        isSubmitting = true
        val trimmed = email.trim()
        scope.launch {
            val res = StudyArenaAuthService.sendPasswordReset(trimmed)
            isSubmitting = false
            res.onSuccess {
                onResetRequested(AuthValidation.maskEmail(trimmed), trimmed)
            }.onFailure { err ->
                bannerError = err.message ?: "Unable to send a reset email right now. Please try again later."
            }
        }
    }

    NeonAuthResponsiveShell {
        AuthLockVisual()
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Forgot your password?",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Enter your registered email address and we'll send you a link to reset your password.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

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
                emailError = null
                bannerError = null
            },
            label = "Email address",
            placeholder = "student@example.com",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            enabled = !isSubmitting,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            testTag = "forgot_email_input"
        )
        Spacer(modifier = Modifier.height(16.dp))

        AuthLoadingButton(
            text = "Send Reset Link",
            loadingText = "Sending link...",
            isLoading = isSubmitting,
            onClick = ::submit,
            testTag = "forgot_submit_button"
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onBackToSignIn,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = InputBg,
                contentColor = TextPrimaryDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("forgot_back_to_signin_button")
        ) {
            Text("Back to Sign In")
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "If an account exists with this email address, you will receive a password reset link.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryDark.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

// ---------------- CHECK YOUR EMAIL (/check-email) ----------------

@Composable
fun AuthCheckEmailScreen(
    emailMasked: String,
    emailForResend: String,
    onChangeEmail: () -> Unit,
    onBackToSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var cooldownSec by remember { mutableIntStateOf(AuthValidation.RESEND_COOLDOWN_SECONDS) }
    var resending by remember { mutableStateOf(false) }
    var banner by remember { mutableStateOf<Pair<String, AuthBannerType>?>(null) }

    LaunchedEffect(cooldownSec) {
        if (cooldownSec > 0) {
            delay(1000L)
            cooldownSec -= 1
        }
    }

    NeonAuthResponsiveShell {
        AuthEnvelopeVisual(showSuccessBadge = true)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Check your email",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (emailMasked.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = InputBg,
                border = BorderStroke(1.dp, CorrectEmerald.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = CorrectEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = emailMasked,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimaryDark
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = "If an account exists for this email, a password reset link will arrive shortly.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        AuthInlineBanner(
            message = "Can't find the email? Check your spam or junk folder.",
            type = AuthBannerType.INFO,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        banner?.let { (msg, type) ->
            AuthInlineBanner(
                message = msg,
                type = type,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        OutlinedButton(
            onClick = {
                if (resending || cooldownSec > 0) return@OutlinedButton
                if (emailForResend.isBlank()) {
                    onChangeEmail()
                    return@OutlinedButton
                }
                banner = null
                resending = true
                scope.launch {
                    val res = StudyArenaAuthService.sendPasswordReset(emailForResend)
                    resending = false
                    res.onSuccess {
                        cooldownSec = AuthValidation.RESEND_COOLDOWN_SECONDS
                        banner = "Reset link requested again. Please allow a minute for delivery." to AuthBannerType.SUCCESS
                    }.onFailure { err ->
                        banner = (err.message ?: "Too many attempts. Please try again later.") to AuthBannerType.ERROR
                    }
                }
            },
            enabled = !resending && cooldownSec == 0,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (cooldownSec == 0) SecondaryCyan.copy(alpha = 0.55f) else BorderColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = InputBg,
                contentColor = TextPrimaryDark,
                disabledContentColor = TextSecondaryDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("check_email_resend_button")
        ) {
            if (resending) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SecondaryCyan, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sending...")
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend reset link")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(
                onClick = onChangeEmail,
                modifier = Modifier.testTag("check_email_change_button")
            ) {
                Text("Change email address", color = SecondaryCyan, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(
                onClick = onBackToSignIn,
                modifier = Modifier.testTag("check_email_back_to_signin_button")
            ) {
                Text("Back to sign in", color = TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ---------------- CREATE NEW PASSWORD (/reset-password) ----------------

private sealed interface ResetCodeState {
    data object Validating : ResetCodeState
    data class Valid(val emailMasked: String) : ResetCodeState
    data class Invalid(val message: String) : ResetCodeState
}

@Composable
fun AuthResetPasswordScreen(
    oobCode: String?,
    onResetSuccess: () -> Unit,
    onRequestNewLink: () -> Unit,
    onBackToSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var codeState by remember(oobCode) {
        mutableStateOf<ResetCodeState>(
            if (oobCode.isNullOrBlank()) {
                ResetCodeState.Invalid("This password reset link is invalid or has expired. Please request a new link.")
            } else {
                ResetCodeState.Validating
            }
        )
    }

    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var pwdVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var pwdError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val evaluation = remember(newPassword) { AuthValidation.evaluatePassword(newPassword) }
    val matchState = remember(newPassword, confirmPassword) {
        if (confirmPassword.isEmpty()) null else AuthValidation.passwordsMatch(newPassword, confirmPassword)
    }

    LaunchedEffect(oobCode) {
        val code = oobCode?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val res = StudyArenaAuthService.verifyPasswordResetCodeSafe(code)
        codeState = res.fold(
            onSuccess = { masked -> ResetCodeState.Valid(masked) },
            onFailure = { err ->
                ResetCodeState.Invalid(
                    err.message ?: "This password reset link is invalid or has expired. Please request a new link."
                )
            }
        )
    }

    NeonAuthResponsiveShell {
        AuthLockVisual()
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Create a new password",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))

        when (val state = codeState) {
            ResetCodeState.Validating -> {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = SecondaryCyan, modifier = Modifier.size(28.dp))
                    Text(
                        text = "Verifying your reset link...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark
                    )
                }
            }

            is ResetCodeState.Invalid -> {
                AuthInlineBanner(
                    message = state.message,
                    type = AuthBannerType.ERROR,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                AuthLoadingButton(
                    text = "Request New Link",
                    loadingText = "Opening...",
                    isLoading = false,
                    onClick = onRequestNewLink,
                    testTag = "reset_request_new_link_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onBackToSignIn,
                    modifier = Modifier.testTag("reset_invalid_back_to_signin")
                ) {
                    Text("Back to Sign In", color = SecondaryCyan)
                }
            }

            is ResetCodeState.Valid -> {
                Text(
                    text = "Choose a strong new password for ${state.emailMasked}.",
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
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        pwdError = null
                        bannerError = null
                    },
                    label = "New password",
                    placeholder = "Enter a new password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = pwdError,
                    isPassword = true,
                    passwordVisible = pwdVisible,
                    onTogglePasswordVisibility = { pwdVisible = !pwdVisible },
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                        autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    testTag = "reset_new_password_input"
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
                    label = "Confirm new password",
                    placeholder = "Re-enter your new password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = confirmError ?: if (matchState == false) "Both passwords must match." else null,
                    isPassword = true,
                    passwordVisible = confirmVisible,
                    onTogglePasswordVisibility = { confirmVisible = !confirmVisible },
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    testTag = "reset_confirm_password_input"
                )

                if (matchState == true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectEmerald, modifier = Modifier.size(16.dp))
                        Text("Passwords match", style = MaterialTheme.typography.labelSmall, color = CorrectEmerald)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                AuthLoadingButton(
                    text = "Reset Password",
                    loadingText = "Updating password...",
                    isLoading = isSubmitting,
                    onClick = {
                        if (isSubmitting || oobCode.isNullOrBlank()) return@AuthLoadingButton
                        bannerError = null
                        pwdError = if (!evaluation.isValid) "Your password does not meet the requirements." else null
                        confirmError = if (!AuthValidation.passwordsMatch(newPassword, confirmPassword)) {
                            "Both passwords must match."
                        } else null
                        if (pwdError != null || confirmError != null) return@AuthLoadingButton

                        focusManager.clearFocus()
                        isSubmitting = true
                        scope.launch {
                            val res = StudyArenaAuthService.confirmPasswordResetSafe(oobCode, newPassword)
                            isSubmitting = false
                            newPassword = ""
                            confirmPassword = ""
                            res.onSuccess {
                                onResetSuccess()
                            }.onFailure { err ->
                                bannerError = err.message ?: "This password reset link is invalid or has expired. Please request a new link."
                            }
                        }
                    },
                    testTag = "reset_password_submit_button"
                )
            }
        }
    }
}

// ---------------- PASSWORD RESET SUCCESS (/password-reset-success) ----------------

@Composable
fun AuthPasswordResetSuccessScreen(
    onContinueToSignIn: () -> Unit
) {
    NeonAuthResponsiveShell {
        AuthSuccessCheckVisual()
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Password updated successfully!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your password has been changed. You can now sign in with your new password.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        AuthLoadingButton(
            text = "Continue to Sign In",
            loadingText = "Opening...",
            isLoading = false,
            onClick = onContinueToSignIn,
            testTag = "reset_success_continue_button"
        )
    }
}
