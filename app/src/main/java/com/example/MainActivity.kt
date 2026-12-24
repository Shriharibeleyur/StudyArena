package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminRepository
import com.example.data.QuestionBank
import com.example.data.StudyArenaRepository
import com.example.data.StudyArenaV2Repository
import com.example.model.AdminRoute
import com.example.model.FlashcardDeck
import com.example.model.QuizMode
import com.example.model.QuizQuestion
import com.example.model.QuizSessionConfig
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.admin.StudyArenaAdminHost
import com.example.ui.auth.AuthGateDestination
import com.example.ui.auth.AuthRoute
import com.example.ui.auth.AuthSessionPrefs
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.StudyArenaAuthHost
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.resolveAuthGate
import com.example.ui.auth.signOutUser
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.GradientButton
import com.example.ui.components.MainTab
import com.example.ui.components.NeonDesktopSidebar
import com.example.ui.components.StudyArenaLogoMark
import com.example.ui.screens.AchievementCardsScreen
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.AiQuizGeneratorScreen
import com.example.ui.screens.AiQuizPreviewScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.ArenaHomeScreen
import com.example.ui.screens.BattleRoomScreen
import com.example.ui.screens.CreateBattleScreen
import com.example.ui.screens.ExamSelectionScreen
import com.example.ui.screens.FlashcardStudyScreen
import com.example.ui.screens.FlashcardsLibraryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JoinBattleScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LearnSubjectsScreen
import com.example.ui.screens.MistakeNotebookScreen
import com.example.ui.screens.MockTestCatalogScreen
import com.example.ui.screens.MockTestDetailsScreen
import com.example.ui.screens.MockTestEngineScreen
import com.example.ui.screens.MockTestResultsScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizEngineScreen
import com.example.ui.screens.QuizResultsScreen
import com.example.ui.screens.QuizSetupScreen
import com.example.ui.screens.RevisionPlannerScreen
import com.example.ui.screens.SavedQuestionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyArenaProScreen
import com.example.ui.screens.SubjectChaptersScreen
import com.example.ui.screens.toQuizQuestions
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaTheme
import com.example.ui.viewmodel.StudyArenaV2ViewModel
import com.example.ui.viewmodel.StudyArenaViewModel
import com.example.util.AdaptiveLearningEngine
import com.example.util.ExamCatalog
import com.example.util.RevisionScheduler
import com.example.util.configureAppCheck
import com.example.util.observeNetworkConnectivity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private sealed interface AppRoute {
    val tabKey: String

    data object Home : AppRoute { override val tabKey = MainTab.HOME.route }
    data object Learn : AppRoute { override val tabKey = MainTab.LEARN.route }
    data class SubjectChapters(val subjectId: String) : AppRoute { override val tabKey = "learn_subject" }
    data class QuizSetup(val subjectId: String, val chapterId: String) : AppRoute { override val tabKey = "quiz_setup" }
    data object QuizEngine : AppRoute { override val tabKey = "quiz_engine" }
    data object QuizResults : AppRoute { override val tabKey = "quiz_results" }
    data object Arena : AppRoute { override val tabKey = MainTab.ARENA.route }
    data object ArenaCreate : AppRoute { override val tabKey = "arena_create" }
    data object ArenaJoin : AppRoute { override val tabKey = "arena_join" }
    data class ArenaRoom(val roomId: String) : AppRoute { override val tabKey = "arena_room" }
    data object AiHub : AppRoute { override val tabKey = MainTab.AI_QUIZ.route }
    data object AiQuiz : AppRoute { override val tabKey = "ai_pdf_quiz" }
    data object AiPreview : AppRoute { override val tabKey = "ai_preview" }
    data object AiTutor : AppRoute { override val tabKey = "ai_tutor" }
    data object MistakeNotebook : AppRoute { override val tabKey = "mistakes" }
    data object Flashcards : AppRoute { override val tabKey = "flashcards" }
    data class FlashcardStudy(val deckId: String) : AppRoute { override val tabKey = "flashcards" }
    data object RevisionPlanner : AppRoute { override val tabKey = "revision" }
    data object Exams : AppRoute { override val tabKey = "exams" }
    data object MockTests : AppRoute { override val tabKey = "mock_tests" }
    data object MockDetails : AppRoute { override val tabKey = "mock_tests" }
    data object MockEngine : AppRoute { override val tabKey = "mock_engine" }
    data object MockResults : AppRoute { override val tabKey = "mock_results" }
    data object Pro : AppRoute { override val tabKey = "pro" }
    data object AchievementCards : AppRoute { override val tabKey = "achievement_cards" }
    data object NotificationSettings : AppRoute { override val tabKey = "notification_settings" }
    data object Leaderboard : AppRoute { override val tabKey = "leaderboard" }
    data object Performance : AppRoute { override val tabKey = "performance" }
    data object SavedQuestions : AppRoute { override val tabKey = "saved" }
    data object Profile : AppRoute { override val tabKey = MainTab.PROFILE.route }
    data object Settings : AppRoute { override val tabKey = "settings" }
}

private fun AppRoute.isMainTab(): Boolean = when (this) {
    AppRoute.Home, AppRoute.Learn, AppRoute.Arena, AppRoute.AiHub, AppRoute.Profile -> true
    else -> false
}

class MainActivity : ComponentActivity() {
    private val deepLinkInviteState = mutableStateOf<String?>(null)
    private val deepLinkAdminRouteState = mutableStateOf<AdminRoute?>(null)
    private val deepLinkAuthRouteState = mutableStateOf<AuthRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check FIRST with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        handleIncomingUri(intent?.data)

        setContent {
            StudyArenaRoot(
                incomingInvite = deepLinkInviteState.value,
                onConsumeInvite = { deepLinkInviteState.value = null },
                incomingAdminRoute = deepLinkAdminRouteState.value,
                onConsumeAdminRoute = { deepLinkAdminRouteState.value = null },
                incomingAuthRoute = deepLinkAuthRouteState.value,
                onConsumeAuthRoute = { deepLinkAuthRouteState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingUri(intent.data)
    }

    private fun handleIncomingUri(uri: Uri?) {
        if (uri == null) return
        val parsedAdmin = AdminRoute.fromUri(uri)
        if (parsedAdmin != null) {
            deepLinkAdminRouteState.value = parsedAdmin
            return
        }
        val parsedAuth = AuthRoute.fromUri(uri)
        if (parsedAuth != null) {
            deepLinkAuthRouteState.value = parsedAuth
            return
        }
        extractInviteToken(uri)?.let { token ->
            deepLinkInviteState.value = token
        }
    }

    private fun extractInviteToken(uri: Uri?): String? {
        if (uri == null) return null
        val pathToken = uri.pathSegments.lastOrNull()?.takeIf { it.isNotBlank() && it != "challenge" }
        val raw = pathToken ?: uri.getQueryParameter("code") ?: uri.getQueryParameter("token")
        return AuthValidation.validateInternalInviteToken(raw)
    }
}

@Composable
private fun StudyArenaRoot(
    incomingInvite: String?,
    onConsumeInvite: () -> Unit,
    incomingAdminRoute: AdminRoute? = null,
    onConsumeAdminRoute: () -> Unit = {},
    incomingAuthRoute: AuthRoute? = null,
    onConsumeAuthRoute: () -> Unit = {}
) {
    val appContext = LocalContext.current.applicationContext
    val auth = remember {
        Firebase.auth.also { AuthSessionPrefs.enforceSessionPolicyOnColdStart(appContext, it) }
    }
    val sessionState by AuthVerificationCoordinator.sessionState.collectAsStateWithLifecycle()
    val isRegisteringInFlight by AuthVerificationCoordinator.isRegisteringInFlight.collectAsStateWithLifecycle()
    val isSigningInInFlight by AuthVerificationCoordinator.isSigningInInFlight.collectAsStateWithLifecycle()
    val authFlowBusy = isRegisteringInFlight || isSigningInInFlight

    var checkingVerifiedOnStart by remember { mutableStateOf(false) }
    var lastReloadIdentity by remember { mutableStateOf<String?>(null) }
    var activeAdminRoute by remember { mutableStateOf<AdminRoute?>(null) }
    var forcedAuthRoute by remember { mutableStateOf<AuthRoute?>(null) }

    LaunchedEffect(incomingAdminRoute) {
        if (incomingAdminRoute != null) {
            activeAdminRoute = incomingAdminRoute
            onConsumeAdminRoute()
        }
    }

    LaunchedEffect(incomingAuthRoute) {
        if (incomingAuthRoute != null) {
            forcedAuthRoute = incomingAuthRoute
            onConsumeAuthRoute()
        }
    }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val u = firebaseAuth.currentUser
            if (u == null) {
                lastReloadIdentity = null
                checkingVerifiedOnStart = false
                AuthVerificationCoordinator.syncSessionFromListener(null)
            } else {
                AuthVerificationCoordinator.syncSessionFromListener(u)
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // Re-check Firebase server state once per restored (uid, email) session when local cache says
    // unverified, so users who already verified their email are never prompted to verify again on
    // login or app restart. Never sends a verification email automatically.
    val reloadIdentity = sessionState.uid?.let { "$it|${sessionState.email.orEmpty().lowercase()}" }
    LaunchedEffect(reloadIdentity, sessionState.needsEmailVerification, authFlowBusy) {
        val idKey = reloadIdentity ?: return@LaunchedEffect
        if (!sessionState.needsEmailVerification || authFlowBusy || lastReloadIdentity == idKey) return@LaunchedEffect
        lastReloadIdentity = idKey
        checkingVerifiedOnStart = true
        try {
            StudyArenaAuthService.reloadAndCheckEmailVerified(forceTokenRefresh = true)
        } finally {
            checkingVerifiedOnStart = false
        }
    }

    // Automatically clear a plain /verify-email deep link if Firebase confirms the user is already verified
    LaunchedEffect(forcedAuthRoute, sessionState.uid, sessionState.needsEmailVerification, sessionState.loading) {
        val forced = forcedAuthRoute
        if (
            !sessionState.loading &&
            sessionState.uid != null &&
            !sessionState.needsEmailVerification &&
            forced is AuthRoute.VerifyEmail &&
            forced.incomingOobCode == null
        ) {
            forcedAuthRoute = null
        }
    }

    if (activeAdminRoute != null) {
        StudyArenaAdminHost(
            initialRoute = activeAdminRoute ?: AdminRoute.Login,
            onExitToStudentApp = { activeAdminRoute = null }
        )
        return
    }

    val forcedActionScreen = forcedAuthRoute is AuthRoute.ResetPassword ||
        forcedAuthRoute is AuthRoute.PasswordResetSuccess ||
        (forcedAuthRoute is AuthRoute.VerifyEmail &&
            (forcedAuthRoute as AuthRoute.VerifyEmail).incomingOobCode != null &&
            (sessionState.uid == null || sessionState.needsEmailVerification))

    val pendingInitialReload = reloadIdentity != null &&
        sessionState.needsEmailVerification &&
        !authFlowBusy &&
        lastReloadIdentity != reloadIdentity

    val gate = resolveAuthGate(
        loading = sessionState.loading || pendingInitialReload || (checkingVerifiedOnStart && !authFlowBusy),
        hasUser = sessionState.uid != null,
        hasPasswordProvider = sessionState.hasPasswordProvider,
        emailVerified = sessionState.emailVerified,
        onboardingCompleted = true, // StudyArenaAppShell gates onboarding strictly from Firestore profile
        isForcedResetAction = forcedActionScreen
    )

    if (gate == AuthGateDestination.LOADING) {
        StudyArenaTheme(darkTheme = true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StudyArenaLogoMark(size = 56.dp, showTitle = true)
                    CircularProgressIndicator(color = SecondaryCyan, modifier = Modifier.size(28.dp))
                }
            }
        }
        return
    }

    val user = sessionState.currentUser ?: auth.currentUser
    if (
        gate == AuthGateDestination.LOGIN ||
        gate == AuthGateDestination.VERIFY_EMAIL ||
        authFlowBusy ||
        user == null
    ) {
        StudyArenaTheme(darkTheme = true) {
            StudyArenaAuthHost(
                initialRoute = forcedAuthRoute ?: AuthRoute.Login,
                forceVerifyEmail = gate == AuthGateDestination.VERIFY_EMAIL && !forcedActionScreen && !authFlowBusy,
                allowAutoGoogleSignIn = gate == AuthGateDestination.LOGIN && forcedAuthRoute == null && !authFlowBusy,
                onAuthVerified = {
                    val refreshed = Firebase.auth.currentUser
                    if (refreshed != null) {
                        lastReloadIdentity = "${refreshed.uid}|${refreshed.email.orEmpty().lowercase()}"
                        val alreadyVerified = refreshed.isEmailVerified ||
                            (sessionState.serverVerifiedUid == refreshed.uid &&
                                sessionState.serverVerifiedEmail.orEmpty().equals(refreshed.email.orEmpty(), ignoreCase = true))
                        AuthVerificationCoordinator.syncSessionFromServerReload(
                            user = refreshed,
                            emailVerifiedOverride = alreadyVerified
                        )
                    } else {
                        AuthVerificationCoordinator.syncSessionFromListener(null)
                    }
                },
                onClearForcedAuthRoute = { forcedAuthRoute = null }
            )
        }
    } else {
        key(user.uid) {
            val context = LocalContext.current.applicationContext
            val vm: StudyArenaViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        StudyArenaViewModel(StudyArenaRepository(context))
                    }
                }
            )
            val v2Vm: StudyArenaV2ViewModel = viewModel(
                key = "v2_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        StudyArenaV2ViewModel(
                            repo = StudyArenaV2Repository(context),
                            onToast = { msg -> vm.showMessage(msg) }
                        )
                    }
                }
            )
            StudyArenaAppShell(
                uid = user.uid,
                fallbackDisplayName = user.displayName ?: "Student",
                viewModel = vm,
                v2ViewModel = v2Vm,
                incomingInvite = incomingInvite,
                onConsumeInvite = onConsumeInvite,
                onOpenAdminConsole = { activeAdminRoute = AdminRoute.Login },
                onOpenAdminPanel = { activeAdminRoute = AdminRoute.Dashboard }
            )
        }
    }
}

@Composable
private fun StudyArenaAppShell(
    uid: String,
    fallbackDisplayName: String,
    viewModel: StudyArenaViewModel,
    v2ViewModel: StudyArenaV2ViewModel,
    incomingInvite: String?,
    onConsumeInvite: () -> Unit,
    onOpenAdminConsole: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val attemptsState by viewModel.attemptsState.collectAsStateWithLifecycle()
    val savedState by viewModel.savedQuestionsState.collectAsStateWithLifecycle()
    val topicState by viewModel.topicPerformanceState.collectAsStateWithLifecycle()
    val aiQuizzesState by viewModel.aiQuizzesState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val battleHistoryState by viewModel.battleHistoryState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()

    val activeQuizConfig by viewModel.activeQuizConfig.collectAsStateWithLifecycle()
    val lastQuizResult by viewModel.lastQuizResult.collectAsStateWithLifecycle()
    val aiGenStatus by viewModel.aiGenStatus.collectAsStateWithLifecycle()
    val aiPreview by viewModel.aiPreview.collectAsStateWithLifecycle()
    val aiPreviewMeta by viewModel.aiPreviewMeta.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val battleRoomError by viewModel.battleRoomError.collectAsStateWithLifecycle()
    val pendingInviteToken by viewModel.pendingInviteToken.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    // V2.0 StateFlows
    val isOnline by remember(context) { observeNetworkConnectivity(context) }
        .collectAsStateWithLifecycle(initialValue = true)
    val adminRepoForFlags = remember(context) { AdminRepository(context.applicationContext) }
    val featureFlagsMap by remember(adminRepoForFlags) { adminRepoForFlags.observeFeatureFlags() }
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val publishedQuestionsList by remember(adminRepoForFlags) { adminRepoForFlags.observePublishedQuestions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val publishedMockTestsList by remember(adminRepoForFlags) { adminRepoForFlags.observePublishedMockTests() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(publishedQuestionsList) {
        QuestionBank.updatePublishedQuestions(publishedQuestionsList)
    }
    LaunchedEffect(publishedMockTestsList) {
        ExamCatalog.updatePublishedMockTests(publishedMockTestsList)
    }
    val maintenanceModeOn = featureFlagsMap["maintenance_mode"]?.enabledFlag == true
    val conversationsState by v2ViewModel.conversationsState.collectAsStateWithLifecycle()
    val mistakesState by v2ViewModel.mistakesState.collectAsStateWithLifecycle()
    val decksState by v2ViewModel.decksState.collectAsStateWithLifecycle()
    val revisionPlanState by v2ViewModel.revisionPlanState.collectAsStateWithLifecycle()
    val revisionTasksState by v2ViewModel.revisionTasksState.collectAsStateWithLifecycle()
    val mockAttemptsState by v2ViewModel.mockAttemptsState.collectAsStateWithLifecycle()
    val notificationPrefsState by v2ViewModel.notificationPrefsState.collectAsStateWithLifecycle()
    val subscriptionState by v2ViewModel.subscriptionState.collectAsStateWithLifecycle()
    val activeConversationId by v2ViewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by v2ViewModel.activeMessages.collectAsStateWithLifecycle()
    val streamingReply by v2ViewModel.streamingReply.collectAsStateWithLifecycle()
    val tutorLoading by v2ViewModel.tutorLoading.collectAsStateWithLifecycle()
    val tutorError by v2ViewModel.tutorError.collectAsStateWithLifecycle()
    val extractedImage by v2ViewModel.extractedImage.collectAsStateWithLifecycle()
    val extractingImage by v2ViewModel.extractingImage.collectAsStateWithLifecycle()
    val pendingTutorPrompt by v2ViewModel.pendingTutorPrompt.collectAsStateWithLifecycle()
    val generatingFlashcards by v2ViewModel.generatingFlashcards.collectAsStateWithLifecycle()
    val aiInsights by v2ViewModel.aiInsights.collectAsStateWithLifecycle()
    val insightsLoading by v2ViewModel.insightsLoading.collectAsStateWithLifecycle()
    val insightsError by v2ViewModel.insightsError.collectAsStateWithLifecycle()
    val selectedMockTest by v2ViewModel.selectedMockTest.collectAsStateWithLifecycle()
    val activeMockQuestions by v2ViewModel.activeMockQuestions.collectAsStateWithLifecycle()
    val lastMockResult by v2ViewModel.lastMockResult.collectAsStateWithLifecycle()

    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Home) }
    val currentRoute = backStack.lastOrNull() ?: AppRoute.Home
    var preselectedBattleQuestions by remember { mutableStateOf<List<QuizQuestion>?>(null) }

    fun navigateTo(route: AppRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun selectMainTab(tab: MainTab) {
        val target = when (tab) {
            MainTab.HOME -> AppRoute.Home
            MainTab.LEARN -> AppRoute.Learn
            MainTab.ARENA -> AppRoute.Arena
            MainTab.AI_QUIZ -> AppRoute.AiHub
            MainTab.PROFILE -> AppRoute.Profile
        }
        backStack.clear()
        backStack.add(target)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            backStack.clear()
            backStack.add(AppRoute.Home)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    LaunchedEffect(incomingInvite) {
        if (!incomingInvite.isNullOrBlank()) {
            viewModel.setPendingInvite(incomingInvite)
            onConsumeInvite()
            navigateTo(AppRoute.ArenaJoin)
        }
    }

    val profileData = (profileState as? UiState.Success)?.data
    val darkTheme = profileData?.darkTheme ?: true

    StudyArenaTheme(darkTheme = darkTheme) {
        if (maintenanceModeOn) {
            val msg = featureFlagsMap["maintenance_mode"]?.unavailableMessage
                ?.ifBlank { "StudyArena is undergoing scheduled maintenance. Please check back shortly." }
                ?: "StudyArena is undergoing scheduled maintenance. Please check back shortly."
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    StudyArenaLogoMark(size = 52.dp, showTitle = true)
                    Text("Maintenance Mode", style = MaterialTheme.typography.headlineSmall)
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    GradientButton(
                        text = "Admin Sign In",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenAdminConsole
                    )
                }
            }
            return@StudyArenaTheme
        }
        when (val state = profileState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudyArenaLogoMark(size = 56.dp, showTitle = true)
                        CircularProgressIndicator(color = SecondaryCyan, modifier = Modifier.size(28.dp))
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        StudyArenaLogoMark(size = 52.dp, showTitle = true)
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        GradientButton(
                            text = "Sign Out & Retry",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { signOutUser(context, scope) }
                        )
                    }
                }
            }

            is UiState.Success -> {
                val profile = state.data ?: UserProfile(
                    userId = uid,
                    username = fallbackDisplayName.ifBlank { "Student" },
                    onboardingCompleted = false
                )

                if (!profile.onboardingCompleted) {
                    OnboardingScreen(
                        initialUsername = profile.username.ifBlank { fallbackDisplayName },
                        onFinish = { username, avatarId, academicLevel, subjects, dailyGoal ->
                            viewModel.completeOnboarding(
                                username = username,
                                avatarId = avatarId,
                                academicLevel = academicLevel,
                                subjects = subjects,
                                dailyGoalMinutes = dailyGoal,
                                onDone = { selectMainTab(MainTab.HOME) }
                            )
                        }
                    )
                } else {
                    val attempts = (attemptsState as? UiState.Success)?.data ?: emptyList()
                    val savedQuestions = (savedState as? UiState.Success)?.data ?: emptyList()
                    val topicPerf = (topicState as? UiState.Success)?.data ?: emptyList()
                    val aiQuizzes = (aiQuizzesState as? UiState.Success)?.data ?: emptyList()
                    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
                    val battleHistory = (battleHistoryState as? UiState.Success)?.data ?: emptyList()
                    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
                    val bookmarkedIds = remember(savedQuestions) {
                        savedQuestions.map { it.questionKey.ifBlank { it.id } }.toSet()
                    }
                    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
                    val mistakes = (mistakesState as? UiState.Success)?.data ?: emptyList()
                    val decks = (decksState as? UiState.Success)?.data ?: emptyList()
                    val revisionPlan = (revisionPlanState as? UiState.Success)?.data
                    val revisionTasks = (revisionTasksState as? UiState.Success)?.data ?: emptyList()
                    val mockAttempts = (mockAttemptsState as? UiState.Success)?.data ?: emptyList()
                    val notificationPrefs = (notificationPrefsState as? UiState.Success)?.data
                    val pendingMistakesCount = remember(mistakes) { mistakes.count { !it.masteredFlag } }
                    val dueFlashcardsCount = remember(decks) { decks.sumOf { it.dueCards } }
                    val todayKey = remember { RevisionScheduler.todayKey() }
                    val pendingTasksToday = remember(revisionTasks, todayKey) {
                        revisionTasks.count { it.dayKey == todayKey && !it.completedFlag && it.taskType != "break" }
                    }
                    val isPro = subscriptionState?.isProActive == true

                    val isFullscreenSession = currentRoute == AppRoute.QuizEngine ||
                        currentRoute == AppRoute.MockEngine ||
                        currentRoute is AppRoute.ArenaRoom
                    val showBottomBar = currentRoute.isMainTab()

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useSidebar = maxWidth >= 840.dp && !isFullscreenSession
                        val showFloatingBottom = showBottomBar && !useSidebar

                        Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                            if (useSidebar) {
                                NeonDesktopSidebar(
                                    currentRouteKey = currentRoute.tabKey,
                                    onNavigate = { key ->
                                        when (key) {
                                            "home" -> selectMainTab(MainTab.HOME)
                                            "learn" -> selectMainTab(MainTab.LEARN)
                                            "arena" -> selectMainTab(MainTab.ARENA)
                                            "ai_quiz" -> selectMainTab(MainTab.AI_QUIZ)
                                            "ai_tutor" -> navigateTo(AppRoute.AiTutor)
                                            "mock_tests" -> navigateTo(AppRoute.MockTests)
                                            "revision" -> navigateTo(AppRoute.RevisionPlanner)
                                            "flashcards" -> navigateTo(AppRoute.Flashcards)
                                            "mistakes" -> navigateTo(AppRoute.MistakeNotebook)
                                            "exams" -> navigateTo(AppRoute.Exams)
                                            "pro" -> navigateTo(AppRoute.Pro)
                                            "profile" -> selectMainTab(MainTab.PROFILE)
                                            "leaderboard" -> navigateTo(AppRoute.Leaderboard)
                                            "performance" -> navigateTo(AppRoute.Performance)
                                            "saved" -> navigateTo(AppRoute.SavedQuestions)
                                            "settings" -> navigateTo(AppRoute.Settings)
                                        }
                                    },
                                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                                )
                            }

                            Scaffold(
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.background,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                snackbarHost = {
                                    SnackbarHost(
                                        hostState = snackbarHostState,
                                        modifier = Modifier.padding(bottom = if (showFloatingBottom) 88.dp else 16.dp)
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            top = innerPadding.calculateTopPadding(),
                                            bottom = if (showFloatingBottom) 0.dp else innerPadding.calculateBottomPadding()
                                        )
                                        .consumeWindowInsets(
                                            if (showFloatingBottom) {
                                                androidx.compose.foundation.layout.PaddingValues(
                                                    top = innerPadding.calculateTopPadding()
                                                )
                                            } else {
                                                innerPadding
                                            }
                                        )
                                ) {
                            Crossfade(
                                targetState = currentRoute,
                                animationSpec = tween(if (profile.reducedMotion) 0 else 220),
                                label = "route_crossfade"
                            ) { route ->
                                when (route) {
                                    AppRoute.Home -> {
                                        HomeDashboardScreen(
                                            profile = profile,
                                            attempts = attempts,
                                            topicPerf = topicPerf,
                                            leaderboard = leaderboard,
                                            notifications = notifications,
                                            onCreateBattle = {
                                                preselectedBattleQuestions = null
                                                navigateTo(AppRoute.ArenaCreate)
                                            },
                                            onJoinBattle = { navigateTo(AppRoute.ArenaJoin) },
                                            onOpenAiQuiz = { selectMainTab(MainTab.AI_QUIZ) },
                                            onOpenLearn = { selectMainTab(MainTab.LEARN) },
                                            onOpenPerformance = { navigateTo(AppRoute.Performance) },
                                            onOpenLeaderboard = { navigateTo(AppRoute.Leaderboard) },
                                            onOpenChapter = { subjectId, chapterId ->
                                                navigateTo(AppRoute.QuizSetup(subjectId, chapterId))
                                            },
                                            onPracticeWeakTopic = { topicName, subjectId ->
                                                val qs = QuestionBank.questionsForSubject(subjectId)
                                                    .filter { it.topic.equals(topicName, ignoreCase = true) }
                                                    .ifEmpty { QuestionBank.questionsForSubject(subjectId).take(5) }
                                                viewModel.startQuiz(
                                                    QuizSessionConfig(
                                                        title = "Revise: $topicName",
                                                        subjectId = subjectId,
                                                        chapterId = "weak_topic",
                                                        chapterTitle = topicName,
                                                        difficulty = "Mixed",
                                                        mode = QuizMode.PRACTICE,
                                                        timePerQuestionSec = 60,
                                                        questions = qs
                                                    )
                                                )
                                                navigateTo(AppRoute.QuizEngine)
                                            },
                                            onMarkNotificationRead = viewModel::markNotificationRead,
                                            onOpenProfile = { selectMainTab(MainTab.PROFILE) },
                                            isOnline = isOnline,
                                            pendingMistakesCount = pendingMistakesCount,
                                            dueFlashcardsCount = dueFlashcardsCount,
                                            pendingTasksToday = pendingTasksToday,
                                            onOpenAiTutor = { navigateTo(AppRoute.AiTutor) },
                                            onOpenRevisionPlanner = { navigateTo(AppRoute.RevisionPlanner) },
                                            onOpenMistakes = { navigateTo(AppRoute.MistakeNotebook) },
                                            onOpenFlashcards = { navigateTo(AppRoute.Flashcards) },
                                            onOpenMockTests = { navigateTo(AppRoute.MockTests) }
                                        )
                                    }

                                    AppRoute.Learn -> {
                                        val adaptiveRec = remember(topicPerf, attempts, profile.subjects) {
                                            AdaptiveLearningEngine.buildRecommendation(topicPerf, attempts, profile.subjects)
                                        }
                                        LearnSubjectsScreen(
                                            attempts = attempts,
                                            onSelectSubject = { subjectId ->
                                                navigateTo(AppRoute.SubjectChapters(subjectId))
                                            },
                                            adaptiveReason = adaptiveRec.reason,
                                            targetExam = profile.targetExam,
                                            onStartAdaptive = {
                                                viewModel.startQuiz(
                                                    QuizSessionConfig(
                                                        title = "Adaptive: ${adaptiveRec.focusTopic}",
                                                        subjectId = adaptiveRec.focusSubject,
                                                        chapterId = "adaptive_session",
                                                        chapterTitle = adaptiveRec.focusTopic,
                                                        difficulty = adaptiveRec.recommendedDifficulty,
                                                        mode = QuizMode.PRACTICE,
                                                        timePerQuestionSec = 60,
                                                        questions = adaptiveRec.questions
                                                    )
                                                )
                                                navigateTo(AppRoute.QuizEngine)
                                            },
                                            onOpenMockTests = { navigateTo(AppRoute.MockTests) },
                                            onOpenRevision = { navigateTo(AppRoute.RevisionPlanner) },
                                            onOpenMistakes = { navigateTo(AppRoute.MistakeNotebook) },
                                            onSwitchExam = { navigateTo(AppRoute.Exams) }
                                        )
                                    }

                                    is AppRoute.SubjectChapters -> {
                                        BackHandler { popBack() }
                                        SubjectChaptersScreen(
                                            subjectId = route.subjectId,
                                            attempts = attempts,
                                            onBack = ::popBack,
                                            onSelectChapter = { ch ->
                                                navigateTo(AppRoute.QuizSetup(ch.subjectId, ch.id))
                                            }
                                        )
                                    }

                                    is AppRoute.QuizSetup -> {
                                        BackHandler { popBack() }
                                        QuizSetupScreen(
                                            chapterId = route.chapterId,
                                            subjectId = route.subjectId,
                                            onBack = ::popBack,
                                            onStartQuiz = { config ->
                                                viewModel.startQuiz(config)
                                                navigateTo(AppRoute.QuizEngine)
                                            }
                                        )
                                    }

                                    AppRoute.QuizEngine -> {
                                        BackHandler { popBack() }
                                        val config = activeQuizConfig
                                        if (config == null) {
                                            LaunchedEffect(Unit) { selectMainTab(MainTab.HOME) }
                                        } else {
                                            QuizEngineScreen(
                                                config = config,
                                                bookmarkedIds = bookmarkedIds,
                                                onToggleBookmark = viewModel::toggleBookmark,
                                                onExit = ::popBack,
                                                onSubmit = { answers, elapsedSec ->
                                                    v2ViewModel.captureQuizMistakes(config.questions, answers, "quiz")
                                                    viewModel.finishQuiz(
                                                        config = config,
                                                        answers = answers,
                                                        totalTimeSeconds = elapsedSec,
                                                        onRecorded = {
                                                            backStack.remove(AppRoute.QuizEngine)
                                                            navigateTo(AppRoute.QuizResults)
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    AppRoute.QuizResults -> {
                                        BackHandler { selectMainTab(MainTab.HOME) }
                                        val result = lastQuizResult
                                        if (result == null) {
                                            LaunchedEffect(Unit) { selectMainTab(MainTab.HOME) }
                                        } else {
                                            QuizResultsScreen(
                                                result = result,
                                                bookmarkedIds = bookmarkedIds,
                                                onToggleBookmark = viewModel::toggleBookmark,
                                                onRetryIncorrect = { incorrectQs ->
                                                    viewModel.startQuiz(
                                                        result.config.copy(
                                                            title = "Retry: ${result.config.chapterTitle}",
                                                            mode = QuizMode.PRACTICE,
                                                            questions = incorrectQs
                                                        )
                                                    )
                                                    backStack.remove(AppRoute.QuizResults)
                                                    navigateTo(AppRoute.QuizEngine)
                                                },
                                                onPracticeAgain = {
                                                    viewModel.startQuiz(result.config)
                                                    backStack.remove(AppRoute.QuizResults)
                                                    navigateTo(AppRoute.QuizEngine)
                                                },
                                                onChallengeFriend = {
                                                    preselectedBattleQuestions = result.config.questions
                                                    navigateTo(AppRoute.ArenaCreate)
                                                },
                                                onReportQuestion = { refId, desc ->
                                                    viewModel.submitReport("question_issue", refId, desc)
                                                },
                                                onReturnHome = { selectMainTab(MainTab.HOME) }
                                            )
                                        }
                                    }

                                    AppRoute.Arena -> {
                                        ArenaHomeScreen(
                                            profile = profile,
                                            history = battleHistory,
                                            onCreateBattle = {
                                                preselectedBattleQuestions = null
                                                navigateTo(AppRoute.ArenaCreate)
                                            },
                                            onJoinBattle = { navigateTo(AppRoute.ArenaJoin) },
                                            onOpenRoom = { roomId ->
                                                navigateTo(AppRoute.ArenaRoom(roomId))
                                            }
                                        )
                                    }

                                    AppRoute.ArenaCreate -> {
                                        BackHandler { popBack() }
                                        CreateBattleScreen(
                                            aiQuizzes = aiQuizzes,
                                            errorMessage = battleRoomError,
                                            preselectedQuestions = preselectedBattleQuestions,
                                            onBack = {
                                                viewModel.clearBattleError()
                                                popBack()
                                            },
                                            onCreate = { subjectId, chapterId, chapterTitle, difficulty, count, timeSec, customQs ->
                                                viewModel.createBattleRoom(
                                                    subjectId = subjectId,
                                                    chapterId = chapterId,
                                                    chapterTitle = chapterTitle,
                                                    difficulty = difficulty,
                                                    questionCount = count,
                                                    timePerQuestionSec = timeSec,
                                                    customQuestions = customQs,
                                                    onCreated = { roomId ->
                                                        preselectedBattleQuestions = null
                                                        backStack.remove(AppRoute.ArenaCreate)
                                                        navigateTo(AppRoute.ArenaRoom(roomId))
                                                    }
                                                )
                                            }
                                        )
                                    }

                                    AppRoute.ArenaJoin -> {
                                        BackHandler { popBack() }
                                        JoinBattleScreen(
                                            initialCode = pendingInviteToken.orEmpty(),
                                            errorMessage = battleRoomError,
                                            onBack = {
                                                viewModel.clearBattleError()
                                                viewModel.setPendingInvite(null)
                                                popBack()
                                            },
                                            onJoin = { code ->
                                                viewModel.joinBattle(code) { roomId ->
                                                    backStack.remove(AppRoute.ArenaJoin)
                                                    navigateTo(AppRoute.ArenaRoom(roomId))
                                                }
                                            }
                                        )
                                    }

                                    is AppRoute.ArenaRoom -> {
                                        BackHandler { selectMainTab(MainTab.ARENA) }
                                        BattleRoomScreen(
                                            roomId = route.roomId,
                                            currentUserId = uid,
                                            viewModel = viewModel,
                                            onLeave = { selectMainTab(MainTab.ARENA) },
                                            onCopyToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    AppRoute.AiHub -> {
                                        AiHubScreen(
                                            targetExam = profile.targetExam,
                                            doubtsUsedToday = v2ViewModel.currentDailyDoubtCount(),
                                            doubtsDailyLimit = v2ViewModel.currentDailyDoubtLimit(),
                                            quizzesUsedMonth = v2ViewModel.currentMonthlyQuizCount(),
                                            quizzesMonthlyLimit = v2ViewModel.currentMonthlyQuizLimit(),
                                            pendingMistakesCount = pendingMistakesCount,
                                            dueFlashcardsCount = dueFlashcardsCount,
                                            pendingTasksToday = pendingTasksToday,
                                            isPro = isPro,
                                            onOpenTutor = { navigateTo(AppRoute.AiTutor) },
                                            onOpenPdfQuiz = { navigateTo(AppRoute.AiQuiz) },
                                            onOpenRevisionPlanner = { navigateTo(AppRoute.RevisionPlanner) },
                                            onOpenFlashcards = { navigateTo(AppRoute.Flashcards) },
                                            onOpenMistakes = { navigateTo(AppRoute.MistakeNotebook) },
                                            onOpenInsights = { navigateTo(AppRoute.Performance) },
                                            onOpenPro = { navigateTo(AppRoute.Pro) }
                                        )
                                    }

                                    AppRoute.AiTutor -> {
                                        AiTutorScreen(
                                            targetExam = profile.targetExam,
                                            conversations = conversations,
                                            activeConversationId = activeConversationId,
                                            messages = activeMessages,
                                            streamingReply = streamingReply,
                                            isLoading = tutorLoading,
                                            errorMessage = tutorError,
                                            extractedImage = extractedImage,
                                            isExtractingImage = extractingImage,
                                            initialPrompt = pendingTutorPrompt,
                                            doubtsUsedToday = v2ViewModel.currentDailyDoubtCount(),
                                            doubtsDailyLimit = v2ViewModel.currentDailyDoubtLimit(),
                                            onConsumeInitialPrompt = { v2ViewModel.consumePendingTutorPrompt() },
                                            onBack = ::popBack,
                                            onNewChat = v2ViewModel::startNewConversation,
                                            onOpenConversation = v2ViewModel::openConversation,
                                            onDeleteConversation = v2ViewModel::deleteConversation,
                                            onClearAllConversations = v2ViewModel::clearAllConversations,
                                            onExtractImage = v2ViewModel::extractQuestionFromImage,
                                            onClearExtractedImage = v2ViewModel::clearExtractedImage,
                                            onClearError = v2ViewModel::clearTutorError,
                                            onSendDoubt = v2ViewModel::sendDoubt,
                                            onAddToRevision = { subj, title -> v2ViewModel.addQuickRevisionTask(subj, title) },
                                            onReportResponse = { refId, snippet ->
                                                viewModel.submitReport("ai_response_issue", refId, snippet)
                                            },
                                            onToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    AppRoute.MistakeNotebook -> {
                                        MistakeNotebookScreen(
                                            mistakes = mistakes,
                                            onBack = ::popBack,
                                            onRetryQuestions = { qs ->
                                                if (qs.isNotEmpty()) {
                                                    viewModel.startQuiz(
                                                        QuizSessionConfig(
                                                            title = "Mistake Retry",
                                                            subjectId = qs.first().subjectId,
                                                            chapterId = "mistake_retry",
                                                            chapterTitle = "Mistake Notebook",
                                                            difficulty = "Mixed",
                                                            mode = QuizMode.PRACTICE,
                                                            timePerQuestionSec = 60,
                                                            questions = qs
                                                        )
                                                    )
                                                    navigateTo(AppRoute.QuizEngine)
                                                }
                                            },
                                            onAskAi = { prompt ->
                                                v2ViewModel.queueTutorPrompt(prompt)
                                                navigateTo(AppRoute.AiTutor)
                                            },
                                            onSaveNote = v2ViewModel::saveMistakeNote,
                                            onToggleMastered = v2ViewModel::toggleMistakeMastered,
                                            onAddToRevision = { subj, title -> v2ViewModel.addQuickRevisionTask(subj, title, "mistakes") },
                                            onMarkAttempt = v2ViewModel::markMistakeAttempt
                                        )
                                    }

                                    AppRoute.Flashcards -> {
                                        FlashcardsLibraryScreen(
                                            decks = decks,
                                            mistakes = mistakes,
                                            savedQuestions = savedQuestions,
                                            targetExam = profile.targetExam,
                                            isGenerating = generatingFlashcards,
                                            onBack = ::popBack,
                                            onOpenDeck = { deck -> navigateTo(AppRoute.FlashcardStudy(deck.id)) },
                                            onCreateManualDeck = { title, subj -> v2ViewModel.createDeck(title, subj) },
                                            onGenerateAiDeck = { title, subj, exam, text, count, pdfBytes ->
                                                v2ViewModel.generateAiFlashcardDeck(title, subj, exam, text, count, pdfBytes) { newId ->
                                                    navigateTo(AppRoute.FlashcardStudy(newId))
                                                }
                                            },
                                            onRenameDeck = v2ViewModel::renameDeck,
                                            onDeleteDeck = v2ViewModel::deleteDeck,
                                            onToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    is AppRoute.FlashcardStudy -> {
                                        val deck = decks.firstOrNull { it.id == route.deckId } ?: FlashcardDeck(id = route.deckId, title = "Study Deck")
                                        val cardsState by remember(route.deckId) { v2ViewModel.observeDeckCards(route.deckId) }
                                            .collectAsStateWithLifecycle(initialValue = UiState.Loading)
                                        val cards = (cardsState as? UiState.Success)?.data ?: emptyList()
                                        FlashcardStudyScreen(
                                            deck = deck,
                                            cards = cards,
                                            onBack = ::popBack,
                                            onReviewCard = { card, rating -> v2ViewModel.reviewCard(route.deckId, card, rating) },
                                            onAddManualCard = { f, b, form, type -> v2ViewModel.addManualCard(route.deckId, f, b, form, type) },
                                            onDeleteCard = { cardId -> v2ViewModel.deleteCard(route.deckId, cardId) }
                                        )
                                    }

                                    AppRoute.RevisionPlanner -> {
                                        RevisionPlannerScreen(
                                            targetExam = profile.targetExam,
                                            plan = revisionPlan,
                                            tasks = revisionTasks,
                                            weakTopics = topicPerf,
                                            dueMistakesCount = pendingMistakesCount,
                                            dueFlashcardsCount = dueFlashcardsCount,
                                            onBack = ::popBack,
                                            onSavePlan = { plan ->
                                                v2ViewModel.saveAndGenerateRevisionPlan(plan, topicPerf, pendingMistakesCount, dueFlashcardsCount)
                                            },
                                            onRebalanceMissed = { v2ViewModel.rebalanceMissedTasks(revisionTasks) },
                                            onToggleTaskDone = v2ViewModel::toggleTaskDone,
                                            onRescheduleTask = v2ViewModel::rescheduleTask,
                                            onStartTask = { task ->
                                                when (task.taskType) {
                                                    "mistakes" -> navigateTo(AppRoute.MistakeNotebook)
                                                    "flashcards" -> navigateTo(AppRoute.Flashcards)
                                                    "mock" -> navigateTo(AppRoute.MockTests)
                                                    else -> if (task.chapterId.isNotBlank()) {
                                                        navigateTo(AppRoute.QuizSetup(task.subjectId, task.chapterId))
                                                    } else {
                                                        selectMainTab(MainTab.LEARN)
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    AppRoute.Exams -> {
                                        ExamSelectionScreen(
                                            primaryExam = profile.targetExam,
                                            selectedExams = profile.selectedExams,
                                            onBack = ::popBack,
                                            onSaveExams = { primary, chosenList ->
                                                viewModel.updateProfile(
                                                    mapOf("targetExam" to primary, "selectedExams" to chosenList),
                                                    "Primary exam set to $primary"
                                                )
                                                popBack()
                                            }
                                        )
                                    }

                                    AppRoute.MockTests -> {
                                        MockTestCatalogScreen(
                                            primaryExam = profile.targetExam,
                                            pastAttempts = mockAttempts,
                                            onBack = ::popBack,
                                            onSwitchExam = { navigateTo(AppRoute.Exams) },
                                            onSelectMock = { test ->
                                                val qs = ExamCatalog.buildMockQuestions(test, topicPerf)
                                                v2ViewModel.selectMockTest(test, qs)
                                                navigateTo(AppRoute.MockDetails)
                                            }
                                        )
                                    }

                                    AppRoute.MockDetails -> {
                                        val test = selectedMockTest
                                        if (test == null) {
                                            LaunchedEffect(Unit) { popBack() }
                                        } else {
                                            MockTestDetailsScreen(
                                                test = test,
                                                onBack = ::popBack,
                                                onStart = { navigateTo(AppRoute.MockEngine) }
                                            )
                                        }
                                    }

                                    AppRoute.MockEngine -> {
                                        val test = selectedMockTest
                                        if (test == null || activeMockQuestions.isEmpty()) {
                                            LaunchedEffect(Unit) { popBack() }
                                        } else {
                                            MockTestEngineScreen(
                                                test = test,
                                                questions = activeMockQuestions,
                                                onExit = ::popBack,
                                                onSubmitResult = { result ->
                                                    v2ViewModel.finishMockTest(result) {
                                                        backStack.remove(AppRoute.MockEngine)
                                                        navigateTo(AppRoute.MockResults)
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    AppRoute.MockResults -> {
                                        val res = lastMockResult
                                        if (res == null) {
                                            LaunchedEffect(Unit) { selectMainTab(MainTab.HOME) }
                                        } else {
                                            MockTestResultsScreen(
                                                result = res,
                                                onDone = { selectMainTab(MainTab.HOME) },
                                                onReviewMistakes = { navigateTo(AppRoute.MistakeNotebook) }
                                            )
                                        }
                                    }

                                    AppRoute.Pro -> {
                                        StudyArenaProScreen(
                                            subscription = subscriptionState,
                                            onBack = ::popBack,
                                            onToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    AppRoute.AchievementCards -> {
                                        AchievementCardsScreen(
                                            profile = profile,
                                            onBack = ::popBack,
                                            onToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    AppRoute.NotificationSettings -> {
                                        NotificationSettingsScreen(
                                            prefs = notificationPrefs,
                                            onBack = ::popBack,
                                            onSavePrefs = v2ViewModel::saveNotificationPrefs,
                                            onToast = { viewModel.showMessage(it) }
                                        )
                                    }

                                    AppRoute.AiQuiz -> {
                                        BackHandler { popBack() }
                                        AiQuizGeneratorScreen(
                                            genStatus = aiGenStatus,
                                            aiError = aiError,
                                            savedQuizzes = aiQuizzes,
                                            onDismissError = viewModel::clearAiError,
                                            onGenerate = { pdfBytes, fileName, notesText, subject, chapter, targetExam, count, difficulty, language, timePerQ, pageRange ->
                                                viewModel.generateAiQuiz(
                                                    pdfBytes = pdfBytes,
                                                    fileName = fileName,
                                                    notesText = notesText,
                                                    subject = subject,
                                                    chapter = chapter,
                                                    targetExam = targetExam,
                                                    questionCount = count,
                                                    difficulty = difficulty,
                                                    language = language,
                                                    timePerQuestionSec = timePerQ,
                                                    pageRangeHint = pageRange,
                                                    onGenerated = {
                                                        v2ViewModel.recordAiQuizUsage()
                                                        navigateTo(AppRoute.AiPreview)
                                                    }
                                                )
                                            },
                                            onStartSavedQuiz = { quiz ->
                                                val qs = quiz.toQuizQuestions()
                                                if (qs.isEmpty()) {
                                                    viewModel.showMessage("This quiz has no questions available.")
                                                } else {
                                                    viewModel.startQuiz(
                                                        QuizSessionConfig(
                                                            title = quiz.title,
                                                            subjectId = quiz.subject,
                                                            chapterId = quiz.id,
                                                            chapterTitle = quiz.chapter,
                                                            difficulty = quiz.difficulty,
                                                            mode = QuizMode.PRACTICE,
                                                            timePerQuestionSec = quiz.timePerQuestionSec,
                                                            questions = qs
                                                        )
                                                    )
                                                    navigateTo(AppRoute.QuizEngine)
                                                }
                                            },
                                            onChallengeSavedQuiz = { quiz ->
                                                preselectedBattleQuestions = quiz.toQuizQuestions()
                                                navigateTo(AppRoute.ArenaCreate)
                                            },
                                            onDeleteSavedQuiz = viewModel::deleteAiQuiz
                                        )
                                    }

                                    AppRoute.AiPreview -> {
                                        BackHandler { popBack() }
                                        val payload = aiPreview
                                        if (payload == null) {
                                            LaunchedEffect(Unit) { popBack() }
                                        } else {
                                            AiQuizPreviewScreen(
                                                payload = payload,
                                                meta = aiPreviewMeta,
                                                onBack = ::popBack,
                                                onStartQuiz = { qs ->
                                                    if (qs.isEmpty()) {
                                                        viewModel.showMessage("No questions available to start.")
                                                    } else {
                                                        viewModel.startQuiz(
                                                            QuizSessionConfig(
                                                                title = payload.title,
                                                                subjectId = aiPreviewMeta.subject,
                                                                chapterId = "ai_preview",
                                                                chapterTitle = aiPreviewMeta.chapter,
                                                                difficulty = aiPreviewMeta.difficulty,
                                                                mode = QuizMode.PRACTICE,
                                                                timePerQuestionSec = aiPreviewMeta.timePerQuestionSec,
                                                                questions = qs
                                                            )
                                                        )
                                                        navigateTo(AppRoute.QuizEngine)
                                                    }
                                                },
                                                onSaveQuiz = viewModel::saveCurrentAiQuiz,
                                                onRegenerate = ::popBack,
                                                onChallengeFriend = { qs ->
                                                    preselectedBattleQuestions = qs
                                                    navigateTo(AppRoute.ArenaCreate)
                                                }
                                            )
                                        }
                                    }

                                    AppRoute.Leaderboard -> {
                                        LeaderboardScreen(
                                            currentUserId = uid,
                                            profile = profile,
                                            entries = leaderboard,
                                            onBack = ::popBack,
                                            onOpenSettings = { navigateTo(AppRoute.Settings) }
                                        )
                                    }

                                    AppRoute.Performance -> {
                                        PerformanceScreen(
                                            profile = profile,
                                            attempts = attempts,
                                            topicPerf = topicPerf,
                                            onBack = ::popBack,
                                            onPracticeTopic = { topicName, subjectId ->
                                                val qs = QuestionBank.questionsForSubject(subjectId)
                                                    .filter { it.topic.equals(topicName, ignoreCase = true) }
                                                    .ifEmpty { QuestionBank.questionsForSubject(subjectId).take(5) }
                                                viewModel.startQuiz(
                                                    QuizSessionConfig(
                                                        title = "Revise: $topicName",
                                                        subjectId = subjectId,
                                                        chapterId = "weak_topic",
                                                        chapterTitle = topicName,
                                                        difficulty = "Mixed",
                                                        mode = QuizMode.PRACTICE,
                                                        timePerQuestionSec = 60,
                                                        questions = qs
                                                    )
                                                )
                                                navigateTo(AppRoute.QuizEngine)
                                            },
                                            aiInsights = aiInsights,
                                            aiInsightsLoading = insightsLoading,
                                            aiInsightsError = insightsError,
                                            onRefreshAiInsights = {
                                                v2ViewModel.refreshAiInsights(
                                                    targetExam = profile.targetExam,
                                                    overallAcc = profile.accuracyPct,
                                                    totalAttempted = attempts.sumOf { it.attemptedCount },
                                                    topics = topicPerf,
                                                    pendingMistakes = pendingMistakesCount
                                                )
                                            }
                                        )
                                    }

                                    AppRoute.SavedQuestions -> {
                                        SavedQuestionsScreen(
                                            savedQuestions = savedQuestions,
                                            onBack = ::popBack,
                                            onRemoveBookmark = { q -> viewModel.toggleBookmark(q, true) },
                                            onPracticeSaved = { qs ->
                                                if (qs.isEmpty()) {
                                                    viewModel.showMessage("No saved questions to practice.")
                                                } else {
                                                    viewModel.startQuiz(
                                                        QuizSessionConfig(
                                                            title = "Saved Revision",
                                                            subjectId = qs.firstOrNull()?.subjectId ?: "Physics",
                                                            chapterId = "saved_questions",
                                                            chapterTitle = "Bookmarked Questions",
                                                            difficulty = "Mixed",
                                                            mode = QuizMode.PRACTICE,
                                                            timePerQuestionSec = 60,
                                                            questions = qs
                                                        )
                                                    )
                                                    navigateTo(AppRoute.QuizEngine)
                                                }
                                            }
                                        )
                                    }

                                    AppRoute.Profile -> {
                                        ProfileScreen(
                                            profile = profile,
                                            onUpdateProfile = viewModel::updateProfile,
                                            onOpenSavedQuestions = { navigateTo(AppRoute.SavedQuestions) },
                                            onOpenPerformance = { navigateTo(AppRoute.Performance) },
                                            onOpenLeaderboard = { navigateTo(AppRoute.Leaderboard) },
                                            onOpenSettings = { navigateTo(AppRoute.Settings) },
                                            onLogout = { signOutUser(context, scope) },
                                            isPro = isPro,
                                            onOpenExams = { navigateTo(AppRoute.Exams) },
                                            onOpenShareCards = { navigateTo(AppRoute.AchievementCards) },
                                            onOpenNotifications = { navigateTo(AppRoute.NotificationSettings) },
                                            onOpenPro = { navigateTo(AppRoute.Pro) }
                                        )
                                    }

                                    AppRoute.Settings -> {
                                        SettingsScreen(
                                            profile = profile,
                                            onBack = ::popBack,
                                            onUpdateProfile = viewModel::updateProfile,
                                            onSubmitReport = viewModel::submitReport,
                                            onDeleteAllAiQuizzes = viewModel::deleteAllAiQuizzes,
                                            onDeleteAccountData = {
                                                viewModel.deleteAccountData {
                                                    signOutUser(context, scope)
                                                }
                                            },
                                            onLogout = { signOutUser(context, scope) },
                                            onOpenAdminPanel = onOpenAdminPanel
                                        )
                                    }
                                }
                            }

                            if (showFloatingBottom) {
                                FloatingBottomNavBar(
                                    currentRoute = currentRoute.tabKey,
                                    onSelectTab = ::selectMainTab,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
