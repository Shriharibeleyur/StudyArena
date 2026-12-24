package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAiQuestionService
import com.example.data.AdminRepository
import com.example.data.AdminSessionInfo
import com.example.model.AdminActivityLog
import com.example.model.AdminProfile
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AdminTimeRange
import com.example.model.AiUsageMetricRecord
import com.example.model.BattleRoom
import com.example.model.BulkImportResult
import com.example.model.ContentReportRecord
import com.example.model.DefaultFeatureCatalog
import com.example.model.ExamConfiguration
import com.example.model.FeatureFlagConfig
import com.example.model.MockTestConfiguration
import com.example.model.NotificationCampaign
import com.example.model.PaymentRecord
import com.example.model.PlatformAnalyticsDoc
import com.example.model.QuestionImportRecord
import com.example.model.StudentAdminSummary
import com.example.model.SubscriptionPlanConfig
import com.example.model.SubscriptionRecord
import com.example.model.SupportTicketRecord
import com.example.model.SystemSettingsDoc
import com.example.util.BulkQuestionParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repo: AdminRepository,
    private val aiService: AdminAiQuestionService = AdminAiQuestionService()
) : ViewModel() {

    private val _session = MutableStateFlow<AdminSessionInfo?>(null)
    val session: StateFlow<AdminSessionInfo?> = _session.asStateFlow()

    private val _verifying = MutableStateFlow(false)
    val verifying: StateFlow<Boolean> = _verifying.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _timeRange = MutableStateFlow(AdminTimeRange.DAYS_30)
    val timeRange: StateFlow<AdminTimeRange> = _timeRange.asStateFlow()

    private val _globalQuery = MutableStateFlow("")
    val globalQuery: StateFlow<String> = _globalQuery.asStateFlow()

    private val _analytics = MutableStateFlow<PlatformAnalyticsDoc?>(null)
    val analytics: StateFlow<PlatformAnalyticsDoc?> = _analytics.asStateFlow()

    private val _students = MutableStateFlow<List<StudentAdminSummary>>(emptyList())
    val students: StateFlow<List<StudentAdminSummary>> = _students.asStateFlow()

    private val _questions = MutableStateFlow<List<AdminQuestionRecord>>(emptyList())
    val questions: StateFlow<List<AdminQuestionRecord>> = _questions.asStateFlow()

    private val _imports = MutableStateFlow<List<QuestionImportRecord>>(emptyList())
    val imports: StateFlow<List<QuestionImportRecord>> = _imports.asStateFlow()

    private val _exams = MutableStateFlow<List<ExamConfiguration>>(emptyList())
    val exams: StateFlow<List<ExamConfiguration>> = _exams.asStateFlow()

    private val _mockTests = MutableStateFlow<List<MockTestConfiguration>>(emptyList())
    val mockTests: StateFlow<List<MockTestConfiguration>> = _mockTests.asStateFlow()

    private val _battles = MutableStateFlow<List<BattleRoom>>(emptyList())
    val battles: StateFlow<List<BattleRoom>> = _battles.asStateFlow()

    private val _subscriptions = MutableStateFlow<List<SubscriptionRecord>>(emptyList())
    val subscriptions: StateFlow<List<SubscriptionRecord>> = _subscriptions.asStateFlow()

    private val _plans = MutableStateFlow<List<SubscriptionPlanConfig>>(DefaultFeatureCatalog.defaultPlans)
    val plans: StateFlow<List<SubscriptionPlanConfig>> = _plans.asStateFlow()

    private val _payments = MutableStateFlow<List<PaymentRecord>>(emptyList())
    val payments: StateFlow<List<PaymentRecord>> = _payments.asStateFlow()

    private val _aiMetrics = MutableStateFlow<List<AiUsageMetricRecord>>(emptyList())
    val aiMetrics: StateFlow<List<AiUsageMetricRecord>> = _aiMetrics.asStateFlow()

    private val _featureFlags = MutableStateFlow<List<FeatureFlagConfig>>(DefaultFeatureCatalog.allFlags)
    val featureFlags: StateFlow<List<FeatureFlagConfig>> = _featureFlags.asStateFlow()

    private val _campaigns = MutableStateFlow<List<NotificationCampaign>>(emptyList())
    val campaigns: StateFlow<List<NotificationCampaign>> = _campaigns.asStateFlow()

    private val _reports = MutableStateFlow<List<ContentReportRecord>>(emptyList())
    val reports: StateFlow<List<ContentReportRecord>> = _reports.asStateFlow()

    private val _tickets = MutableStateFlow<List<SupportTicketRecord>>(emptyList())
    val tickets: StateFlow<List<SupportTicketRecord>> = _tickets.asStateFlow()

    private val _admins = MutableStateFlow<List<AdminProfile>>(emptyList())
    val admins: StateFlow<List<AdminProfile>> = _admins.asStateFlow()

    private val _logs = MutableStateFlow<List<AdminActivityLog>>(emptyList())
    val logs: StateFlow<List<AdminActivityLog>> = _logs.asStateFlow()

    private val _settings = MutableStateFlow(SystemSettingsDoc())
    val settings: StateFlow<SystemSettingsDoc> = _settings.asStateFlow()

    private val _bulkImportPreview = MutableStateFlow<BulkImportResult?>(null)
    val bulkImportPreview: StateFlow<BulkImportResult?> = _bulkImportPreview.asStateFlow()

    private val _aiDrafts = MutableStateFlow<List<AdminQuestionRecord>>(emptyList())
    val aiDrafts: StateFlow<List<AdminQuestionRecord>> = _aiDrafts.asStateFlow()

    private val _aiGenerating = MutableStateFlow(false)
    val aiGenerating: StateFlow<Boolean> = _aiGenerating.asStateFlow()

    private val _aiGenError = MutableStateFlow<String?>(null)
    val aiGenError: StateFlow<String?> = _aiGenError.asStateFlow()

    private var listenersStarted = false

    val currentRole: AdminRole
        get() = _session.value?.role ?: AdminRole.NONE

    fun showToast(message: String) {
        _toast.value = message
    }

    fun clearToast() {
        _toast.value = null
    }

    fun setTimeRange(range: AdminTimeRange) {
        _timeRange.value = range
    }

    fun setGlobalQuery(q: String) {
        _globalQuery.value = q
    }

    fun verifySession(forceRefresh: Boolean = true, onVerified: ((AdminRole) -> Unit)? = null) {
        viewModelScope.launch {
            _verifying.value = true
            _authError.value = null
            val res = repo.verifyAdminSession(forceRefresh)
            _verifying.value = false
            res.onSuccess { info ->
                _session.value = info
                if (info.role.isAuthorized) {
                    startAdminObservers(info.role)
                    onVerified?.invoke(info.role)
                } else {
                    _authError.value = "This account does not hold an authorized StudyArena Admin role claim (admin: true, role: super_admin). Contact your Super Admin to run server-side provisioning."
                }
            }.onFailure { err ->
                _session.value = null
                _authError.value = err.localizedMessage ?: "Failed to verify administrator session."
            }
        }
    }

    fun checkSessionExpiry(): Boolean {
        val s = _session.value ?: return true
        if (s.isExpired) {
            _session.value = null
            _authError.value = "Your administrator session has expired. Please re-authenticate."
            return true
        }
        return false
    }

    fun clearSession() {
        _session.value = null
        _authError.value = null
        listenersStarted = false
    }

    fun refreshAll() {
        val role = currentRole
        if (!role.isAuthorized) return
        listenersStarted = false
        startAdminObservers(role)
        showToast("Dashboard data refreshed.")
    }

    private fun startAdminObservers(role: AdminRole) {
        if (listenersStarted || !role.isAuthorized) return
        listenersStarted = true

        viewModelScope.launch {
            repo.observeAnalyticsSummary().catch {}.collect { _analytics.value = it }
        }
        viewModelScope.launch {
            repo.observeStudents().catch {}.collect { _students.value = it }
        }
        viewModelScope.launch {
            repo.observeQuestions().catch {}.collect { _questions.value = it }
        }
        viewModelScope.launch {
            repo.observeExams().catch {}.collect { _exams.value = it }
        }
        viewModelScope.launch {
            repo.observeMockTests().catch {}.collect { _mockTests.value = it }
        }
        viewModelScope.launch {
            repo.observeBattleRooms().catch {}.collect { _battles.value = it }
        }
        viewModelScope.launch {
            repo.observeSubscriptionPlans().catch {}.collect { _plans.value = it }
        }
        viewModelScope.launch {
            repo.observeFeatureFlags().catch {}.collect { map ->
                _featureFlags.value = DefaultFeatureCatalog.allFlags.map { def ->
                    map[def.featureKey] ?: def
                }
            }
        }
        viewModelScope.launch {
            repo.observeSystemSettings().catch {}.collect { _settings.value = it }
        }
        viewModelScope.launch {
            repo.observeAdminProfiles().catch {}.collect { _admins.value = it }
        }
        if (role.canManageContent) {
            viewModelScope.launch {
                repo.observeImports().catch {}.collect { _imports.value = it }
            }
        }
        if (role.canModerate || role.canManageContent) {
            viewModelScope.launch {
                repo.observeReports().catch {}.collect { _reports.value = it }
            }
            viewModelScope.launch {
                repo.observeSupportTickets().catch {}.collect { _tickets.value = it }
            }
        }
        if (role.canViewRevenue || role.canModerate) {
            viewModelScope.launch {
                repo.observeCampaigns().catch {}.collect { _campaigns.value = it }
            }
        }
        if (role.canViewRevenue) {
            viewModelScope.launch {
                repo.observeSubscriptions().catch {}.collect { _subscriptions.value = it }
            }
            viewModelScope.launch {
                repo.observePayments().catch {}.collect { _payments.value = it }
            }
            viewModelScope.launch {
                repo.observeAiUsageMetrics().catch {}.collect { _aiMetrics.value = it }
            }
            viewModelScope.launch {
                repo.observeActivityLogs().catch {}.collect { _logs.value = it }
            }
        }
    }

    // ---------------- ACTIONS ----------------

    fun suspendStudent(uid: String, suspend: Boolean, reason: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.setStudentSuspension(currentRole, uid, suspend, reason)
                .onSuccess { showToast(if (suspend) "Account suspended and logged." else "Account restored and logged.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update account.") }
        }
    }

    fun moderateStudentUsername(uid: String, username: String, reason: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.moderateUsername(currentRole, uid, username, reason)
                .onSuccess { showToast("Username updated and logged.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update username.") }
        }
    }

    fun sendUserNotification(uid: String, title: String, body: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.sendAccountNotification(currentRole, uid, title, body)
                .onSuccess { showToast("Notification queued for student.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to send notification.") }
        }
    }

    fun saveQuestion(record: AdminQuestionRecord, onDone: (String) -> Unit = {}) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveQuestion(currentRole, record)
                .onSuccess { id ->
                    showToast("Question saved (${record.publicationStatus}).")
                    onDone(id)
                }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save question.") }
        }
    }

    fun parseBulkImport(fileName: String, content: String) {
        val uid = _session.value?.uid.orEmpty()
        try {
            val result = BulkQuestionParser.parse(fileName, content, _questions.value, uid)
            _bulkImportPreview.value = result
            showToast("Parsed ${result.rows.size} rows (${result.validRows.size} valid, ${result.duplicateRows.size} duplicates).")
        } catch (e: Exception) {
            showToast("Failed to parse file: ${e.localizedMessage}")
        }
    }

    fun clearBulkImport() {
        _bulkImportPreview.value = null
    }

    fun confirmBulkImport() {
        val preview = _bulkImportPreview.value ?: return
        if (preview.validRows.isEmpty()) {
            showToast("No valid non-duplicate rows to import.")
            return
        }
        viewModelScope.launch {
            repo.saveBulkDraftQuestions(
                role = currentRole,
                fileName = preview.fileName,
                format = preview.format,
                totalRows = preview.rows.size,
                duplicateRows = preview.duplicateRows.size,
                invalidRows = preview.invalidRows.size,
                validRecords = preview.validRows.map { it.record }
            ).onSuccess { count ->
                _bulkImportPreview.value = null
                showToast("Saved $count draft questions pending review.")
            }.onFailure {
                showToast(it.localizedMessage ?: "Bulk import failed.")
            }
        }
    }

    fun generateAiQuestions(
        exam: String,
        classLevel: String,
        subject: String,
        chapter: String,
        topic: String,
        pageRangeHint: String,
        count: Int,
        difficulty: String,
        questionType: String,
        language: String,
        includeExplanations: Boolean,
        includeFormulas: Boolean,
        sourceText: String,
        pdfBytes: ByteArray?
    ) {
        if (checkSessionExpiry()) return
        val uid = _session.value?.uid.orEmpty()
        viewModelScope.launch {
            _aiGenerating.value = true
            _aiGenError.value = null
            try {
                aiService.generateDraftQuestions(
                    exam, classLevel, subject, chapter, topic, pageRangeHint,
                    count, difficulty, questionType, language, includeExplanations,
                    includeFormulas, sourceText, pdfBytes, uid
                ).onSuccess { generated ->
                    _aiDrafts.value = generated
                    repo.logAudit(
                        currentRole,
                        "ADMIN_AI_GENERATE_QUESTIONS",
                        "ai_generator",
                        "$exam/$subject",
                        changesSummary = "generated=${generated.size} (pending review)"
                    )
                    showToast("Generated ${generated.size} questions pending review.")
                }.onFailure { err ->
                    _aiGenError.value = err.localizedMessage ?: "AI generation failed."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _aiGenerating.value = false
            }
        }
    }

    fun updateAiDraft(index: Int, updated: AdminQuestionRecord) {
        val list = _aiDrafts.value.toMutableList()
        if (index in list.indices) {
            list[index] = updated
            _aiDrafts.value = list
        }
    }

    fun removeAiDraft(index: Int) {
        val list = _aiDrafts.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _aiDrafts.value = list
        }
    }

    fun approveAiDraft(index: Int) {
        val draft = _aiDrafts.value.getOrNull(index) ?: return
        saveQuestion(draft.copy(reviewStatus = "APPROVED", publicationStatus = "DRAFT", publishedFlag = false)) {
            removeAiDraft(index)
        }
    }

    fun approveAllAiDrafts() {
        val drafts = _aiDrafts.value
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            drafts.forEach { d ->
                if (repo.saveQuestion(currentRole, d.copy(reviewStatus = "APPROVED", publicationStatus = "DRAFT")).isSuccess) {
                    count++
                }
            }
            _aiDrafts.value = emptyList()
            showToast("Approved $count AI questions as review-cleared drafts.")
        }
    }

    fun saveExam(exam: ExamConfiguration) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveExamConfig(currentRole, exam)
                .onSuccess { showToast("Exam syllabus saved.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save exam.") }
        }
    }

    fun saveMockTest(test: MockTestConfiguration, onDone: () -> Unit = {}) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveMockTest(currentRole, test)
                .onSuccess {
                    showToast("Mock test saved (${test.status}).")
                    onDone()
                }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save mock test.") }
        }
    }

    fun closeBattle(roomId: String, reason: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.closeBattleRoom(currentRole, roomId, reason)
                .onSuccess { showToast("Battle room closed and logged.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to close battle room.") }
        }
    }

    fun savePlan(plan: SubscriptionPlanConfig) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveSubscriptionPlan(currentRole, plan)
                .onSuccess { showToast("Plan configuration updated.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save plan.") }
        }
    }

    fun grantCompPro(targetUid: String, days: Int, reason: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.grantComplimentaryPro(currentRole, targetUid, days, reason)
                .onSuccess { showToast("Complimentary Pro granted ($days days).") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to grant complimentary access.") }
        }
    }

    fun saveAiMetricConfig(metric: AiUsageMetricRecord) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveAiFeatureConfig(currentRole, metric)
                .onSuccess { showToast("AI configuration updated.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update AI settings.") }
        }
    }

    fun saveCampaign(campaign: NotificationCampaign) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveCampaign(currentRole, campaign)
                .onSuccess { showToast("Campaign saved (${campaign.status}).") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save campaign.") }
        }
    }

    fun updateReport(reportId: String, status: String, notes: String, response: String) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.updateReport(currentRole, reportId, status, notes, response, _session.value?.uid.orEmpty())
                .onSuccess { showToast("Report marked $status.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update report.") }
        }
    }

    fun toggleFeatureFlag(flag: FeatureFlagConfig, newEnabled: Boolean) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.setFeatureFlag(currentRole, flag, newEnabled)
                .onSuccess { showToast("${flag.featureName} ${if (newEnabled) "enabled" else "disabled"}.") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to update feature flag.") }
        }
    }

    fun rollbackFeatureFlag(flag: FeatureFlagConfig) {
        toggleFeatureFlag(flag, flag.previousEnabledFlag)
    }

    fun saveSettings(settings: SystemSettingsDoc) {
        if (checkSessionExpiry()) return
        viewModelScope.launch {
            repo.saveSystemSettings(currentRole, settings)
                .onSuccess { showToast("Settings saved (v${settings.version + 1}).") }
                .onFailure { showToast(it.localizedMessage ?: "Failed to save settings.") }
        }
    }
}
