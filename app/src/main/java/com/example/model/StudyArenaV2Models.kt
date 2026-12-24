package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- VERSION 2.0 FIRESTORE MODELS ----------------

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Study Chat",
    val subject: String = "General",
    val targetExam: String = "KCET",
    val language: String = "English",
    val messageCount: Int = 0,
    val lastSnippet: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user", // "user" or "assistant"
    val content: String = "",
    val language: String = "English",
    val sourceType: String = "general_ai", // "general_ai", "uploaded_pdf", "question_image"
    val hasAttachment: Boolean = false,
    val attachmentLabel: String = "",
    val savedFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MistakeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionKey: String = "",
    val source: String = "quiz", // quiz, ai_quiz, battle, mock_test, adaptive
    val subjectId: String = "Physics",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val topic: String = "General",
    val difficulty: String = "Medium",
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val studentAnswerIndex: Int = -1,
    val correctAnswerIndex: Int = 0,
    val explanation: String = "",
    val formula: String = "",
    val personalNote: String = "",
    val wrongCount: Int = 1,
    val correctStreak: Int = 0,
    val masteredFlag: Boolean = false,
    val nextReviewAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Deck",
    val subjectId: String = "Physics",
    val sourceType: String = "manual", // manual, ai_notes, pdf, mistakes, saved, tutor
    val totalCards: Int = 0,
    val masteredCards: Int = 0,
    val dueCards: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deckId: String = "",
    val cardType: String = "concept", // definition, formula, qa, reaction, fact, concept
    val frontText: String = "",
    val backText: String = "",
    val formula: String = "",
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewAtMillis: Long = 0L,
    val masteredFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RevisionPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetExam: String = "KCET",
    val examDateMillis: Long = 0L,
    val dailyMinutes: Int = 90,
    val breakMinutes: Int = 15,
    val preferredStartHour: Int = 17, // 5:00 PM
    val availableWeekdays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // Calendar Mon=1..Sun=7
    val difficultSubjects: List<String> = emptyList(),
    val completedChapters: List<String> = emptyList(),
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RevisionTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "default",
    val dayKey: String = "", // yyyy-MM-dd
    val startTimeLabel: String = "5:00 PM",
    val subjectId: String = "Physics",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val taskType: String = "revise", // learn, revise, practice, mistakes, mock, flashcards, formulas, break
    val durationMinutes: Int = 30,
    val priority: String = "Medium", // High, Medium, Low
    val completedFlag: Boolean = false,
    val manuallyEditedFlag: Boolean = false,
    val intervalDays: Int = 1,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MockTestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examId: String = "KCET",
    val testId: String = "",
    val testTitle: String = "",
    val category: String = "full",
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val unattemptedCount: Int = 0,
    val positiveMarks: Double = 0.0,
    val negativeMarks: Double = 0.0,
    val totalMarks: Double = 0.0,
    val maxMarks: Double = 0.0,
    val accuracyPct: Int = 0,
    val totalTimeSeconds: Int = 0,
    val subjectBreakdown: Map<String, String> = emptyMap(), // "Physics" -> "8/10 (80%)"
    val weakChapters: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pushEnabled: Boolean = false,
    val pausedFlag: Boolean = false,
    val revisionReminders: Boolean = true,
    val mockTestAlerts: Boolean = true,
    val battleChallenges: Boolean = true,
    val achievementAlerts: Boolean = true,
    val flashcardsDue: Boolean = true,
    val dailyStudyReminder: Boolean = true,
    val promotionalDisabled: Boolean = true,
    val reminderHour: Int = 17,
    val reminderMinute: Int = 0,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsageQuota(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayKey: String = "", // yyyy-MM-dd
    val monthKey: String = "", // yyyy-MM
    val aiDoubtsToday: Int = 0,
    val aiQuizzesThisMonth: Int = 0,
    val aiFlashcardsToday: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plan: String = "FREE", // FREE or PRO (server-verified only)
    val status: String = "active", // active, cancelled, expired, test_preview
    val billingCycle: String = "none", // none, monthly, annual
    val renewalDateMillis: Long = 0L,
    val aiQuizzesPerMonthLimit: Int = 3,
    val aiDoubtsPerDayLimit: Int = 5,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isProActive: Boolean
        get() = plan.equals("PRO", ignoreCase = true) && status.equals("active", ignoreCase = true)
}

// ---------------- VERSION 2.0 DOMAIN MODELS ----------------

data class ExamConfig(
    val id: String,
    val name: String,
    val shortCode: String,
    val subtitle: String,
    val subjects: List<String>,
    val questionTypes: List<String>,
    val defaultDurationMinutes: Int,
    val marksPerCorrect: Double,
    val negativeMarkPerWrong: Double,
    val coverageNote: String,
    val accentHex: Long
)

data class MockTestDef(
    val id: String,
    val examId: String,
    val title: String,
    val category: String, // Full Syllabus, Subject-wise, Chapter-wise, Weak-topic, Custom
    val description: String,
    val subjects: List<String>,
    val questionCount: Int,
    val durationMinutes: Int,
    val marksPerCorrect: Double,
    val negativeMarkPerWrong: Double,
    val isPremium: Boolean = false
)

enum class PaletteState(val label: String) {
    NOT_VISITED("Not Visited"),
    VISITED_UNANSWERED("Unanswered"),
    ANSWERED("Answered"),
    MARKED_REVIEW("Review"),
    CURRENT("Current")
}

data class MockSessionResultData(
    val test: MockTestDef,
    val questions: List<QuizQuestion>,
    val answers: Map<Int, Int>,
    val markedForReview: Set<Int>,
    val totalTimeSeconds: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unattemptedCount: Int,
    val positiveMarks: Double,
    val negativeMarks: Double,
    val totalMarks: Double,
    val maxMarks: Double,
    val accuracyPct: Int,
    val subjectStats: List<SubjectMockStat>,
    val weakChapters: List<String>,
    val attemptId: String = ""
)

data class SubjectMockStat(
    val subject: String,
    val attempted: Int,
    val correct: Int,
    val total: Int,
    val accuracyPct: Int
)

data class AdaptiveRecommendation(
    val recommendedDifficulty: String,
    val focusTopic: String,
    val focusSubject: String,
    val reason: String,
    val questions: List<QuizQuestion>
)

data class ExtractedImageQuestion(
    val extractedQuestion: String,
    val subject: String,
    val topic: String,
    val questionType: String,
    val unclear: Boolean,
    val clarityNote: String
)

data class GeneratedFlashcardItem(
    val cardType: String,
    val frontText: String,
    val backText: String,
    val formula: String
)

fun MistakeRecord.toQuizQuestion(): QuizQuestion {
    val safeOptions = if (options.size >= 4) options.take(4) else options + List((4 - options.size).coerceAtLeast(0)) { "Option ${it + 1}" }
    return QuizQuestion(
        id = questionKey.ifBlank { id },
        subjectId = subjectId,
        chapterId = chapterId,
        chapterTitle = chapterTitle,
        topic = topic,
        difficulty = difficulty,
        text = questionText,
        options = safeOptions,
        correctAnswerIndex = correctAnswerIndex.coerceIn(0, 3),
        explanation = explanation,
        formula = formula
    )
}
