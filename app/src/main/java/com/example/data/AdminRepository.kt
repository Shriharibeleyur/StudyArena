package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AdminActivityLog
import com.example.model.AdminProfile
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AiUsageMetricRecord
import com.example.model.BattleRoom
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
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class AdminSessionInfo(
    val uid: String = "",
    val displayName: String = "",
    val emailMasked: String = "",
    val role: AdminRole = AdminRole.NONE,
    val verifiedAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L
) {
    val isExpired: Boolean
        get() = expiresAtMillis > 0L && System.currentTimeMillis() >= expiresAtMillis
}

class AdminRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Administrator must be signed in.")
        return uid
    }

    private fun maskEmail(email: String?): String {
        if (email.isNullOrBlank() || !email.contains("@")) return ""
        return email.replace(Regex("(.{2}).*(@.*)"), "$1***$2")
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val ex = fsError ?: (error as? Exception)
        if (ex != null) handleFirestoreError(ex, op, path)
    }

    // ---------------- ZERO-TRUST CUSTOM CLAIM VERIFICATION ----------------

    suspend fun verifyAdminSession(forceRefresh: Boolean = true): Result<AdminSessionInfo> = try {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in. Please sign in with an authorized administrator account."))
        val tokenResult = user.getIdToken(forceRefresh).await()
        val role = AdminRole.fromClaims(tokenResult.claims)
        AuthVerificationCoordinator.updateAdminClaimState(user.uid, role.isAuthorized)
        val now = System.currentTimeMillis()
        val expMs = (tokenResult.expirationTimestamp * 1000L).takeIf { it > now } ?: (now + 3600_000L)
        Result.success(
            AdminSessionInfo(
                uid = user.uid,
                displayName = user.displayName.orEmpty().ifBlank { "Administrator" },
                emailMasked = maskEmail(user.email),
                role = role,
                verifiedAtMillis = now,
                expiresAtMillis = expMs
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---------------- AUDIT LOGGING (APPEND-ONLY) ----------------

    suspend fun logAudit(
        role: AdminRole,
        action: String,
        module: String,
        targetId: String = "",
        reason: String = "",
        status: String = "SUCCESS",
        changesSummary: String = ""
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            if (!role.isAuthorized) return
            db.collection("adminActivityLogs").add(
                mapOf(
                    "adminId" to uid,
                    "adminRole" to role.claimValue,
                    "action" to action.take(120),
                    "module" to module.take(60),
                    "targetId" to targetId.take(160),
                    "reason" to reason.take(500),
                    "status" to status,
                    "changesSummary" to changesSummary.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminActivityLogs")
        }
    }

    // ---------------- STUDENT-READABLE FEATURE FLAGS & PUBLIC SETTINGS ----------------

    fun observeFeatureFlags(): Flow<Map<String, FeatureFlagConfig>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyMap())
            return@flow
        }
        emitAll(
            db.collection("featureFlags")
                .snapshots()
                .map { snap ->
                    val map = mutableMapOf<String, FeatureFlagConfig>()
                    snap.toObjects(FeatureFlagConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .forEach { if (it.featureKey.isNotBlank()) map[it.featureKey] = it }
                    map
                }
                .catch {
                    handleFlowError(it, OperationType.LIST, "featureFlags")
                    emit(emptyMap())
                }
        )
    }

    fun observeSystemSettings(): Flow<SystemSettingsDoc> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(SystemSettingsDoc())
            return@flow
        }
        emitAll(
            db.collection("systemSettings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(SystemSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SystemSettingsDoc()
                }
                .catch {
                    handleFlowError(it, OperationType.GET, "systemSettings/global")
                    emit(SystemSettingsDoc())
                }
        )
    }

    // ---------------- STUDENT-READABLE PUBLISHED CONTENT ----------------

    fun observePublishedQuestions(limitCount: Long = 200): Flow<List<AdminQuestionRecord>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("questionBank")
                .whereEqualTo("publicationStatus", "PUBLISHED")
                .limit(limitCount)
                .snapshots()
                .map { it.toObjects(AdminQuestionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch {
                    handleFlowError(it, OperationType.LIST, "questionBank")
                    emit(emptyList())
                }
        )
    }

    fun observePublishedMockTests(limitCount: Long = 60): Flow<List<MockTestConfiguration>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("mockTestConfigurations")
                .whereEqualTo("status", "PUBLISHED")
                .limit(limitCount)
                .snapshots()
                .map { it.toObjects(MockTestConfiguration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch {
                    handleFlowError(it, OperationType.LIST, "mockTestConfigurations")
                    emit(emptyList())
                }
        )
    }

    // ---------------- ADMIN READ FLOWS (PAGINATED / BOUNDED) ----------------

    fun observeAnalyticsSummary(): Flow<PlatformAnalyticsDoc?> = flow {
        requireUid()
        emitAll(
            db.collection("platformAnalytics").document("summary")
                .snapshots()
                .map { it.toObject(PlatformAnalyticsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.GET, "platformAnalytics/summary"); emit(null) }
        )
    }

    fun observeStudents(limitCount: Long = 100): Flow<List<StudentAdminSummary>> = flow {
        requireUid()
        emitAll(
            db.collection("users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { it.toObjects(StudentAdminSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "users"); throw it }
        )
    }

    fun observeQuestions(limitCount: Long = 150): Flow<List<AdminQuestionRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("questionBank")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { it.toObjects(AdminQuestionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "questionBank"); throw it }
        )
    }

    fun observeImports(): Flow<List<QuestionImportRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("questionImports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(QuestionImportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "questionImports"); emit(emptyList()) }
        )
    }

    fun observeExams(): Flow<List<ExamConfiguration>> = flow {
        requireUid()
        emitAll(
            db.collection("examConfigurations")
                .limit(40)
                .snapshots()
                .map { it.toObjects(ExamConfiguration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "examConfigurations"); emit(emptyList()) }
        )
    }

    fun observeMockTests(): Flow<List<MockTestConfiguration>> = flow {
        requireUid()
        emitAll(
            db.collection("mockTestConfigurations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { it.toObjects(MockTestConfiguration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "mockTestConfigurations"); emit(emptyList()) }
        )
    }

    fun observeBattleRooms(): Flow<List<BattleRoom>> = flow {
        requireUid()
        emitAll(
            db.collection("battleRooms")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    // Strip invite tokens so private tokens are never exposed in admin state
                    snap.toObjects(BattleRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.copy(inviteToken = "REDACTED") }
                }
                .catch { handleFlowError(it, OperationType.LIST, "battleRooms"); emit(emptyList()) }
        )
    }

    fun observeSubscriptions(): Flow<List<SubscriptionRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("subscriptions")
                .limit(100)
                .snapshots()
                .map { it.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "subscriptions"); emit(emptyList()) }
        )
    }

    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlanConfig>> = flow {
        requireUid()
        emitAll(
            db.collection("subscriptionPlans")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(SubscriptionPlanConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) DefaultFeatureCatalog.defaultPlans else list.sortedBy { it.priceInr }
                }
                .catch { handleFlowError(it, OperationType.LIST, "subscriptionPlans"); emit(DefaultFeatureCatalog.defaultPlans) }
        )
    }

    fun observePayments(): Flow<List<PaymentRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("paymentRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { it.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "paymentRecords"); emit(emptyList()) }
        )
    }

    fun observeAiUsageMetrics(): Flow<List<AiUsageMetricRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("aiUsageMetrics")
                .limit(60)
                .snapshots()
                .map { it.toObjects(AiUsageMetricRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "aiUsageMetrics"); emit(emptyList()) }
        )
    }

    fun observeCampaigns(): Flow<List<NotificationCampaign>> = flow {
        requireUid()
        emitAll(
            db.collection("notificationCampaigns")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { it.toObjects(NotificationCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "notificationCampaigns"); emit(emptyList()) }
        )
    }

    fun observeReports(): Flow<List<ContentReportRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("contentReports")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { it.toObjects(ContentReportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "contentReports"); emit(emptyList()) }
        )
    }

    fun observeSupportTickets(): Flow<List<SupportTicketRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("supportTickets")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { it.toObjects(SupportTicketRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "supportTickets"); emit(emptyList()) }
        )
    }

    fun observeAdminProfiles(): Flow<List<AdminProfile>> = flow {
        requireUid()
        emitAll(
            db.collection("adminProfiles")
                .limit(50)
                .snapshots()
                .map { it.toObjects(AdminProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "adminProfiles"); emit(emptyList()) }
        )
    }

    fun observeActivityLogs(): Flow<List<AdminActivityLog>> = flow {
        requireUid()
        emitAll(
            db.collection("adminActivityLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { it.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, "adminActivityLogs"); emit(emptyList()) }
        )
    }

    // ---------------- ADMIN MUTATIONS (AUDITED & VALIDATED) ----------------

    suspend fun setStudentSuspension(role: AdminRole, targetUid: String, suspend: Boolean, reason: String): Result<Unit> = try {
        requireUid()
        if (suspend && reason.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Suspension reason must be at least 5 characters."))
        }
        db.collection("users").document(targetUid).update(
            mapOf(
                "suspendedFlag" to suspend,
                "suspensionReason" to if (suspend) reason.trim().take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(
            role,
            if (suspend) "SUSPEND_STUDENT" else "RESTORE_STUDENT",
            "users",
            targetUid,
            reason,
            changesSummary = "suspendedFlag=$suspend"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun moderateUsername(role: AdminRole, targetUid: String, newUsername: String, reason: String): Result<Unit> = try {
        requireUid()
        val clean = newUsername.trim().take(40)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Username cannot be empty."))
        db.collection("users").document(targetUid).update(
            mapOf("username" to clean, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        try {
            db.collection("leaderboard").document(targetUid).update(
                mapOf("username" to clean, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        } catch (_: Exception) { /* user may not be opted into leaderboard */ }
        logAudit(role, "MODERATE_USERNAME", "users", targetUid, reason, changesSummary = "username->$clean")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sendAccountNotification(role: AdminRole, targetUid: String, title: String, body: String): Result<Unit> = try {
        requireUid()
        db.collection("users").document(targetUid).collection("notifications").add(
            mapOf(
                "userId" to targetUid,
                "title" to title.trim().take(120),
                "body" to body.trim().take(500),
                "type" to "admin_notice",
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(role, "SEND_USER_NOTIFICATION", "notifications", targetUid, title)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveQuestion(role: AdminRole, record: AdminQuestionRecord): Result<String> = try {
        val uid = requireUid()
        if (record.questionText.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Question text must be at least 5 characters."))
        }
        if (record.publicationStatus == "PUBLISHED") {
            if (record.reviewStatus != "APPROVED") {
                return Result.failure(IllegalStateException("Questions must be approved before publishing."))
            }
            if (record.correctAnswer.isBlank()) {
                return Result.failure(IllegalArgumentException("Cannot publish a question without a correct answer."))
            }
        }
        val ref = if (record.id.isNotBlank()) {
            db.collection("questionBank").document(record.id)
        } else {
            db.collection("questionBank").document()
        }
        val payload = hashMapOf<String, Any>(
            "exam" to record.exam.take(40),
            "academicYear" to record.academicYear.take(20),
            "classLevel" to record.classLevel.take(30),
            "subject" to record.subject.take(50),
            "chapter" to record.chapter.ifBlank { "General" }.take(120),
            "topic" to record.topic.take(120),
            "difficulty" to record.difficulty.uppercase().takeIf { it in listOf("EASY", "MEDIUM", "HARD") }.orEmpty().ifBlank { "MEDIUM" },
            "questionType" to record.questionType,
            "questionText" to record.questionText.trim().take(2000),
            "diagramUrl" to record.diagramUrl.trim().take(400),
            "options" to record.options.take(4),
            "correctAnswer" to record.correctAnswer.trim().take(500),
            "explanation" to record.explanation.trim().take(4000),
            "formula" to record.formula.trim().take(400),
            "source" to record.source.trim().take(200),
            "tags" to record.tags.take(12),
            "reviewStatus" to record.reviewStatus,
            "publicationStatus" to record.publicationStatus,
            "publishedFlag" to (record.publicationStatus == "PUBLISHED"),
            "aiGeneratedFlag" to record.aiGeneratedFlag,
            "reportedCount" to record.reportedCount,
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (record.id.isBlank()) {
            payload["createdByUid"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        ref.set(payload, SetOptions.merge()).await()
        logAudit(
            role,
            if (record.id.isBlank()) "CREATE_QUESTION" else "UPDATE_QUESTION",
            "question_bank",
            ref.id,
            changesSummary = "${record.exam}/${record.subject} [${record.publicationStatus}]"
        )
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "questionBank")
        Result.failure(e)
    }

    suspend fun saveBulkDraftQuestions(
        role: AdminRole,
        fileName: String,
        format: String,
        totalRows: Int,
        duplicateRows: Int,
        invalidRows: Int,
        validRecords: List<AdminQuestionRecord>
    ): Result<Int> = try {
        val uid = requireUid()
        var saved = 0
        validRecords.forEach { rec ->
            // Bulk imports NEVER auto-publish
            val draft = rec.copy(reviewStatus = "PENDING_REVIEW", publicationStatus = "DRAFT", publishedFlag = false)
            if (saveQuestion(role, draft).isSuccess) saved++
        }
        db.collection("questionImports").add(
            mapOf(
                "fileName" to fileName.take(160),
                "format" to format.take(16),
                "totalRows" to totalRows,
                "validRows" to validRecords.size,
                "duplicateRows" to duplicateRows,
                "invalidRows" to invalidRows,
                "importedCount" to saved,
                "status" to "COMPLETED",
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(role, "BULK_IMPORT_QUESTIONS", "question_bank", fileName, changesSummary = "imported=$saved dup=$duplicateRows invalid=$invalidRows")
        Result.success(saved)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveExamConfig(role: AdminRole, exam: ExamConfiguration): Result<Unit> = try {
        requireUid()
        val id = exam.id.ifBlank { exam.code.lowercase().replace(Regex("[^a-z0-9_]"), "_") }.ifBlank { "exam_${System.currentTimeMillis()}" }
        db.collection("examConfigurations").document(id).set(
            mapOf(
                "code" to exam.code.ifBlank { id.uppercase() }.take(30),
                "name" to exam.name.trim().take(80),
                "description" to exam.description.trim().take(400),
                "academicYears" to exam.academicYears,
                "classes" to exam.classes,
                "durationMinutes" to exam.durationMinutes.coerceIn(15, 360),
                "positiveMarks" to exam.positiveMarks,
                "negativeMarks" to exam.negativeMarks,
                "questionTypes" to exam.questionTypes,
                "subjects" to exam.subjects.map { s ->
                    mapOf(
                        "subjectId" to s.subjectId,
                        "name" to s.name,
                        "iconKey" to s.iconKey,
                        "classLevel" to s.classLevel,
                        "chapters" to s.chapters.map { c ->
                            mapOf(
                                "chapterId" to c.chapterId,
                                "title" to c.title,
                                "orderIndex" to c.orderIndex,
                                "topics" to c.topics,
                                "questionCount" to c.questionCount,
                                "archivedFlag" to c.archivedFlag
                            )
                        }
                    )
                },
                "activeFlag" to exam.activeFlag,
                "archivedFlag" to exam.archivedFlag,
                "version" to exam.version,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "SAVE_EXAM_CONFIG", "syllabus", id, changesSummary = "name=${exam.name} archived=${exam.archivedFlag}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveMockTest(role: AdminRole, test: MockTestConfiguration): Result<String> = try {
        requireUid()
        if (test.title.trim().length < 3) return Result.failure(IllegalArgumentException("Test title required."))
        val ref = if (test.id.isNotBlank()) db.collection("mockTestConfigurations").document(test.id)
        else db.collection("mockTestConfigurations").document()
        ref.set(
            mapOf(
                "title" to test.title.trim().take(140),
                "description" to test.description.trim().take(600),
                "exam" to test.exam,
                "academicYear" to test.academicYear,
                "subjects" to test.subjects,
                "questionCount" to test.questionCount.coerceIn(1, 200),
                "durationMinutes" to test.durationMinutes.coerceIn(5, 360),
                "maxMarks" to test.maxMarks,
                "negativeMarking" to test.negativeMarking,
                "instructions" to test.instructions.take(1500),
                "accessTier" to test.accessTier,
                "allowedAttempts" to test.allowedAttempts.coerceIn(1, 50),
                "status" to test.status,
                "version" to test.version,
                "questionIds" to test.questionIds,
                "easyPct" to test.easyPct,
                "mediumPct" to test.mediumPct,
                "hardPct" to test.hardPct,
                "scheduledDateMillis" to test.scheduledDateMillis,
                "expiresDateMillis" to test.expiresDateMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "SAVE_MOCK_TEST", "mock_tests", ref.id, changesSummary = "${test.title} [${test.status}]")
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun closeBattleRoom(role: AdminRole, roomId: String, reason: String): Result<Unit> = try {
        requireUid()
        db.collection("battleRooms").document(roomId).update(
            mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAudit(role, "CLOSE_BATTLE_ROOM", "battles", roomId, reason, changesSummary = "status->CANCELLED")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveSubscriptionPlan(role: AdminRole, plan: SubscriptionPlanConfig): Result<Unit> = try {
        requireUid()
        val id = plan.id.ifBlank { plan.planCode.lowercase() }
        db.collection("subscriptionPlans").document(id).set(
            mapOf(
                "planCode" to plan.planCode,
                "name" to plan.name,
                "priceInr" to plan.priceInr,
                "billingCycle" to plan.billingCycle,
                "aiQuizzesPerMonth" to plan.aiQuizzesPerMonth,
                "aiDoubtsPerDay" to plan.aiDoubtsPerDay,
                "aiFlashcardsPerDay" to plan.aiFlashcardsPerDay,
                "premiumMocksFlag" to plan.premiumMocksFlag,
                "advancedAnalyticsFlag" to plan.advancedAnalyticsFlag,
                "revisionPlannerFlag" to plan.revisionPlannerFlag,
                "activeFlag" to plan.activeFlag,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "UPDATE_SUBSCRIPTION_PLAN", "subscriptions", id, changesSummary = "price=₹${plan.priceInr}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun grantComplimentaryPro(role: AdminRole, targetUid: String, days: Int, reason: String): Result<Unit> = try {
        requireUid()
        if (reason.trim().length < 5) return Result.failure(IllegalArgumentException("Reason is required (min 5 chars)."))
        val expiresMs = System.currentTimeMillis() + days.coerceIn(1, 365) * 86_400_000L
        db.collection("subscriptions").document(targetUid).set(
            mapOf(
                "userId" to targetUid,
                "plan" to "PRO",
                "status" to "COMP_ACTIVE",
                "billingCycle" to "COMPLIMENTARY",
                "complimentaryFlag" to true,
                "compReason" to reason.trim().take(300),
                "renewalDateMillis" to expiresMs,
                "aiQuizzesPerMonthLimit" to 60,
                "aiDoubtsPerDayLimit" to 150,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "GRANT_COMPLIMENTARY_PRO", "subscriptions", targetUid, reason, changesSummary = "days=$days")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveAiFeatureConfig(role: AdminRole, metric: AiUsageMetricRecord): Result<Unit> = try {
        requireUid()
        val id = metric.id.ifBlank { metric.featureKey }
        db.collection("aiUsageMetrics").document(id).set(
            mapOf(
                "featureKey" to metric.featureKey,
                "periodKey" to metric.periodKey.ifBlank { "current" },
                "dailyLimit" to metric.dailyLimit.coerceAtLeast(0),
                "monthlyLimit" to metric.monthlyLimit.coerceAtLeast(0),
                "costWarningInr" to metric.costWarningInr.coerceAtLeast(0.0),
                "enabledFlag" to metric.enabledFlag,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "UPDATE_AI_LIMITS", "ai_management", id, changesSummary = "enabled=${metric.enabledFlag} daily=${metric.dailyLimit}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveCampaign(role: AdminRole, campaign: NotificationCampaign): Result<String> = try {
        val uid = requireUid()
        val ref = if (campaign.id.isNotBlank()) db.collection("notificationCampaigns").document(campaign.id)
        else db.collection("notificationCampaigns").document()
        ref.set(
            mapOf(
                "title" to campaign.title.trim().take(120),
                "message" to campaign.message.trim().take(600),
                "imageUrl" to campaign.imageUrl.trim().take(400),
                "destinationScreen" to campaign.destinationScreen,
                "targetExam" to campaign.targetExam,
                "targetMembership" to campaign.targetMembership,
                "notificationType" to campaign.notificationType,
                "status" to campaign.status,
                "scheduledAtMillis" to campaign.scheduledAtMillis,
                "respectQuietHoursFlag" to campaign.respectQuietHoursFlag,
                "createdByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "SAVE_NOTIFICATION_CAMPAIGN", "notifications", ref.id, changesSummary = "status=${campaign.status}")
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateReport(
        role: AdminRole,
        reportId: String,
        status: String,
        internalNotes: String,
        responseMessage: String,
        assignedToUid: String
    ): Result<Unit> = try {
        requireUid()
        db.collection("contentReports").document(reportId).update(
            mapOf(
                "status" to status,
                "internalNotes" to internalNotes.trim().take(1000),
                "responseMessage" to responseMessage.trim().take(600),
                "assignedToUid" to assignedToUid.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(role, "UPDATE_REPORT", "reports", reportId, changesSummary = "status->$status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setFeatureFlag(role: AdminRole, flag: FeatureFlagConfig, newEnabled: Boolean): Result<Unit> = try {
        val uid = requireUid()
        db.collection("featureFlags").document(flag.featureKey).set(
            mapOf(
                "featureKey" to flag.featureKey,
                "featureName" to flag.featureName,
                "description" to flag.description,
                "unavailableMessage" to flag.unavailableMessage,
                "enabledFlag" to newEnabled,
                "previousEnabledFlag" to flag.enabledFlag,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(
            role,
            "TOGGLE_FEATURE_FLAG",
            "feature_controls",
            flag.featureKey,
            changesSummary = "${flag.enabledFlag} -> $newEnabled"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveSystemSettings(role: AdminRole, settings: SystemSettingsDoc): Result<Unit> = try {
        val uid = requireUid()
        db.collection("systemSettings").document("global").set(
            mapOf(
                "appName" to settings.appName.trim().take(60),
                "tagline" to settings.tagline.trim().take(100),
                "supportEmail" to settings.supportEmail.trim().take(120),
                "defaultExam" to settings.defaultExam,
                "defaultLanguage" to settings.defaultLanguage,
                "maintenanceAnnouncement" to settings.maintenanceAnnouncement.trim().take(400),
                "defaultQuestionCount" to settings.defaultQuestionCount.coerceIn(5, 100),
                "defaultDifficulty" to settings.defaultDifficulty,
                "defaultTimerSeconds" to settings.defaultTimerSeconds.coerceIn(15, 300),
                "quizReviewEnabledFlag" to settings.quizReviewEnabledFlag,
                "battleRoomExpiryMinutes" to settings.battleRoomExpiryMinutes.coerceIn(2, 120),
                "battleDefaultDurationSec" to settings.battleDefaultDurationSec.coerceIn(10, 120),
                "battleXpReward" to settings.battleXpReward.coerceIn(0, 500),
                "battleSpeedBonusXp" to settings.battleSpeedBonusXp.coerceIn(0, 200),
                "aiDailyLimit" to settings.aiDailyLimit.coerceAtLeast(0),
                "aiMonthlyLimit" to settings.aiMonthlyLimit.coerceAtLeast(0),
                "aiPdfMaxMb" to settings.aiPdfMaxMb.coerceIn(1, 20),
                "aiMaxQuestionsPerJob" to settings.aiMaxQuestionsPerJob.coerceIn(1, 30),
                "proMonthlyPriceInr" to settings.proMonthlyPriceInr.coerceAtLeast(0),
                "proAnnualPriceInr" to settings.proAnnualPriceInr.coerceAtLeast(0),
                "subscriptionsEnabledFlag" to settings.subscriptionsEnabledFlag,
                "version" to (settings.version + 1),
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        logAudit(role, "UPDATE_SYSTEM_SETTINGS", "settings", "global", changesSummary = "version=${settings.version + 1}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
