package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBg
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatDiagTime(timestampMs: Long?): String {
    if (timestampMs == null) return "—"
    return try {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestampMs))
    } catch (_: Exception) {
        "—"
    }
}

/**
 * Temporary development-only diagnostic panel for email verification debugging.
 * Strictly disabled in release builds via BuildConfig.DEBUG.
 * NEVER displays passwords, ID tokens, API keys, oobCodes, or verification links.
 */
@Composable
fun AuthDevDiagnosticsPanel(
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    if (!BuildConfig.DEBUG) return

    val scope = rememberCoroutineScope()
    val diagnostics by AuthVerificationCoordinator.diagnostics.collectAsStateWithLifecycle()
    val dispatchStatus by AuthVerificationCoordinator.dispatchStatus.collectAsStateWithLifecycle()
    val sessionState by AuthVerificationCoordinator.sessionState.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Read safe non-secret Firebase runtime metadata
    val firebaseApp = remember(refreshTick, sessionState.verificationRevision) {
        try {
            FirebaseApp.getInstance()
        } catch (_: Exception) {
            null
        }
    }
    val projectId = firebaseApp?.options?.projectId?.takeIf { it.isNotBlank() } ?: "Unavailable"
    val authInstance = remember(refreshTick, sessionState.verificationRevision) {
        try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
    }
    val currentUser = sessionState.currentUser ?: authInstance?.currentUser
    val isSignedIn = sessionState.uid != null || currentUser != null
    val maskedEmail = if (isSignedIn) {
        AuthValidation.maskEmail(sessionState.email ?: currentUser?.email)
    } else {
        "None"
    }
    val verificationStatus = when {
        !isSignedIn -> "Signed out"
        sessionState.emailVerified -> "Verified"
        currentUser?.isEmailVerified == true -> "Verified"
        else -> "Not verified"
    }
    val providersLabel = currentUser?.providerData
        ?.map { it.providerId }
        ?.filter { it != "firebase" && it.isNotBlank() }
        ?.distinct()
        ?.joinToString(", ")
        ?.ifBlank { "None" }
        ?: "None"

    val emulatorStatus = if (AuthVerificationCoordinator.AUTH_EMULATOR_ENABLED) {
        "ENABLED (local emulator)"
    } else {
        "Disabled (production Firebase)"
    }

    val connectionStatus = when {
        firebaseApp == null || authInstance == null -> "Not initialized"
        diagnostics.lastReloadResult == "Failed" -> "Error on last check"
        else -> "Connected (Firebase Auth SDK)"
    }

    val statusColor = when (dispatchStatus) {
        is VerificationDispatchStatus.Failed -> ErrorRed
        VerificationDispatchStatus.Sent -> CorrectEmerald
        VerificationDispatchStatus.Sending -> WarningAmber
        VerificationDispatchStatus.NotSent -> SecondaryCyan
    }

    val errorCodeLabel = diagnostics.lastErrorCode?.takeIf { it.isNotBlank() } ?: "None"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("auth_dev_diagnostics_panel"),
        shape = RoundedCornerShape(14.dp),
        color = InputBg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row (meets 48.dp min touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("auth_dev_diagnostics_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = "Development diagnostics",
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "DEV AUTH DIAGNOSTICS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = WarningAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!expanded) {
                            Text(
                                text = "$projectId · ${if (isSignedIn) "Signed in" else "Signed out"} · Error: $errorCodeLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextSecondaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse diagnostics" else "Expand diagnostics",
                    tint = TextSecondaryDark,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = BorderColor)
                    Spacer(modifier = Modifier.height(2.dp))

                    DiagnosticRow("Project ID", projectId, SecondaryCyan)
                    DiagnosticRow(
                        label = "Auth Connection",
                        value = connectionStatus,
                        valueColor = if (firebaseApp != null && authInstance != null && diagnostics.lastReloadResult != "Failed") {
                            CorrectEmerald
                        } else {
                            ErrorRed
                        }
                    )
                    DiagnosticRow(
                        label = "User Signed In",
                        value = if (isSignedIn) "Yes ($providersLabel)" else "No",
                        valueColor = if (isSignedIn) TextPrimaryDark else TextSecondaryDark
                    )
                    DiagnosticRow("Masked Email", maskedEmail, TextPrimaryDark)
                    DiagnosticRow(
                        label = "Email Verified",
                        value = verificationStatus,
                        valueColor = when {
                            currentUser?.isEmailVerified == true -> CorrectEmerald
                            currentUser != null -> WarningAmber
                            else -> TextSecondaryDark
                        }
                    )
                    DiagnosticRow(
                        label = "Auth Emulator",
                        value = emulatorStatus,
                        valueColor = if (AuthVerificationCoordinator.AUTH_EMULATOR_ENABLED) WarningAmber else CorrectEmerald
                    )
                    DiagnosticRow("Handler Mode", "Default Firebase hosted (no redirect)", TextSecondaryDark)
                    DiagnosticRow("App Check Mode", "DebugAppCheckProvider", TextSecondaryDark)
                    DiagnosticRow("Request Status", diagnostics.requestStatusLabel, statusColor)
                    DiagnosticRow(
                        label = "Last Source / Time",
                        value = "${diagnostics.lastActionSource} · ${formatDiagTime(diagnostics.lastAttemptTimestampMs)} (tries: ${diagnostics.attemptCount})",
                        valueColor = TextSecondaryDark
                    )
                    DiagnosticRow(
                        label = "Last Reload Check",
                        value = "${diagnostics.lastReloadResult} · ${formatDiagTime(diagnostics.lastReloadTimestampMs)}",
                        valueColor = TextSecondaryDark
                    )
                    DiagnosticRow(
                        label = "Firebase Error Code",
                        value = errorCodeLabel,
                        valueColor = if (diagnostics.lastErrorCode.isNullOrBlank()) CorrectEmerald else ErrorRed
                    )

                    if (isSignedIn) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                if (refreshing) return@OutlinedButton
                                refreshing = true
                                scope.launch {
                                    StudyArenaAuthService.reloadAndCheckEmailVerified()
                                    refreshTick += 1
                                    refreshing = false
                                }
                            },
                            enabled = !refreshing,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = WarningAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("auth_dev_diagnostics_refresh_button")
                        ) {
                            if (refreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = WarningAmber,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checking Firebase Auth...", style = MaterialTheme.typography.labelSmall)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh Live Auth Status", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text(
                        text = "Debug-only view. Passwords, tokens, API keys, and verification links are never shown.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            ),
            color = TextSecondaryDark,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
