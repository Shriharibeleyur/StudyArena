package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminPdfImportRepository
import com.example.data.AdminRepository
import com.example.model.AdminRoute
import com.example.ui.admin.pdf.AdminPdfHistoryScreen
import com.example.ui.admin.pdf.AdminPdfReviewScreen
import com.example.ui.admin.pdf.AdminPdfUploadScreen
import com.example.ui.admin.screens.AdminAccessDeniedScreen
import com.example.ui.admin.screens.AdminActivityLogsScreen
import com.example.ui.admin.screens.AdminAdministratorsScreen
import com.example.ui.admin.screens.AdminAiGeneratorScreen
import com.example.ui.admin.screens.AdminAiManagementScreen
import com.example.ui.admin.screens.AdminAnalyticsScreen
import com.example.ui.admin.screens.AdminBattlesScreen
import com.example.ui.admin.screens.AdminChaptersScreen
import com.example.ui.admin.screens.AdminCreateMockTestScreen
import com.example.ui.admin.screens.AdminCreateQuestionScreen
import com.example.ui.admin.screens.AdminDashboardScreen
import com.example.ui.admin.screens.AdminExamsScreen
import com.example.ui.admin.screens.AdminFeatureControlsScreen
import com.example.ui.admin.screens.AdminImportQuestionsScreen
import com.example.ui.admin.screens.AdminLoginScreen
import com.example.ui.admin.screens.AdminMockTestsScreen
import com.example.ui.admin.screens.AdminNotificationsScreen
import com.example.ui.admin.screens.AdminQuestionBankScreen
import com.example.ui.admin.screens.AdminReportsScreen
import com.example.ui.admin.screens.AdminRevenueScreen
import com.example.ui.admin.screens.AdminSettingsScreen
import com.example.ui.admin.screens.AdminSubjectsScreen
import com.example.ui.admin.screens.AdminSubscriptionsScreen
import com.example.ui.admin.screens.AdminUserDetailScreen
import com.example.ui.admin.screens.AdminUsersScreen
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.signOutUser
import com.example.ui.theme.BgMain
import com.example.ui.theme.StudyArenaTheme
import com.example.ui.viewmodel.AdminPdfImportViewModel
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun StudyArenaAdminHost(
    initialRoute: AdminRoute = AdminRoute.Login,
    onExitToStudentApp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val adminRepo = remember(context) { AdminRepository(context.applicationContext) }
    val vm: AdminViewModel = viewModel(
        key = "studyarena_admin",
        factory = viewModelFactory {
            initializer { AdminViewModel(adminRepo) }
        }
    )
    val pdfVm: AdminPdfImportViewModel = viewModel(
        key = "studyarena_admin_pdf",
        factory = viewModelFactory {
            initializer {
                AdminPdfImportViewModel(AdminPdfImportRepository(context.applicationContext, adminRepo))
            }
        }
    )

    val session by vm.session.collectAsStateWithLifecycle()
    val verifying by vm.verifying.collectAsStateWithLifecycle()
    val authError by vm.authError.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val timeRange by vm.timeRange.collectAsStateWithLifecycle()
    val globalQuery by vm.globalQuery.collectAsStateWithLifecycle()

    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val students by vm.students.collectAsStateWithLifecycle()
    val questions by vm.questions.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val mockTests by vm.mockTests.collectAsStateWithLifecycle()
    val battles by vm.battles.collectAsStateWithLifecycle()
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val aiMetrics by vm.aiMetrics.collectAsStateWithLifecycle()
    val featureFlags by vm.featureFlags.collectAsStateWithLifecycle()
    val campaigns by vm.campaigns.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val admins by vm.admins.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val bulkPreview by vm.bulkImportPreview.collectAsStateWithLifecycle()
    val aiDrafts by vm.aiDrafts.collectAsStateWithLifecycle()
    val aiGenerating by vm.aiGenerating.collectAsStateWithLifecycle()
    val aiGenError by vm.aiGenError.collectAsStateWithLifecycle()

    val pdfConfig by pdfVm.config.collectAsStateWithLifecycle()
    val pdfQuestionDoc by pdfVm.questionPdf.collectAsStateWithLifecycle()
    val pdfAnswerKeyDoc by pdfVm.answerKeyPdf.collectAsStateWithLifecycle()
    val pdfFileError by pdfVm.fileError.collectAsStateWithLifecycle()
    val pdfKeyError by pdfVm.answerKeyError.collectAsStateWithLifecycle()
    val pdfValidating by pdfVm.validatingFile.collectAsStateWithLifecycle()
    val pdfProgress by pdfVm.progress.collectAsStateWithLifecycle()
    val pdfImports by pdfVm.imports.collectAsStateWithLifecycle()
    val pdfExtracted by pdfVm.extractedQuestions.collectAsStateWithLifecycle()
    val pdfSelectedIds by pdfVm.selectedIds.collectAsStateWithLifecycle()
    val pdfWorking by pdfVm.isWorking.collectAsStateWithLifecycle()
    val pdfMessage by pdfVm.message.collectAsStateWithLifecycle()

    val backStack = remember {
        mutableStateListOf<AdminRoute>(
            if (initialRoute == AdminRoute.Root || initialRoute == AdminRoute.Login) AdminRoute.Dashboard else initialRoute
        )
    }

    val currentUser = Firebase.auth.currentUser
    val activeSession = session?.takeIf { !it.isExpired && it.role.isAuthorized }

    LaunchedEffect(Unit) {
        if (currentUser != null && activeSession == null) {
            vm.verifySession(forceRefresh = true)
        }
    }

    LaunchedEffect(toast) {
        val msg = toast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    LaunchedEffect(pdfMessage) {
        val msg = pdfMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        pdfVm.clearMessage()
    }

    LaunchedEffect(activeSession?.uid, activeSession?.role) {
        val s = activeSession ?: return@LaunchedEffect
        if (s.role.canManageContent) {
            pdfVm.startObservingImports(s.role)
        }
    }

    fun navigate(route: AdminRoute) {
        val role = activeSession?.role ?: return
        if (!role.canAccess(route)) {
            vm.showToast("Your role (${role.label}) is not authorized for ${route.title}.")
            return
        }
        if (route == AdminRoute.Root) {
            backStack.clear()
            backStack.add(AdminRoute.Dashboard)
        } else if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            onExitToStudentApp()
        }
    }

    BackHandler { popBack() }

    StudyArenaTheme(darkTheme = true) {
        Scaffold(
            containerColor = BgMain,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgMain)) {
                if (activeSession == null) {
                    val masked = currentUser?.email?.let { AuthValidation.maskEmail(it) }.orEmpty()
                    val isExplicitlyDenied = currentUser != null && !verifying &&
                        (initialRoute == AdminRoute.AccessDenied || (session != null && session?.role?.isAuthorized == false))

                    if (isExplicitlyDenied) {
                        AdminAccessDeniedScreen(
                            currentEmailMasked = masked,
                            reasonMessage = authError,
                            isRechecking = verifying,
                            onRecheckPermissions = { vm.verifySession(forceRefresh = true) },
                            onTryAnotherAccount = {
                                vm.clearSession()
                                signOutUser(context, scope) { /* stays on /admin/login */ }
                            },
                            onReturnToStudyArena = onExitToStudentApp
                        )
                    } else {
                        AdminLoginScreen(
                            isSignedIn = currentUser != null,
                            isVerifying = verifying,
                            errorMessage = authError,
                            currentEmailMasked = masked,
                            onVerifyExisting = { vm.verifySession(forceRefresh = true) },
                            onEmailSignedIn = { vm.verifySession(forceRefresh = true) },
                            onGoogleSignedIn = { vm.verifySession(forceRefresh = true) },
                            onBackToStudentApp = onExitToStudentApp
                        )
                    }
                } else {
                    val role = activeSession.role
                    val currentRoute = backStack.lastOrNull()
                        ?.takeIf { role.canAccess(it) } ?: AdminRoute.Dashboard

                    AdminShell(
                        currentRoute = currentRoute,
                        adminName = activeSession.displayName,
                        adminRole = role,
                        timeRange = timeRange,
                        globalQuery = globalQuery,
                        pendingReportsCount = reports.count { it.status == "OPEN" || it.status == "UNDER_REVIEW" },
                        onSelectRoute = ::navigate,
                        onTimeRangeChange = vm::setTimeRange,
                        onGlobalQueryChange = vm::setGlobalQuery,
                        onRefresh = vm::refreshAll,
                        onViewStudentApp = onExitToStudentApp,
                        onLogout = {
                            vm.clearSession()
                            signOutUser(context, scope) { onExitToStudentApp() }
                        }
                    ) {
                        when (currentRoute) {
                            AdminRoute.Root, AdminRoute.Dashboard -> AdminDashboardScreen(
                                role = role,
                                analytics = analytics,
                                students = students,
                                questions = questions,
                                mockTests = mockTests,
                                battles = battles,
                                reports = reports,
                                logs = logs,
                                flags = featureFlags,
                                onNavigate = ::navigate,
                                onSwitchToStudentView = onExitToStudentApp
                            )
                            AdminRoute.Login, AdminRoute.AccessDenied -> AdminDashboardScreen(
                                role = role,
                                analytics = analytics,
                                students = students,
                                questions = questions,
                                mockTests = mockTests,
                                battles = battles,
                                reports = reports,
                                logs = logs,
                                flags = featureFlags,
                                onNavigate = ::navigate,
                                onSwitchToStudentView = onExitToStudentApp
                            )
                            AdminRoute.Analytics -> AdminAnalyticsScreen(analytics, students, questions, mockTests, ::navigate)
                            AdminRoute.Users -> AdminUsersScreen(
                                role = role,
                                students = students,
                                globalQuery = globalQuery,
                                onOpenUser = { uid -> navigate(AdminRoute.UserDetail(uid)) },
                                onSuspendUser = vm::suspendStudent
                            )
                            is AdminRoute.UserDetail -> AdminUserDetailScreen(
                                role = role,
                                student = students.firstOrNull { it.userId == currentRoute.userId || it.id == currentRoute.userId },
                                userId = currentRoute.userId,
                                onBack = ::popBack,
                                onSuspend = { suspend, reason -> vm.suspendStudent(currentRoute.userId, suspend, reason) },
                                onModerateUsername = { name, reason -> vm.moderateStudentUsername(currentRoute.userId, name, reason) },
                                onSendNotification = { t, b -> vm.sendUserNotification(currentRoute.userId, t, b) }
                            )
                            AdminRoute.QuestionBank -> AdminQuestionBankScreen(
                                role = role,
                                questions = questions,
                                globalQuery = globalQuery,
                                initialStatusFilter = "ALL",
                                onNavigate = ::navigate,
                                onUpdateQuestion = { rec -> vm.saveQuestion(rec) }
                            )
                            AdminRoute.PendingReview -> AdminQuestionBankScreen(
                                role = role,
                                questions = questions,
                                globalQuery = globalQuery,
                                initialStatusFilter = "PENDING",
                                onNavigate = ::navigate,
                                onUpdateQuestion = { rec -> vm.saveQuestion(rec) }
                            )
                            AdminRoute.PublishedQuestions -> AdminQuestionBankScreen(
                                role = role,
                                questions = questions,
                                globalQuery = globalQuery,
                                initialStatusFilter = "PUBLISHED",
                                onNavigate = ::navigate,
                                onUpdateQuestion = { rec -> vm.saveQuestion(rec) }
                            )
                            AdminRoute.CreateQuestion -> AdminCreateQuestionScreen(
                                adminUid = activeSession.uid,
                                onBack = ::popBack,
                                onSave = { rec, _ -> vm.saveQuestion(rec) { popBack() } }
                            )
                            is AdminRoute.EditQuestion -> AdminCreateQuestionScreen(
                                adminUid = activeSession.uid,
                                existingQuestion = questions.firstOrNull { it.id == currentRoute.questionId },
                                onBack = ::popBack,
                                onSave = { rec, _ -> vm.saveQuestion(rec) { popBack() } }
                            )
                            AdminRoute.ImportQuestions -> AdminImportQuestionsScreen(
                                preview = bulkPreview,
                                onBack = ::popBack,
                                onParseContent = vm::parseBulkImport,
                                onConfirmImport = vm::confirmBulkImport,
                                onClearPreview = vm::clearBulkImport
                            )
                            AdminRoute.UploadPdf -> AdminPdfUploadScreen(
                                config = pdfConfig,
                                questionPdf = pdfQuestionDoc,
                                answerKeyPdf = pdfAnswerKeyDoc,
                                fileError = pdfFileError,
                                answerKeyError = pdfKeyError,
                                validatingFile = pdfValidating,
                                progress = pdfProgress,
                                onConfigChange = pdfVm::updateConfig,
                                onSelectQuestionPdf = { uri -> pdfVm.selectQuestionPdf(context, uri) },
                                onSelectAnswerKeyPdf = { uri -> pdfVm.selectAnswerKeyPdf(context, uri) },
                                onRemoveQuestionPdf = pdfVm::removeQuestionPdf,
                                onRemoveAnswerKeyPdf = pdfVm::removeAnswerKeyPdf,
                                onStartProcessing = {
                                    pdfVm.startProcessing(
                                        adminUid = activeSession.uid,
                                        role = role,
                                        existingBankQuestions = questions,
                                        onOpenReview = { id -> navigate(AdminRoute.ReviewImport(id)) }
                                    )
                                },
                                onCancelProcessing = pdfVm::cancelProcessing,
                                onOpenReview = { id -> navigate(AdminRoute.ReviewImport(id)) },
                                onOpenHistory = { navigate(AdminRoute.ImportHistory) },
                                onBack = { navigate(AdminRoute.QuestionBank) }
                            )
                            AdminRoute.ImportHistory -> AdminPdfHistoryScreen(
                                imports = pdfImports,
                                onUploadNew = { navigate(AdminRoute.UploadPdf) },
                                onContinueReview = { id -> navigate(AdminRoute.ReviewImport(id)) },
                                onRetryFailed = { job ->
                                    pdfVm.retryFailedPages(
                                        importJob = job,
                                        role = role,
                                        adminUid = activeSession.uid,
                                        existingBankQuestions = questions,
                                        onOpenReview = { id -> navigate(AdminRoute.ReviewImport(id)) }
                                    )
                                    navigate(AdminRoute.UploadPdf)
                                },
                                onResumeImport = { job ->
                                    pdfVm.resumeImport(
                                        importJob = job,
                                        role = role,
                                        adminUid = activeSession.uid,
                                        existingBankQuestions = questions,
                                        onOpenReview = { id -> navigate(AdminRoute.ReviewImport(id)) }
                                    )
                                    navigate(AdminRoute.UploadPdf)
                                },
                                onArchive = { job, arch -> pdfVm.archiveImport(role, job.id, arch) },
                                onRemoveTempPdf = { job -> pdfVm.removeTempSourcePdf(role, job) }
                            )
                            is AdminRoute.ReviewImport -> {
                                LaunchedEffect(currentRoute.importId, role) {
                                    pdfVm.loadImportForReview(currentRoute.importId, role)
                                }
                                AdminPdfReviewScreen(
                                    importJob = pdfImports.firstOrNull { it.id == currentRoute.importId },
                                    questions = pdfExtracted,
                                    selectedIds = pdfSelectedIds,
                                    isWorking = pdfWorking,
                                    onBack = { navigate(AdminRoute.ImportHistory) },
                                    onToggleSelect = pdfVm::toggleSelect,
                                    onSelectAll = pdfVm::selectAll,
                                    onClearSelection = pdfVm::clearSelection,
                                    onSaveQuestion = { q -> pdfVm.saveEditedQuestion(role, q) },
                                    onApprove = { q -> pdfVm.approveQuestion(role, q) },
                                    onReject = { q -> pdfVm.rejectQuestion(role, q) },
                                    onDelete = { id -> pdfVm.deleteQuestion(role, id) },
                                    onRegenerateExplanation = { q, cb -> pdfVm.regenerateExplanation(role, q, cb) },
                                    onSuggestAnswer = { q, cb -> pdfVm.suggestAnswer(role, q, cb) },
                                    onCropDiagram = { q, path, pg, l, t, r, b, cb ->
                                        pdfVm.cropAndAttachDiagram(context, role, q, path, pg, l, t, r, b, cb)
                                    },
                                    onReplaceDiagram = { q, uri, cb ->
                                        pdfVm.replaceDiagramFromUri(context, role, q, uri, cb)
                                    },
                                    onBulkUpdate = { targets, sub, chap, diff, rev, prem, ex, mrks ->
                                        pdfVm.applyBulkUpdate(role, targets, sub, chap, diff, rev, prem, ex, mrks)
                                    },
                                    onPublishSelected = { selected, target, title, dur, instr ->
                                        pdfVm.publishSelected(
                                            role = role,
                                            importId = currentRoute.importId,
                                            selected = selected,
                                            target = target,
                                            mockTitle = title,
                                            mockDurationMinutes = dur,
                                            mockInstructions = instr,
                                            onPublished = { vm.refreshAll() }
                                        )
                                    }
                                )
                            }
                            AdminRoute.AiGenerator -> AdminAiGeneratorScreen(
                                role = role,
                                drafts = aiDrafts,
                                isGenerating = aiGenerating,
                                errorMessage = aiGenError,
                                onGenerate = vm::generateAiQuestions,
                                onApproveDraft = vm::approveAiDraft,
                                onRejectDraft = vm::removeAiDraft,
                                onApproveAll = vm::approveAllAiDrafts
                            )
                            AdminRoute.Exams -> AdminExamsScreen(role, exams, questions, vm::saveExam)
                            AdminRoute.Subjects -> AdminSubjectsScreen(role, exams, questions, vm::saveExam)
                            AdminRoute.Chapters -> AdminChaptersScreen(role, exams, questions, vm::saveExam)
                            AdminRoute.MockTests -> AdminMockTestsScreen(role, mockTests, ::navigate) { vm.saveMockTest(it) }
                            AdminRoute.CreateMockTest -> AdminCreateMockTestScreen(questions, ::popBack) { test ->
                                vm.saveMockTest(test) { popBack() }
                            }
                            AdminRoute.Battles -> AdminBattlesScreen(role, battles, vm::closeBattle)
                            AdminRoute.Subscriptions -> AdminSubscriptionsScreen(role, plans, subscriptions, vm::savePlan, vm::grantCompPro)
                            AdminRoute.Revenue -> AdminRevenueScreen(analytics, payments)
                            AdminRoute.AiManagement -> AdminAiManagementScreen(role, aiMetrics, vm::saveAiMetricConfig)
                            AdminRoute.Notifications -> AdminNotificationsScreen(role, campaigns, vm::saveCampaign)
                            AdminRoute.Reports -> AdminReportsScreen(role, reports, vm::updateReport)
                            AdminRoute.FeatureControls -> AdminFeatureControlsScreen(role, featureFlags, vm::toggleFeatureFlag, vm::rollbackFeatureFlag)
                            AdminRoute.Administrators -> AdminAdministratorsScreen(admins)
                            AdminRoute.ActivityLogs -> AdminActivityLogsScreen(logs)
                            AdminRoute.Settings -> AdminSettingsScreen(role, settings, vm::saveSettings)
                        }
                    }
                }
            }
        }
    }
}
