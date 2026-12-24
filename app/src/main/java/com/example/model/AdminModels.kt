package com.example.model

import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

// ---------------- RBAC ROLES ----------------

enum class AdminRole(val claimValue: String, val label: String) {
    SUPER_ADMIN("super_admin", "Super Admin"),
    CONTENT_MANAGER("content_manager", "Content Manager"),
    MODERATOR("moderator", "Moderator"),
    ANALYTICS_VIEWER("analytics_viewer", "Analytics Viewer"),
    NONE("", "Student");

    val isAuthorized: Boolean get() = this != NONE
    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN
    val canManageContent: Boolean get() = this == SUPER_ADMIN || this == CONTENT_MANAGER
    val canModerate: Boolean get() = this == SUPER_ADMIN || this == MODERATOR
    val canViewAnalytics: Boolean get() = this == SUPER_ADMIN || this == ANALYTICS_VIEWER
    val canViewRevenue: Boolean get() = this == SUPER_ADMIN || this == ANALYTICS_VIEWER
    val canManageSystem: Boolean get() = this == SUPER_ADMIN
    val canManageNotifications: Boolean get() = this == SUPER_ADMIN || this == MODERATOR
    val canManageAiConfig: Boolean get() = this == SUPER_ADMIN

    fun canAccess(route: AdminRoute): Boolean = when (route) {
        AdminRoute.Login, AdminRoute.AccessDenied -> true
        AdminRoute.Root, AdminRoute.Dashboard -> isAuthorized
        AdminRoute.Analytics -> isAuthorized
        AdminRoute.Users, is AdminRoute.UserDetail -> isAuthorized
        AdminRoute.QuestionBank, AdminRoute.PendingReview, AdminRoute.PublishedQuestions ->
            canManageContent || isAnalyticsViewer()
        AdminRoute.CreateQuestion, AdminRoute.ImportQuestions,
        AdminRoute.UploadPdf, AdminRoute.ImportHistory,
        is AdminRoute.ReviewImport, is AdminRoute.EditQuestion,
        AdminRoute.AiGenerator -> canManageContent
        AdminRoute.Exams, AdminRoute.Subjects, AdminRoute.Chapters,
        AdminRoute.MockTests, AdminRoute.CreateMockTest -> canManageContent || isAnalyticsViewer()
        AdminRoute.Battles -> canModerate || isAnalyticsViewer()
        AdminRoute.Subscriptions, AdminRoute.Revenue, AdminRoute.AiManagement -> canViewRevenue
        AdminRoute.Notifications -> canManageNotifications || isAnalyticsViewer()
        AdminRoute.Reports -> canModerate || canManageContent
        AdminRoute.FeatureControls, AdminRoute.Administrators, AdminRoute.Settings -> canManageSystem
        AdminRoute.ActivityLogs -> isSuperAdmin || isAnalyticsViewer()
    }

    private fun isAnalyticsViewer(): Boolean = this == ANALYTICS_VIEWER

    companion object {
        fun fromClaim(claim: String?): AdminRole =
            entries.firstOrNull { it.claimValue.isNotEmpty() && it.claimValue.equals(claim?.trim(), ignoreCase = true) } ?: NONE

        fun fromClaims(claims: Map<String, Any?>): AdminRole {
            val adminFlag = claims["admin"] as? Boolean
            if (adminFlag == false) return NONE
            val claimRole = if (adminFlag == true) {
                (claims["role"] as? String) ?: (claims["adminRole"] as? String)
            } else {
                claims["adminRole"] as? String
            }
            return fromClaim(claimRole)
        }
    }
}

// ---------------- 25 PROTECTED ADMIN ROUTES ----------------

sealed interface AdminRoute {
    val path: String
    val title: String

    data object Root : AdminRoute { override val path = "/admin"; override val title = "Admin" }
    data object Login : AdminRoute { override val path = "/admin/login"; override val title = "Admin Login" }
    data object AccessDenied : AdminRoute { override val path = "/admin/access-denied"; override val title = "Access Denied" }
    data object Dashboard : AdminRoute { override val path = "/admin/dashboard"; override val title = "Dashboard" }
    data object Users : AdminRoute { override val path = "/admin/users"; override val title = "Students" }
    data class UserDetail(val userId: String) : AdminRoute {
        override val path = "/admin/users/$userId"
        override val title = "Student Details"
    }
    data object QuestionBank : AdminRoute { override val path = "/admin/question-bank"; override val title = "All Questions" }
    data object CreateQuestion : AdminRoute { override val path = "/admin/question-bank/create"; override val title = "Add Question" }
    data object ImportQuestions : AdminRoute { override val path = "/admin/question-bank/import"; override val title = "CSV / JSON Import" }
    data object UploadPdf : AdminRoute { override val path = "/admin/questions/upload-pdf"; override val title = "Upload Question Paper" }
    data object ImportHistory : AdminRoute { override val path = "/admin/questions/import-history"; override val title = "Import History" }
    data object PendingReview : AdminRoute { override val path = "/admin/questions/pending"; override val title = "Pending Review" }
    data object PublishedQuestions : AdminRoute { override val path = "/admin/questions/published"; override val title = "Published Questions" }
    data class ReviewImport(val importId: String) : AdminRoute {
        override val path = "/admin/questions/review/$importId"
        override val title = "Review Import"
    }
    data class EditQuestion(val questionId: String) : AdminRoute {
        override val path = "/admin/questions/edit/$questionId"
        override val title = "Edit Question"
    }
    data object AiGenerator : AdminRoute { override val path = "/admin/ai-generator"; override val title = "AI Question Generator" }
    data object Exams : AdminRoute { override val path = "/admin/exams"; override val title = "Examinations" }
    data object Subjects : AdminRoute { override val path = "/admin/subjects"; override val title = "Subjects" }
    data object Chapters : AdminRoute { override val path = "/admin/chapters"; override val title = "Chapters & Topics" }
    data object MockTests : AdminRoute { override val path = "/admin/mock-tests"; override val title = "Mock Tests" }
    data object CreateMockTest : AdminRoute { override val path = "/admin/mock-tests/create"; override val title = "Create Mock Test" }
    data object Battles : AdminRoute { override val path = "/admin/battles"; override val title = "Battles Monitor" }
    data object Subscriptions : AdminRoute { override val path = "/admin/subscriptions"; override val title = "Subscriptions" }
    data object Revenue : AdminRoute { override val path = "/admin/revenue"; override val title = "Revenue Analytics" }
    data object AiManagement : AdminRoute { override val path = "/admin/ai-management"; override val title = "AI Usage & Cost" }
    data object Analytics : AdminRoute { override val path = "/admin/analytics"; override val title = "Platform Analytics" }
    data object Notifications : AdminRoute { override val path = "/admin/notifications"; override val title = "Notifications" }
    data object Reports : AdminRoute { override val path = "/admin/reports"; override val title = "Reports & Feedback" }
    data object FeatureControls : AdminRoute { override val path = "/admin/feature-controls"; override val title = "Feature Controls" }
    data object Administrators : AdminRoute { override val path = "/admin/administrators"; override val title = "Administrators" }
    data object ActivityLogs : AdminRoute { override val path = "/admin/activity-logs"; override val title = "Activity Logs" }
    data object Settings : AdminRoute { override val path = "/admin/settings"; override val title = "Settings" }

    companion object {
        fun fromUri(uri: Uri?): AdminRoute? {
            if (uri == null) return null
            val fullPath = when {
                uri.scheme == "studyarena" && uri.host == "admin" ->
                    "/admin" + (uri.path ?: "")
                uri.path?.startsWith("/admin") == true -> uri.path!!
                else -> return null
            }.trimEnd('/')
            return when {
                fullPath == "/admin" || fullPath.isEmpty() -> Root
                fullPath == "/admin/login" -> Login
                fullPath == "/admin/access-denied" -> AccessDenied
                fullPath == "/admin/dashboard" -> Dashboard
                fullPath == "/admin/users" -> Users
                fullPath.startsWith("/admin/users/") -> {
                    val uid = fullPath.removePrefix("/admin/users/").trim()
                    if (uid.isNotBlank()) UserDetail(uid) else Users
                }
                fullPath == "/admin/question-bank" -> QuestionBank
                fullPath == "/admin/question-bank/create" -> CreateQuestion
                fullPath == "/admin/question-bank/import" -> ImportQuestions
                fullPath == "/admin/questions/upload-pdf" -> UploadPdf
                fullPath == "/admin/questions/import-history" -> ImportHistory
                fullPath == "/admin/questions/pending" -> PendingReview
                fullPath == "/admin/questions/published" -> PublishedQuestions
                fullPath.startsWith("/admin/questions/review/") -> {
                    val importId = fullPath.removePrefix("/admin/questions/review/").trim()
                    if (importId.isNotBlank()) ReviewImport(importId) else ImportHistory
                }
                fullPath.startsWith("/admin/questions/edit/") -> {
                    val qid = fullPath.removePrefix("/admin/questions/edit/").trim()
                    if (qid.isNotBlank()) EditQuestion(qid) else QuestionBank
                }
                fullPath == "/admin/ai-generator" -> AiGenerator
                fullPath == "/admin/exams" -> Exams
                fullPath == "/admin/subjects" -> Subjects
                fullPath == "/admin/chapters" -> Chapters
                fullPath == "/admin/mock-tests" -> MockTests
                fullPath == "/admin/mock-tests/create" -> CreateMockTest
                fullPath == "/admin/battles" -> Battles
                fullPath == "/admin/subscriptions" -> Subscriptions
                fullPath == "/admin/revenue" -> Revenue
                fullPath == "/admin/ai-management" -> AiManagement
                fullPath == "/admin/analytics" -> Analytics
                fullPath == "/admin/notifications" -> Notifications
                fullPath == "/admin/reports" -> Reports
                fullPath == "/admin/feature-controls" -> FeatureControls
                fullPath == "/admin/administrators" -> Administrators
                fullPath == "/admin/activity-logs" -> ActivityLogs
                fullPath == "/admin/settings" -> Settings
                else -> Dashboard
            }
        }
    }
}

enum class AdminTimeRange(val label: String, val days: Int) {
    TODAY("Today", 1),
    DAYS_7("7 Days", 7),
    DAYS_30("30 Days", 30),
    DAYS_90("90 Days", 90)
}

enum class QuestionType(val code: String, val label: String) {
    SINGLE_MCQ("SINGLE_MCQ", "Single Correct MCQ"),
    MULTI_MCQ("MULTI_MCQ", "Multiple Correct MCQ"),
    NUMERICAL("NUMERICAL", "Numerical Response"),
    ASSERTION_REASON("ASSERTION_REASON", "Assertion & Reason"),
    SHORT_ANSWER("SHORT_ANSWER", "Short Answer"),
    LONG_ANSWER("LONG_ANSWER", "Long Answer"),
    MATCH("MATCH", "Match the Following");

    companion object {
        fun fromCode(code: String?): QuestionType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SINGLE_MCQ
    }
}

// ---------------- ADMIN FIRESTORE ENTITIES ----------------

@Keep
@IgnoreExtraProperties
data class AdminProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val emailMasked: String = "",
    val adminRole: String = "",
    val department: String = "",
    val notes: String = "",
    val activeFlag: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminRole: String = "",
    val action: String = "",
    val module: String = "",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "SUCCESS",
    val changesSummary: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminQuestionRecord(
    @DocumentId val id: String = "",
    val exam: String = "KCET",
    val academicYear: String = "2025-26",
    val classLevel: String = "Class 12",
    val subject: String = "Physics",
    val chapter: String = "",
    val topic: String = "",
    val difficulty: String = "MEDIUM",
    val questionType: String = "SINGLE_MCQ",
    val questionText: String = "",
    val diagramUrl: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctAnswer: String = "",
    val explanation: String = "",
    val formula: String = "",
    val source: String = "",
    val tags: List<String> = emptyList(),
    val reviewStatus: String = "DRAFT",
    val publicationStatus: String = "DRAFT",
    val publishedFlag: Boolean = false,
    val aiGeneratedFlag: Boolean = false,
    val reportedCount: Int = 0,
    val createdByUid: String = "",
    val updatedByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionReviewRecord(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val reviewerUid: String = "",
    val decision: String = "PENDING",
    val comment: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionImportRecord(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val format: String = "CSV",
    val totalRows: Int = 0,
    val validRows: Int = 0,
    val duplicateRows: Int = 0,
    val invalidRows: Int = 0,
    val importedCount: Int = 0,
    val status: String = "COMPLETED",
    val uploadedByUid: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamConfiguration(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val description: String = "",
    val academicYears: List<String> = listOf("2025-26"),
    val classes: List<String> = listOf("Class 11", "Class 12"),
    val durationMinutes: Int = 180,
    val positiveMarks: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val questionTypes: List<String> = listOf("SINGLE_MCQ"),
    val subjects: List<SyllabusSubject> = emptyList(),
    val activeFlag: Boolean = true,
    val archivedFlag: Boolean = false,
    val version: Int = 1,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyllabusSubject(
    val subjectId: String = "",
    val name: String = "",
    val iconKey: String = "book",
    val classLevel: String = "Class 12",
    val chapters: List<SyllabusChapter> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class SyllabusChapter(
    val chapterId: String = "",
    val title: String = "",
    val orderIndex: Int = 0,
    val topics: List<String> = emptyList(),
    val questionCount: Int = 0,
    val archivedFlag: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class MockTestConfiguration(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val exam: String = "KCET",
    val academicYear: String = "2025-26",
    val subjects: List<String> = emptyList(),
    val questionCount: Int = 60,
    val durationMinutes: Int = 80,
    val maxMarks: Double = 60.0,
    val negativeMarking: Double = 0.0,
    val instructions: String = "",
    val accessTier: String = "FREE",
    val allowedAttempts: Int = 3,
    val status: String = "DRAFT",
    val version: Int = 1,
    val questionIds: List<String> = emptyList(),
    val easyPct: Int = 30,
    val mediumPct: Int = 50,
    val hardPct: Int = 20,
    val participantsCount: Int = 0,
    val completionRatePct: Double = 0.0,
    val avgScore: Double = 0.0,
    val highestScore: Double = 0.0,
    val scheduledDateMillis: Long = 0L,
    val expiresDateMillis: Long = 0L,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlanConfig(
    @DocumentId val id: String = "",
    val planCode: String = "FREE",
    val name: String = "Free",
    val priceInr: Int = 0,
    val billingCycle: String = "NONE",
    val aiQuizzesPerMonth: Int = 5,
    val aiDoubtsPerDay: Int = 10,
    val aiFlashcardsPerDay: Int = 5,
    val premiumMocksFlag: Boolean = false,
    val advancedAnalyticsFlag: Boolean = false,
    val revisionPlannerFlag: Boolean = true,
    val activeFlag: Boolean = true,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planCode: String = "",
    val amountInr: Int = 0,
    val refundAmountInr: Int = 0,
    val status: String = "VERIFIED",
    val provider: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiUsageMetricRecord(
    @DocumentId val id: String = "",
    val periodKey: String = "",
    val featureKey: String = "",
    val totalRequests: Long = 0L,
    val successRequests: Long = 0L,
    val failedRequests: Long = 0L,
    val avgLatencyMs: Long = 0L,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val estimatedCostInr: Double = 0.0,
    val dailyLimit: Int = 5000,
    val monthlyLimit: Int = 120000,
    val costWarningInr: Double = 10000.0,
    val enabledFlag: Boolean = true,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformAnalyticsDoc(
    @DocumentId val id: String = "",
    val totalStudents: Long = 0L,
    val dailyActiveUsers: Long = 0L,
    val premiumSubscribers: Long = 0L,
    val monthlyRevenueInr: Long = 0L,
    val quizzesCompleted: Long = 0L,
    val activeBattles: Long = 0L,
    val aiRequests: Long = 0L,
    val pendingReports: Long = 0L,
    val refundsInr: Long = 0L,
    val churnedThisMonth: Long = 0L,
    val estimatedAiCostInr: Double = 0.0,
    val examDistribution: Map<String, Long> = emptyMap(),
    val subjectPopularity: Map<String, Long> = emptyMap(),
    val dailyActiveSeries: List<Long> = emptyList(),
    val registrationSeries: List<Long> = emptyList(),
    val revenueSeriesInr: List<Long> = emptyList(),
    val quizSeries: List<Long> = emptyList(),
    val aiSeries: List<Long> = emptyList(),
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeatureFlagConfig(
    @DocumentId val id: String = "",
    val featureKey: String = "",
    val featureName: String = "",
    val description: String = "",
    val unavailableMessage: String = "This feature is temporarily unavailable while we perform maintenance.",
    val enabledFlag: Boolean = true,
    val previousEnabledFlag: Boolean = true,
    val updatedByUid: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationCampaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val imageUrl: String = "",
    val destinationScreen: String = "home",
    val targetExam: String = "ALL",
    val targetMembership: String = "ALL",
    val notificationType: String = "STUDY_REMINDER",
    val status: String = "DRAFT",
    val scheduledAtMillis: Long = 0L,
    val respectQuietHoursFlag: Boolean = true,
    val createdByUid: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReportRecord(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val category: String = "Incorrect question",
    val referenceId: String = "",
    val description: String = "",
    val status: String = "OPEN",
    val assignedToUid: String = "",
    val internalNotes: String = "",
    val responseMessage: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketRecord(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val subject: String = "",
    val category: String = "Technical problem",
    val description: String = "",
    val status: String = "OPEN",
    val assignedToUid: String = "",
    val internalNotes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemSettingsDoc(
    @DocumentId val id: String = "global",
    val appName: String = "StudyArena",
    val tagline: String = "Study. Battle. Conquer.",
    val supportEmail: String = "support@studyarena.app",
    val defaultExam: String = "KCET",
    val defaultLanguage: String = "English",
    val maintenanceAnnouncement: String = "",
    val defaultQuestionCount: Int = 10,
    val defaultDifficulty: String = "MEDIUM",
    val defaultTimerSeconds: Int = 60,
    val quizReviewEnabledFlag: Boolean = true,
    val battleRoomExpiryMinutes: Int = 15,
    val battleDefaultDurationSec: Int = 30,
    val battleXpReward: Int = 40,
    val battleSpeedBonusXp: Int = 15,
    val aiDailyLimit: Int = 5000,
    val aiMonthlyLimit: Int = 120000,
    val aiPdfMaxMb: Int = 10,
    val aiMaxQuestionsPerJob: Int = 25,
    val proMonthlyPriceInr: Int = 99,
    val proAnnualPriceInr: Int = 799,
    val subscriptionsEnabledFlag: Boolean = true,
    val version: Int = 1,
    val updatedByUid: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentAdminSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "avatar_1",
    val targetExam: String = "KCET",
    val academicLevel: String = "Class 12",
    val xp: Int = 0,
    val level: Int = 1,
    val rank: String = "Bronze",
    val totalQuizzes: Int = 0,
    val totalBattles: Int = 0,
    val wins: Int = 0,
    val bestScorePct: Int = 0,
    val streakDays: Int = 0,
    val suspendedFlag: Boolean = false,
    val suspensionReason: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ---------------- DEFAULT FEATURE FLAG CATALOG ----------------

object DefaultFeatureCatalog {
    val allFlags: List<FeatureFlagConfig> = listOf(
        FeatureFlagConfig("new_registrations", "new_registrations", "New Registrations", "Allow new students to create accounts."),
        FeatureFlagConfig("ai_doubt_solver", "ai_doubt_solver", "AI Doubt Solver", "Conversational Gemini tutor for academic doubts."),
        FeatureFlagConfig("pdf_quiz_generation", "pdf_quiz_generation", "PDF Quiz Generation", "Generate quizzes from student-uploaded PDFs and notes."),
        FeatureFlagConfig("multiplayer_battles", "multiplayer_battles", "Multiplayer Battles", "1v1 competitive quiz rooms and matchmaking."),
        FeatureFlagConfig("friend_invitations", "friend_invitations", "Friend Invitations", "Shareable invite links and challenge codes."),
        FeatureFlagConfig("ai_flashcards", "ai_flashcards", "AI Flashcards", "Automated flashcard generation from notes and PDFs."),
        FeatureFlagConfig("revision_planner", "revision_planner", "Revision Planner", "Adaptive study schedules and spaced repetition."),
        FeatureFlagConfig("mock_examinations", "mock_examinations", "Mock Examinations", "Full-length timed mock tests with negative marking."),
        FeatureFlagConfig("leaderboards", "leaderboards", "Leaderboards", "Global and weekly opted-in XP rankings."),
        FeatureFlagConfig("achievement_sharing", "achievement_sharing", "Achievement Sharing", "Shareable achievement cards and badges."),
        FeatureFlagConfig("premium_subscriptions", "premium_subscriptions", "Premium Subscriptions", "StudyArena Pro plan visibility and upgrades."),
        FeatureFlagConfig("maintenance_mode", "maintenance_mode", "Maintenance Mode", "Temporarily pause student access during critical updates.", enabledFlag = false)
    )

    val defaultPlans: List<SubscriptionPlanConfig> = listOf(
        SubscriptionPlanConfig("free", "FREE", "Free", 0, "NONE", 5, 10, 5, false, false, true, true),
        SubscriptionPlanConfig("pro_monthly", "PRO_MONTHLY", "Pro Monthly", 99, "MONTHLY", 60, 150, 50, true, true, true, true),
        SubscriptionPlanConfig("pro_annual", "PRO_ANNUAL", "Pro Annual", 799, "ANNUAL", 100, 250, 100, true, true, true, true)
    )

    val examNames = listOf("KCET", "JEE Main", "JEE Advanced", "NEET", "Karnataka PUC", "CBSE")
    val subjectsList = listOf("Physics", "Chemistry", "Mathematics", "Biology")
    val aiFeatureLabels = listOf(
        "ai_doubt_solver" to "AI Doubt Solver",
        "pdf_quiz_generator" to "PDF Quiz Generator",
        "ai_flashcards" to "AI Flashcards",
        "revision_planner" to "Revision Planner",
        "image_question_solver" to "Image Question Solver",
        "admin_question_gen" to "Admin Question Generation"
    )
}

data class BulkImportRow(
    val rowNumber: Int,
    val record: AdminQuestionRecord,
    val errors: List<String> = emptyList(),
    val isDuplicate: Boolean = false
) {
    val isValid: Boolean get() = errors.isEmpty() && !isDuplicate
}

data class BulkImportResult(
    val fileName: String,
    val format: String,
    val rows: List<BulkImportRow>
) {
    val validRows: List<BulkImportRow> get() = rows.filter { it.isValid }
    val duplicateRows: List<BulkImportRow> get() = rows.filter { it.isDuplicate }
    val invalidRows: List<BulkImportRow> get() = rows.filter { it.errors.isNotEmpty() }
}
