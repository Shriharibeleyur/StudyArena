package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- FIRESTORE DATA MODELS ----------------

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Student",
    val avatarId: String = "avatar-01",
    val academicLevel: String = "Class 12 / 2nd PUC",
    val targetExam: String = "KCET",
    val subjects: List<String> = listOf("Physics", "Chemistry", "Mathematics"),
    val dailyGoalMinutes: Int = 30,
    val xp: Int = 0,
    val level: Int = 1,
    val rank: String = "Bronze",
    val totalQuizzes: Int = 0,
    val totalBattles: Int = 0,
    val wins: Int = 0,
    val bestScorePct: Int = 0,
    val totalCorrect: Int = 0,
    val totalAttempted: Int = 0,
    val studyMinutesToday: Int = 0,
    val streakDays: Int = 0,
    val onboardingCompleted: Boolean = false,
    val publicLeaderboard: Boolean = true,
    val darkTheme: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val unlockedAchievements: List<String> = emptyList(),
    val selectedExams: List<String> = listOf("KCET"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPct: Int
        get() = if (totalAttempted > 0) (totalCorrect * 100) / totalAttempted else 0

    val winRatePct: Int
        get() = if (totalBattles > 0) (wins * 100) / totalBattles else 0
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Student",
    val avatarId: String = "avatar-01",
    val xp: Int = 0,
    val level: Int = 1,
    val rank: String = "Bronze",
    val wins: Int = 0,
    val totalQuizzes: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizTitle: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val mode: String = "Practice",
    val difficulty: String = "Mixed",
    val totalQuestions: Int = 0,
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val skippedCount: Int = 0,
    val accuracyPct: Int = 0,
    val totalTimeSeconds: Int = 0,
    val avgTimeSeconds: Int = 0,
    val xpEarned: Int = 0,
    val personalBest: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionKey: String = "",
    val subjectId: String = "",
    val chapterTitle: String = "",
    val topic: String = "",
    val difficulty: String = "Medium",
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswerIndex: Int = 0,
    val explanation: String = "",
    val formula: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopicPerformance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicName: String = "",
    val subjectId: String = "",
    val chapterTitle: String = "",
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val accuracyPct: Int = 0,
    val previousAccuracyPct: Int = 0,
    val avgTimeSeconds: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "INFO",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiQuizQuestionMap(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctAnswerIndex: Int = 0,
    val explanation: String = "",
    val difficulty: String = "Medium",
    val topic: String = "",
    val formula: String = "",
    val sourcePage: Int = 0
)

@Keep
@IgnoreExtraProperties
data class AiQuiz(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Generated Quiz",
    val subject: String = "Physics",
    val chapter: String = "Custom PDF",
    val difficulty: String = "Medium",
    val targetExam: String = "KCET",
    val language: String = "English",
    val timePerQuestionSec: Int = 60,
    val questionCount: Int = 0,
    val sourceFileName: String = "",
    val questions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BattleRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val inviteToken: String = "",
    val hostId: String = "",
    val hostName: String = "Host",
    val hostAvatar: String = "avatar-01",
    val guestId: String = "",
    val guestName: String = "",
    val guestAvatar: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = "WAITING", // WAITING, COUNTDOWN, IN_PROGRESS, FINISHED, CANCELLED
    val subjectId: String = "Physics",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val difficulty: String = "Mixed",
    val questionCount: Int = 5,
    val timePerQuestionSec: Int = 30,
    val currentQuestionIndex: Int = 0,
    val hostReady: Boolean = false,
    val guestReady: Boolean = false,
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val hostCorrect: Int = 0,
    val guestCorrect: Int = 0,
    val hostAnsweredIndex: Int = -1,
    val guestAnsweredIndex: Int = -1,
    val hostTotalTimeMs: Long = 0L,
    val guestTotalTimeMs: Long = 0L,
    val questions: List<Map<String, Any>> = emptyList(),
    val winnerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val questionStartedAt: Timestamp? = null
)

// ---------------- DOMAIN / CURRICULUM MODELS ----------------

enum class QuizMode(val label: String) {
    PRACTICE("Practice Mode"),
    TIMED("Timed Mode")
}

data class QuizQuestion(
    val id: String,
    val subjectId: String,
    val chapterId: String,
    val chapterTitle: String,
    val topic: String,
    val difficulty: String, // Easy, Medium, Hard
    val text: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String,
    val formula: String = "",
    val sourcePage: Int? = null
)

data class ChapterInfo(
    val id: String,
    val subjectId: String,
    val title: String,
    val classLevel: Int, // 11 or 12
    val difficulty: String,
    val summary: String
)

data class SubjectInfo(
    val id: String,
    val name: String,
    val shortCode: String,
    val tagline: String,
    val chapters: List<ChapterInfo>
)

data class QuizSessionConfig(
    val title: String,
    val subjectId: String,
    val chapterId: String,
    val chapterTitle: String,
    val difficulty: String,
    val mode: QuizMode,
    val timePerQuestionSec: Int, // 0 = no timer
    val questions: List<QuizQuestion>
)

data class QuizSessionResult(
    val config: QuizSessionConfig,
    val answers: Map<Int, Int>, // questionIndex -> selectedOptionIndex
    val totalTimeSeconds: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val skippedCount: Int,
    val accuracyPct: Int,
    val xpEarned: Int,
    val personalBest: Boolean,
    val newlyUnlockedAchievements: List<String> = emptyList()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun QuizQuestion.toFirestoreMap(): Map<String, Any> = buildMap {
    put("id", id)
    put("subjectId", subjectId)
    put("chapterId", chapterId)
    put("chapterTitle", chapterTitle)
    put("topic", topic)
    put("difficulty", difficulty)
    put("text", text)
    put("options", options)
    put("correctAnswerIndex", correctAnswerIndex)
    put("explanation", explanation)
    if (formula.isNotBlank()) put("formula", formula)
    if (sourcePage != null) put("sourcePage", sourcePage)
}

fun quizQuestionFromMap(map: Map<String, Any>, fallbackIndex: Int = 0): QuizQuestion {
    val rawOptions = (map["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
    val paddedOptions = if (rawOptions.size >= 4) rawOptions.take(4) else rawOptions + List(4 - rawOptions.size) { "Option ${it + 1}" }
    return QuizQuestion(
        id = (map["id"] as? String).orEmpty().ifBlank { "q_$fallbackIndex" },
        subjectId = (map["subjectId"] as? String).orEmpty().ifBlank { "Physics" },
        chapterId = (map["chapterId"] as? String).orEmpty(),
        chapterTitle = (map["chapterTitle"] as? String).orEmpty(),
        topic = (map["topic"] as? String).orEmpty().ifBlank { "General" },
        difficulty = (map["difficulty"] as? String).orEmpty().ifBlank { "Medium" },
        text = (map["text"] as? String ?: map["question"] as? String).orEmpty(),
        options = paddedOptions,
        correctAnswerIndex = ((map["correctAnswerIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
        explanation = (map["explanation"] as? String).orEmpty(),
        formula = (map["formula"] as? String).orEmpty(),
        sourcePage = (map["sourcePage"] as? Number)?.toInt()?.takeIf { it > 0 }
    )
}
