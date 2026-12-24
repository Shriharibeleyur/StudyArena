package com.example.ui.auth.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.auth.AuthBannerType
import com.example.ui.auth.AuthDevDiagnosticsPanel
import com.example.ui.auth.AuthEnvelopeVisual
import com.example.ui.auth.AuthInlineBanner
import com.example.ui.auth.AuthLoadingButton
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.NeonAuthResponsiveShell
import com.example.ui.auth.ResendVerificationResult
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.VerificationDispatchStatus
import com.example.ui.auth.signOutUser
import com.example.ui.theme.BorderColor
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBg
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthVerifyEmailScreen(
    incomingOobCode: String? = null,
    initialDispatchStatus: VerificationDispatchStatus = VerificationDispatchStatus.NotSent,
    onVerified: () -> Unit,
    onSignedOutToLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionState by AuthVerificationCoordinator.sessionState.collectAsStateWithLifecycle()
    val user = sessionState.currentUser ?: Firebase.auth.currentUser
    val emailMasked = remember(user?.email, sessionState.email) {
        AuthValidation.maskEmail(sessionState.email ?: user?.email)
    }

    var checking by remember { mutableStateOf(false) }
    var silentChecking by remember { mutableStateOf(false) }
    var lastAutoCheckMs by remember { mutableLongStateOf(0L) }
    var resending by remember { mutableStateOf(false) }
    var emailRequestAccepted by remember(initialDispatchStatus) {
        mutableStateOf(initialDispatchStatus is VerificationDispatchStatus.Sent)
    }
    var cooldownSec by remember(initialDispatchStatus) {
        mutableIntStateOf(
            when (initialDispatchStatus) {
                is VerificationDispatchStatus.Sent -> AuthValidation.RESEND_COOLDOWN_SECONDS
                is VerificationDispatchStatus.Failed ->
                    if (initialDispatchStatus.errorCode in setOf("auth/too-many-requests", "auth/quota-exceeded")) {
                        AuthValidation.RESEND_COOLDOWN_SECONDS
                    } else 0
                VerificationDispatchStatus.Sending,
                VerificationDispatchStatus.NotSent -> 0
            }
        )
    }
    var statusMessage by remember(initialDispatchStatus) {
        mutableStateOf<Pair<String, AuthBannerType>?>(
            when (initialDispatchStatus) {
                VerificationDispatchStatus.Sending ->
                    "Sending verification email request to Firebase..." to AuthBannerType.INFO
                is VerificationDispatchStatus.Sent ->
                    "Firebase accepted the verification email request. Check your inbox, spam, junk, or Promotions folder (delivery can take 1–5 minutes)." to AuthBannerType.SUCCESS
                is VerificationDispatchStatus.Failed -> {
                    val codeSuffix = initialDispatchStatus.errorCode
                        ?.takeIf { it.isNotBlank() }
                        ?.let { " ($it)" }
                        .orEmpty()
                    ("${initialDispatchStatus.message}$codeSuffix") to AuthBannerType.ERROR
                }
                VerificationDispatchStatus.NotSent ->
                    "Your email has not been verified yet. Tap \"Resend verification email\" below to send a fresh link." to AuthBannerType.INFO
            }
        )
    }

    // If centralized auth state already confirms verification, leave /verify-email immediately
    LaunchedEffect(sessionState.uid, sessionState.emailVerified, sessionState.needsEmailVerification, incomingOobCode) {
        if (incomingOobCode == null && sessionState.uid != null && !sessionState.needsEmailVerification) {
            onVerified()
        }
    }

    LaunchedEffect(cooldownSec) {
        if (cooldownSec > 0) {
            delay(1000L)
            cooldownSec -= 1
        }
    }

    // Automatically apply Firebase verifyEmail action code if launched via email deep link
    LaunchedEffect(incomingOobCode) {
        val code = incomingOobCode?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        checking = true
        val res = StudyArenaAuthService.applyVerificationActionCode(code)
        checking = false
        res.onSuccess {
            onVerified()
        }.onFailure { err ->
            statusMessage = (err.message ?: "This verification link is invalid or has expired.") to AuthBannerType.ERROR
        }
    }

    // Silently re-check Firebase when opening this screen or returning from Gmail/browser.
    // Debounced and guarded by silentChecking so rapid focus/resume events never spam Firebase.
    fun silentlyCheckVerified() {
        val now = System.currentTimeMillis()
        if (
            incomingOobCode != null ||
            checking ||
            silentChecking ||
            resending ||
            Firebase.auth.currentUser == null ||
            (now - lastAutoCheckMs) < AuthVerificationCoordinator.AUTO_CHECK_COOLDOWN_MS
        ) {
            return
        }
        lastAutoCheckMs = now
        silentChecking = true
        scope.launch {
            try {
                val result = StudyArenaAuthService.reloadAndCheckEmailVerified(forceTokenRefresh = false)
                if (result.getOrNull() == true) {
                    onVerified()
                }
            } finally {
                silentChecking = false
            }
        }
    }

    LaunchedEffect(Unit) {
        silentlyCheckVerified()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        silentlyCheckVerified()
    }

    NeonAuthResponsiveShell {
        AuthEnvelopeVisual(showSuccessBadge = emailRequestAccepted)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Verify your email",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = InputBg,
            border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                Text(
                    text = emailMasked,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimaryDark
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (emailRequestAccepted) {
                "Firebase accepted a verification email request for this address. Open the link once it arrives (check spam/junk/Promotions too), then return here and tap below."
            } else {
                "Your account is created, but your email still needs verification before you can enter StudyArena."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        statusMessage?.let { (msg, type) ->
            AuthInlineBanner(
                message = msg,
                type = type,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        AuthLoadingButton(
            text = "I've verified my email",
            loadingText = "Checking status...",
            isLoading = checking,
            enabled = !resending,
            onClick = {
                if (checking || resending) return@AuthLoadingButton
                statusMessage = null
                checking = true
                scope.launch {
                    val result = StudyArenaAuthService.reloadAndCheckEmailVerified(forceTokenRefresh = true)
                    checking = false
                    result.onSuccess { verified ->
                        if (verified) {
                            onVerified()
                        } else {
                            statusMessage = "Your email has not been verified yet. Please check your inbox or spam folder." to AuthBannerType.INFO
                        }
                    }.onFailure { err ->
                        statusMessage = (err.message ?: "Unable to verify status right now.") to AuthBannerType.ERROR
                    }
                }
            },
            testTag = "verify_email_check_button"
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                if (resending || checking || cooldownSec > 0) return@OutlinedButton
                statusMessage = null
                resending = true
                scope.launch {
                    when (val res = StudyArenaAuthService.sendVerificationEmailToCurrentUser()) {
                        ResendVerificationResult.Sent -> {
                            emailRequestAccepted = true
                            cooldownSec = AuthValidation.RESEND_COOLDOWN_SECONDS
                            statusMessage = "Firebase accepted the resend request. Check your inbox, spam, junk, or Promotions folder (delivery can take 1–5 minutes)." to AuthBannerType.SUCCESS
                        }
                        ResendVerificationResult.AlreadyVerified -> {
                            onVerified()
                        }
                        is ResendVerificationResult.Failed -> {
                            emailRequestAccepted = false
                            if (res.errorCode in setOf("auth/too-many-requests", "auth/quota-exceeded")) {
                                cooldownSec = AuthValidation.RESEND_COOLDOWN_SECONDS
                            }
                            val codeSuffix = res.errorCode
                                ?.takeIf { it.isNotBlank() }
                                ?.let { " ($it)" }
                                .orEmpty()
                            statusMessage = ("${res.message}$codeSuffix") to AuthBannerType.ERROR
                        }
                    }
                    resending = false
                }
            },
            enabled = !resending && !checking && cooldownSec == 0,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (cooldownSec == 0) SecondaryCyan.copy(alpha = 0.5f) else BorderColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = InputBg,
                contentColor = TextPrimaryDark,
                disabledContentColor = TextSecondaryDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("verify_email_resend_button")
        ) {
            if (resending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = SecondaryCyan,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sending...")
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend verification email"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(
                onClick = {
                    signOutUser(context, scope) { onSignedOutToLogin() }
                },
                modifier = Modifier.testTag("verify_email_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sign out", color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }

            TextButton(
                onClick = {
                    signOutUser(context, scope) { onSignedOutToLogin() }
                },
                modifier = Modifier.testTag("verify_email_switch_account_button")
            ) {
                Text("Use another account", color = SecondaryCyan, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthDevDiagnosticsPanel(initiallyExpanded = true)
        }
    }
}
