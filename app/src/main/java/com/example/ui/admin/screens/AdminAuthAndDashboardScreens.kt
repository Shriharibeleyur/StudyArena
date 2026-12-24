package com.example.ui.admin.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.model.AdminActivityLog
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AdminRoute
import com.example.model.BattleRoom
import com.example.model.ContentReportRecord
import com.example.model.FeatureFlagConfig
import com.example.model.MockTestConfiguration
import com.example.model.PlatformAnalyticsDoc
import com.example.model.StudentAdminSummary
import com.example.ui.admin.AdminBarChartCard
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminDonutChartCard
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminKpiCard
import com.example.ui.admin.AdminLineChartCard
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.auth.AuthBannerType
import com.example.ui.auth.AuthInlineBanner
import com.example.ui.auth.AuthLoadingButton
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.NeonAuthTextField
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.StudyArenaLogoMark
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderColor
import kotlinx.coroutines.launch
import com.example.ui.theme.CardBg
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.util.AdminFormatters

@Composable
fun AdminLoginScreen(
    isSignedIn: Boolean,
    isVerifying: Boolean,
    errorMessage: String?,
    currentEmailMasked: String,
    onVerifyExisting: () -> Unit,
    onEmailSignedIn: () -> Unit,
    onGoogleSignedIn: () -> Unit,
    onBackToStudentApp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember { CredentialManager.create(context) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    var signingIn by remember { mutableStateOf(false) }
    var googleSigningIn by remember { mutableStateOf(false) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf<String?>(null) }
    var resetSending by remember { mutableStateOf(false) }

    val busy = isVerifying || signingIn || googleSigningIn

    fun submitEmailLogin() {
        if (busy) return
        localError = null
        infoBanner = null
        emailError = when {
            email.isBlank() -> "Please enter your administrator email."
            !AuthValidation.isValidEmail(email) -> "Please enter a valid email address."
            else -> null
        }
        passwordError = if (password.isEmpty()) "Please enter your password." else null
        if (emailError != null || passwordError != null) return

        focusManager.clearFocus()
        signingIn = true
        AuthVerificationCoordinator.setSigningIn(true)
        scope.launch {
            try {
                val res = StudyArenaAuthService.signInWithEmail(
                    context = context,
                    email = email,
                    password = password,
                    rememberMe = true
                )
                res.onSuccess {
                    password = ""
                    onEmailSignedIn()
                }.onFailure { err ->
                    localError = err.message ?: "Incorrect email or password."
                }
            } finally {
                signingIn = false
                AuthVerificationCoordinator.setSigningIn(false)
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!resetSending) showForgotDialog = false },
            containerColor = CardBg,
            title = {
                Text("Reset Admin Password", color = TextPrimaryDark, style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your administrator email address. If an account exists, Firebase will send a password reset link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    NeonAuthTextField(
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it
                            resetError = null
                        },
                        label = "Administrator email",
                        placeholder = "admin@studyarena.app",
                        leadingIcon = Icons.Rounded.Email,
                        errorText = resetError,
                        enabled = !resetSending,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        testTag = "admin_forgot_email_input"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (resetSending) return@Button
                        if (!AuthValidation.isValidEmail(resetEmail)) {
                            resetError = "Please enter a valid email address."
                            return@Button
                        }
                        resetSending = true
                        scope.launch {
                            val res = StudyArenaAuthService.sendPasswordReset(resetEmail)
                            resetSending = false
                            res.onSuccess {
                                showForgotDialog = false
                                localError = null
                                infoBanner = "If an administrator account exists for that email, a password reset link has been sent."
                            }.onFailure { err ->
                                resetError = err.message ?: "Unable to send a reset email right now."
                            }
                        }
                    },
                    enabled = !resetSending,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                    modifier = Modifier.testTag("admin_forgot_submit_btn")
                ) {
                    Text(if (resetSending) "Sending..." else "Send Reset Link")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotDialog = false },
                    enabled = !resetSending
                ) {
                    Text("Cancel", color = TextSecondaryDark)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(BgMain, Color(0xFF14112E), BgMain))
            )
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardBg,
            border = BorderStroke(1.dp, PrimaryViolet.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudyArenaLogoMark(size = 46.dp, showTitle = true)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = "Admin Console",
                        tint = NeonPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Admin Console",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryDark
                    )
                }

                Text(
                    "Restricted to authorized administrators with server-managed Firebase custom claims.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )

                if (!infoBanner.isNullOrBlank()) {
                    AuthInlineBanner(message = infoBanner!!, type = AuthBannerType.SUCCESS)
                }

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    AuthInlineBanner(message = displayError, type = AuthBannerType.ERROR)
                }

                if (isSignedIn && !busy) {
                    Button(
                        onClick = {
                            localError = null
                            infoBanner = null
                            onVerifyExisting()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_verify_claim_btn")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Continue as ${currentEmailMasked.ifBlank { "Current Account" }}",
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
                        Text("or sign in", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
                    }
                }

                NeonAuthTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = null
                        localError = null
                    },
                    label = "Administrator email",
                    placeholder = "admin@studyarena.app",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = emailError,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                        autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    testTag = "admin_email_input"
                )

                NeonAuthTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = null
                        localError = null
                    },
                    label = "Password",
                    placeholder = "Enter administrator password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = passwordError,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitEmailLogin() }),
                    testTag = "admin_password_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            resetEmail = email
                            resetError = null
                            showForgotDialog = true
                        },
                        enabled = !busy,
                        modifier = Modifier.testTag("admin_forgot_password_btn")
                    ) {
                        Text(
                            "Forgot password?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SecondaryCyan
                        )
                    }
                }

                AuthLoadingButton(
                    text = "Sign In",
                    loadingText = if (isVerifying) "Verifying claims..." else "Signing in...",
                    isLoading = signingIn || isVerifying,
                    enabled = !googleSigningIn,
                    onClick = ::submitEmailLogin,
                    testTag = "admin_email_signin_btn"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
                    Text("OR", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
                }

                OutlinedButton(
                    onClick = {
                        if (busy) return@OutlinedButton
                        localError = null
                        infoBanner = null
                        googleSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                googleSigningIn = false
                                onGoogleSignedIn()
                            },
                            onAuthError = { msg ->
                                googleSigningIn = false
                                localError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                googleSigningIn = false
                                localError = "Sign-in cancelled."
                            }
                        )
                    },
                    enabled = !busy,
                    border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_google_signin_btn")
                ) {
                    if (googleSigningIn) {
                        CircularProgressIndicator(
                            color = SecondaryCyan,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Connecting to Google...", color = SecondaryCyan)
                    } else {
                        Icon(Icons.Rounded.Login, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Authorized Google Account", color = SecondaryCyan)
                    }
                }

                Text(
                    "No public administrator registration is available. Roles are provisioned strictly via trusted server Admin SDK custom claims.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryDark.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )

                OutlinedButton(
                    onClick = onBackToStudentApp,
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_back_to_student_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = TextSecondaryDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Return to StudyArena", color = TextSecondaryDark)
                }
            }
        }
    }
}

@Composable
fun AdminAccessDeniedScreen(
    currentEmailMasked: String,
    reasonMessage: String?,
    isRechecking: Boolean,
    onRecheckPermissions: () -> Unit,
    onTryAnotherAccount: () -> Unit,
    onReturnToStudyArena: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(BgMain, Color(0xFF1F0E1B), BgMain))
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("admin_access_denied_screen"),
            shape = RoundedCornerShape(22.dp),
            color = CardBg,
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ErrorRed.copy(alpha = 0.14f))
                        .border(1.5.dp, ErrorRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Access Denied",
                        tint = ErrorRed,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    "Access Denied",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryDark,
                    textAlign = TextAlign.Center
                )

                if (currentEmailMasked.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgMain,
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Text(
                            text = currentEmailMasked,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = TextSecondaryDark,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = reasonMessage?.takeIf { it.isNotBlank() }
                        ?: "This account does not have administrator permissions for StudyArena Admin. Standard student accounts are blocked from admin routes and data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BgMain.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Required Firebase Custom Claims",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WarningAmber
                        )
                        Text(
                            "{\"admin\": true, \"role\": \"super_admin\"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = SecondaryCyan
                        )
                    }
                }

                Button(
                    onClick = onRecheckPermissions,
                    enabled = !isRechecking,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_denied_recheck_btn")
                ) {
                    if (isRechecking) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refreshing token...")
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Re-check Permissions")
                    }
                }

                OutlinedButton(
                    onClick = onTryAnotherAccount,
                    enabled = !isRechecking,
                    border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_denied_switch_account_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign in with Another Account", color = SecondaryCyan)
                }

                OutlinedButton(
                    onClick = onReturnToStudyArena,
                    border = BorderStroke(1.dp, BorderColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_denied_return_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = TextSecondaryDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Return to StudyArena", color = TextSecondaryDark)
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    role: AdminRole,
    analytics: PlatformAnalyticsDoc?,
    students: List<StudentAdminSummary>,
    questions: List<AdminQuestionRecord>,
    mockTests: List<MockTestConfiguration>,
    battles: List<BattleRoom>,
    reports: List<ContentReportRecord>,
    logs: List<AdminActivityLog>,
    flags: List<FeatureFlagConfig>,
    onNavigate: (AdminRoute) -> Unit,
    onSwitchToStudentView: () -> Unit = {}
) {
    val totalStudents = analytics?.totalStudents ?: students.size.toLong()
    val dau = analytics?.dailyActiveUsers ?: 0L
    val premiumSubs = analytics?.premiumSubscribers ?: 0L
    val monthlyRev = analytics?.monthlyRevenueInr ?: 0L
    val quizzesDone = analytics?.quizzesCompleted ?: students.sumOf { it.totalQuizzes.toLong() }
    val activeBattles = analytics?.activeBattles ?: battles.count { it.status == "IN_PROGRESS" || it.status == "WAITING" }.toLong()
    val aiRequests = analytics?.aiRequests ?: 0L
    val pendingReports = analytics?.pendingReports ?: reports.count { it.status == "OPEN" || it.status == "UNDER_REVIEW" }.toLong()

    val examDist = remember(analytics, students) {
        if (!analytics?.examDistribution.isNullOrEmpty()) analytics!!.examDistribution.entries.map { it.key to it.value }
        else students.groupingBy { it.targetExam.ifBlank { "KCET" } }.eachCount().entries.map { it.key to it.value.toLong() }
    }
    val subjectDist = remember(analytics, questions) {
        if (!analytics?.subjectPopularity.isNullOrEmpty()) analytics!!.subjectPopularity.entries.map { it.key to it.value }
        else questions.groupingBy { it.subject.ifBlank { "Other" } }.eachCount().entries.map { it.key to it.value.toLong() }
    }
    val maintenanceOn = flags.firstOrNull { it.featureKey == "maintenance_mode" }?.enabledFlag == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cols = when {
            maxWidth >= 1080.dp -> 4
            maxWidth >= 680.dp -> 2
            else -> 1
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(BgMain),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val isCompactHeader = maxWidth < 520.dp
                if (isCompactHeader) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "Platform Overview",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryDark
                            )
                            Text(
                                text = "Signed in as ${role.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryCyan
                            )
                        }
                        OutlinedButton(
                            onClick = onSwitchToStudentView,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SecondaryCyan.copy(alpha = 0.08f),
                                contentColor = SecondaryCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_switch_to_student_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Switch to Student View",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Platform Overview",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryDark
                            )
                            Text(
                                text = "Signed in as ${role.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onSwitchToStudentView,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SecondaryCyan.copy(alpha = 0.08f),
                                contentColor = SecondaryCyan
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_switch_to_student_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Switch to Student View",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            if (analytics == null) {
                item {
                    AdminCard(borderColor = WarningAmber.copy(alpha = 0.45f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                            Text(
                                "Live aggregate doc platformAnalytics/summary not populated yet. Showing exact counts from loaded bounded records — no fabricated metrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                        }
                    }
                }
            }

            // KPI Rows
            item {
                val kpis = listOf(
                    Triple("Total Students", "$totalStudents", Triple("Loaded profiles", Icons.Rounded.Group, PrimaryViolet)),
                    Triple("Daily Active Users", if (dau > 0L) "$dau" else "—", Triple("From aggregates", Icons.Rounded.CheckCircle, SecondaryCyan)),
                    Triple("Premium Subscribers", if (premiumSubs > 0L) "$premiumSubs" else "—", Triple("Server-verified", Icons.Rounded.WorkspacePremium, XpGold)),
                    Triple("Monthly Revenue", if (monthlyRev > 0L) AdminFormatters.formatInr(monthlyRev) else "₹0", Triple("Verified payments", Icons.Rounded.Payments, CorrectEmerald)),
                    Triple("Quizzes Completed", "$quizzesDone", Triple("Cumulative", Icons.Rounded.Quiz, NeonPurple)),
                    Triple("Active Battles", "$activeBattles", Triple("Live & waiting", Icons.Rounded.Bolt, SecondaryCyan)),
                    Triple("AI Requests", if (aiRequests > 0L) "$aiRequests" else "—", Triple("Gemini AI Logic", Icons.Rounded.AutoAwesome, PrimaryViolet)),
                    Triple("Pending Reports", "$pendingReports", Triple("Open & in review", Icons.Rounded.ReportProblem, if (pendingReports > 0) ErrorRed else CorrectEmerald))
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    kpis.chunked(cols).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowItems.forEach { (label, value, meta) ->
                                AdminKpiCard(
                                    label = label,
                                    value = value,
                                    subtitle = meta.first,
                                    icon = meta.second,
                                    accent = meta.third,
                                    sparkline = if (label == "AI Requests") analytics?.aiSeries.orEmpty() else if (label == "Quizzes Completed") analytics?.quizSeries.orEmpty() else emptyList(),
                                    onClick = {
                                        when (label) {
                                            "Total Students", "Daily Active Users" -> onNavigate(AdminRoute.Users)
                                            "Premium Subscribers" -> if (role.canAccess(AdminRoute.Subscriptions)) onNavigate(AdminRoute.Subscriptions)
                                            "Monthly Revenue" -> if (role.canAccess(AdminRoute.Revenue)) onNavigate(AdminRoute.Revenue)
                                            "Active Battles" -> if (role.canAccess(AdminRoute.Battles)) onNavigate(AdminRoute.Battles)
                                            "AI Requests" -> if (role.canAccess(AdminRoute.AiManagement)) onNavigate(AdminRoute.AiManagement)
                                            "Pending Reports" -> if (role.canAccess(AdminRoute.Reports)) onNavigate(AdminRoute.Reports)
                                            else -> onNavigate(AdminRoute.Analytics)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            // Charts Grid
            item {
                val twoCol = cols >= 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (twoCol) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminLineChartCard("Student Registration Growth", analytics?.registrationSeries.orEmpty(), PrimaryViolet, Modifier.weight(1f))
                            AdminLineChartCard("Daily Active Students", analytics?.dailyActiveSeries.orEmpty(), SecondaryCyan, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminLineChartCard("Subscription Revenue (INR)", analytics?.revenueSeriesInr.orEmpty(), CorrectEmerald, Modifier.weight(1f))
                            AdminDonutChartCard(
                                "Free vs Premium Users",
                                listOf(
                                    Triple("Free", (totalStudents - premiumSubs).coerceAtLeast(0L), SecondaryCyan),
                                    Triple("Pro", premiumSubs, XpGold)
                                ),
                                Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminBarChartCard("Exam-wise Distribution", examDist, NeonPurple, Modifier.weight(1f))
                            AdminBarChartCard("Subject Popularity", subjectDist, SecondaryCyan, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminLineChartCard("AI API Usage", analytics?.aiSeries.orEmpty(), WarningAmber, Modifier.weight(1f))
                            AdminLineChartCard("Quiz Completion Trends", analytics?.quizSeries.orEmpty(), CorrectEmerald, Modifier.weight(1f))
                        }
                    } else {
                        AdminLineChartCard("Student Registration Growth", analytics?.registrationSeries.orEmpty(), PrimaryViolet)
                        AdminLineChartCard("Daily Active Students", analytics?.dailyActiveSeries.orEmpty(), SecondaryCyan)
                        AdminBarChartCard("Exam-wise Distribution", examDist, NeonPurple)
                        AdminBarChartCard("Subject Popularity", subjectDist, SecondaryCyan)
                    }
                }
            }

            // Recent sections
            item {
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("System Status", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            AdminStatusBadge(
                                label = if (maintenanceOn) "Maintenance Mode" else "Operational",
                                color = if (maintenanceOn) WarningAmber else CorrectEmerald
                            )
                        }
                        Text(
                            "Database: Named Firestore · Auth: Google Sign-In + Custom Claims · Pending Reviews: ${questions.count { it.reviewStatus == "PENDING_REVIEW" }} · Published Mocks: ${mockTests.count { it.status == "PUBLISHED" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            }

            item {
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Recently Registered Students", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            Text("View All", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan, modifier = Modifier.clickable { onNavigate(AdminRoute.Users) })
                        }
                        if (students.isEmpty()) {
                            Text("No student profiles loaded yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        } else {
                            students.take(5).forEach { s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(AdminRoute.UserDetail(s.userId.ifBlank { s.id })) }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(s.username.ifBlank { "Student" }, style = MaterialTheme.typography.bodyMedium, color = TextPrimaryDark)
                                        Text("${s.targetExam} · ${s.xp} XP", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                                    }
                                    AdminStatusBadge(if (s.suspendedFlag) "Suspended" else "Active", if (s.suspendedFlag) ErrorRed else CorrectEmerald)
                                }
                            }
                        }
                    }
                }
            }

            if (role.canAccess(AdminRoute.ActivityLogs)) {
                item {
                    AdminCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Recent Administrator Activity", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                                Text("Audit Logs", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan, modifier = Modifier.clickable { onNavigate(AdminRoute.ActivityLogs) })
                            }
                            if (logs.isEmpty()) {
                                Text("No audit events recorded yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            } else {
                                logs.take(5).forEach { l ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${l.action} · ${l.module}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimaryDark)
                                            Text("${l.adminRole} · ${AdminFormatters.formatDateTime(l.createdAt?.toDate()?.time)}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                                        }
                                        AdminStatusBadge(l.status, if (l.status == "SUCCESS") CorrectEmerald else ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun AdminAnalyticsScreen(
    analytics: PlatformAnalyticsDoc?,
    students: List<StudentAdminSummary>,
    questions: List<AdminQuestionRecord>,
    mockTests: List<MockTestConfiguration>,
    onNavigate: (AdminRoute) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Platform Analytics", style = MaterialTheme.typography.headlineSmall, color = TextPrimaryDark)
            Text("Real Firestore projections & maintained server aggregates.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
        }
        item {
            AdminBarChartCard(
                "Questions by Review Status",
                questions.groupingBy { it.reviewStatus }.eachCount().entries.map { it.key to it.value.toLong() },
                NeonPurple
            )
        }
        item {
            AdminBarChartCard(
                "Students by Target Exam",
                students.groupingBy { it.targetExam.ifBlank { "KCET" } }.eachCount().entries.map { it.key to it.value.toLong() },
                SecondaryCyan
            )
        }
        item {
            AdminBarChartCard(
                "Mock Tests by Status",
                mockTests.groupingBy { it.status }.eachCount().entries.map { it.key to it.value.toLong() },
                CorrectEmerald
            )
        }
        item {
            if (analytics == null) {
                AdminEmptyState(
                    title = "Time-series aggregates pending",
                    description = "Deploy the Cloud Functions triggers in admin-backend/functions/index.js to populate daily active, registration, and revenue trend lines.",
                    icon = Icons.Rounded.History,
                    actionLabel = "View Dashboard",
                    onAction = { onNavigate(AdminRoute.Dashboard) }
                )
            } else {
                AdminLineChartCard("Quiz Completion Trends", analytics.quizSeries, PrimaryViolet)
            }
        }
    }
}
