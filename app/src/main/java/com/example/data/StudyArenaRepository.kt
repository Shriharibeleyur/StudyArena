package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AiQuiz
import com.example.model.AppNotification
import com.example.model.BattleRoom
import com.example.model.LeaderboardEntry
import com.example.model.QuizAttempt
import com.example.model.QuizQuestion
import com.example.model.QuizSessionResult
import com.example.model.SavedQuestion
import com.example.model.TopicPerformance
import com.example.model.UserProfile
import com.example.model.toFirestoreMap
import com.example.util.Gamification
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudyArenaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun safeDocId(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(80).ifBlank { "item_${System.currentTimeMillis()}" }

    // ---------------- USER PROFILE ----------------

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String? = null
    ): Result<UserProfile> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (profile != null) return Result.success(profile)
            }
            val safeName = (displayName ?: auth.currentUser?.displayName ?: "Student")
                .trim().take(40).ifBlank { "Student" }
            val payload = mapOf(
                "userId" to uid,
                "username" to safeName,
                "avatarId" to "avatar-01",
                "academicLevel" to "Class 12 / 2nd PUC",
                "targetExam" to "KCET",
                "subjects" to listOf("Physics", "Chemistry", "Mathematics"),
                "dailyGoalMinutes" to 30,
                "xp" to 0,
                "level" to 1,
                "rank" to "Bronze",
                "totalQuizzes" to 0,
                "totalBattles" to 0,
                "wins" to 0,
                "bestScorePct" to 0,
                "totalCorrect" to 0,
                "totalAttempted" to 0,
                "studyMinutesToday" to 0,
                "streakDays" to 0,
                "onboardingCompleted" to false,
                "publicLeaderboard" to true,
                "darkTheme" to true,
                "notificationsEnabled" to true,
                "reducedMotion" to false,
                "unlockedAchievements" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            syncLeaderboardEntry(uid, safeName, "avatar-01", 0, 1, "Bronze", 0, 0, true)
            Result.success(UserProfile(id = uid, userId = uid, username = safeName))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        username: String,
        avatarId: String,
        academicLevel: String,
        subjects: List<String>,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val safeName = username.trim().take(40).ifBlank { "Student" }
            val safeGoal = dailyGoalMinutes.coerceIn(5, 300)
            val safeSubjects = subjects.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") }.take(6)
            ref.update(
                mapOf(
                    "username" to safeName,
                    "avatarId" to avatarId,
                    "academicLevel" to academicLevel.take(50),
                    "targetExam" to "KCET",
                    "subjects" to safeSubjects,
                    "dailyGoalMinutes" to safeGoal,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val current = ref.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (current != null) {
                syncLeaderboardEntry(
                    uid, safeName, avatarId, current.xp, current.level, current.rank,
                    current.wins, current.totalQuizzes, current.publicLeaderboard
                )
            }
            addNotification(uid, "Welcome to StudyArena!", "Your KCET prep arena is ready. Complete your first quiz to earn 50 XP.", "WELCOME")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val sanitized = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(sanitized).await()
            val updated = ref.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (updated != null) {
                syncLeaderboardEntry(
                    uid, updated.username, updated.avatarId, updated.xp, updated.level,
                    updated.rank, updated.wins, updated.totalQuizzes, updated.publicLeaderboard
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(
        uid: String,
        username: String,
        avatarId: String,
        xp: Int,
        level: Int,
        rank: String,
        wins: Int,
        totalQuizzes: Int,
        publicLeaderboard: Boolean
    ) {
        val lbRef = db.collection("leaderboard").document(uid)
        try {
            if (publicLeaderboard) {
                lbRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to username.take(40).ifBlank { "Student" },
                        "avatarId" to avatarId.take(32),
                        "xp" to xp.coerceAtLeast(0),
                        "level" to level.coerceAtLeast(1),
                        "rank" to rank.take(30),
                        "wins" to wins.coerceAtLeast(0),
                        "totalQuizzes" to totalQuizzes.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                lbRef.delete().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, lbRef.path)
        }
    }

    // ---------------- LEADERBOARD ----------------

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .orderBy("xp", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // ---------------- QUIZ ATTEMPTS & ANALYTICS ----------------

    fun observeQuizAttempts(): Flow<List<QuizAttempt>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/quizAttempts"
        emitAll(
            db.collection("users").document(uid).collection("quizAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(QuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTopicPerformance(): Flow<List<TopicPerformance>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/topicPerformance"
        emitAll(
            db.collection("users").document(uid).collection("topicPerformance")
                .snapshots()
                .map { snap -> snap.toObjects(TopicPerformance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun recordQuizResult(
        result: QuizSessionResult,
        currentProfile: UserProfile?
    ): Result<List<String>> {
        var path = "users/unknown/quizAttempts"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val attemptRef = userRef.collection("quizAttempts").document()
            path = attemptRef.path

            val totalQ = result.config.questions.size.coerceAtLeast(1)
            val attempted = result.correctCount + result.incorrectCount
            val avgTime = if (attempted > 0) result.totalTimeSeconds / attempted else 0

            val attemptPayload = mapOf(
                "userId" to uid,
                "quizTitle" to result.config.title.take(160),
                "subjectId" to result.config.subjectId.take(40),
                "chapterId" to result.config.chapterId.take(100),
                "chapterTitle" to result.config.chapterTitle.take(120),
                "mode" to result.config.mode.name,
                "difficulty" to result.config.difficulty.take(30),
                "totalQuestions" to totalQ,
                "attemptedCount" to attempted,
                "correctCount" to result.correctCount,
                "incorrectCount" to result.incorrectCount,
                "skippedCount" to result.skippedCount,
                "accuracyPct" to result.accuracyPct.coerceIn(0, 100),
                "totalTimeSeconds" to result.totalTimeSeconds.coerceIn(0, 36000),
                "avgTimeSeconds" to avgTime.coerceIn(0, 3600),
                "xpEarned" to result.xpEarned.coerceIn(0, 1000),
                "personalBest" to result.personalBest,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            attemptRef.set(attemptPayload).await()

            // Update topic-level performance
            val topicGroups = result.config.questions.mapIndexed { idx, q ->
                val selected = result.answers[idx]
                Triple(q, selected != null, selected == q.correctAnswerIndex)
            }.groupBy { it.first.topic }

            for ((topicName, entries) in topicGroups) {
                val attemptedInTopic = entries.count { it.second }
                if (attemptedInTopic == 0) continue
                val correctInTopic = entries.count { it.third }
                val sampleQ = entries.first().first
                val topicKey = safeDocId("${sampleQ.subjectId}_$topicName")
                val tRef = userRef.collection("topicPerformance").document(topicKey)
                val existingSnap = tRef.get().await()
                if (existingSnap.exists()) {
                    val prevAttempted = (existingSnap.getLong("attemptedCount") ?: 0L).toInt()
                    val prevCorrect = (existingSnap.getLong("correctCount") ?: 0L).toInt()
                    val prevAcc = (existingSnap.getLong("accuracyPct") ?: 0L).toInt()
                    val newAttempted = prevAttempted + attemptedInTopic
                    val newCorrect = prevCorrect + correctInTopic
                    val newAcc = if (newAttempted > 0) (newCorrect * 100) / newAttempted else 0
                    tRef.update(
                        mapOf(
                            "attemptedCount" to newAttempted,
                            "correctCount" to newCorrect,
                            "previousAccuracyPct" to prevAcc,
                            "accuracyPct" to newAcc.coerceIn(0, 100),
                            "avgTimeSeconds" to avgTime.coerceIn(0, 3600),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val acc = (correctInTopic * 100) / attemptedInTopic
                    tRef.set(
                        mapOf(
                            "userId" to uid,
                            "topicName" to topicName.take(120),
                            "subjectId" to sampleQ.subjectId.take(40),
                            "chapterTitle" to sampleQ.chapterTitle.take(120),
                            "attemptedCount" to attemptedInTopic,
                            "correctCount" to correctInTopic,
                            "accuracyPct" to acc.coerceIn(0, 100),
                            "previousAccuracyPct" to acc.coerceIn(0, 100),
                            "avgTimeSeconds" to avgTime.coerceIn(0, 3600),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Update user XP, rank, achievements
            val profile = currentProfile
                ?: userRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid)

            val addedMinutes = (result.totalTimeSeconds / 60).coerceAtLeast(1)
            val newStudyMinutes = (profile.studyMinutesToday + addedMinutes).coerceAtMost(1440)
            val hitDailyGoal = profile.studyMinutesToday < profile.dailyGoalMinutes &&
                newStudyMinutes >= profile.dailyGoalMinutes
            val bonusDailyXp = if (hitDailyGoal) Gamification.XP_DAILY_GOAL else 0

            val newXp = profile.xp + result.xpEarned + bonusDailyXp
            val newLevel = Gamification.levelForXp(newXp)
            val newRank = Gamification.rankForXp(newXp).name
            val newTotalQuizzes = profile.totalQuizzes + 1
            val newTotalAttempted = profile.totalAttempted + attempted
            val newTotalCorrect = profile.totalCorrect + result.correctCount
            val newBest = maxOf(profile.bestScorePct, result.accuracyPct)
            val overallAcc = if (newTotalAttempted > 0) (newTotalCorrect * 100) / newTotalAttempted else 0

            val unlocked = profile.unlockedAchievements.toMutableSet()
            val newlyUnlocked = mutableListOf<String>()
            fun unlock(id: String) {
                if (unlocked.add(id)) newlyUnlocked.add(id)
            }
            if (newTotalQuizzes >= 1) unlock("first_quiz")
            if (result.accuracyPct == 100) unlock("perfect_score")
            if (newStudyMinutes >= profile.dailyGoalMinutes) unlock("consistent_learner")
            if (newTotalAttempted >= 20 && overallAcc >= 85) unlock("accuracy_expert")
            if (result.config.subjectId.equals("Physics", true) && result.accuracyPct >= 70) unlock("physics_pro")
            if (result.config.subjectId.equals("Chemistry", true) && result.accuracyPct >= 70) unlock("chemistry_champion")
            if (result.config.subjectId.equals("Mathematics", true) && result.accuracyPct >= 70) unlock("maths_master")

            userRef.update(
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "rank" to newRank,
                    "totalQuizzes" to newTotalQuizzes,
                    "totalAttempted" to newTotalAttempted,
                    "totalCorrect" to newTotalCorrect,
                    "bestScorePct" to newBest,
                    "studyMinutesToday" to newStudyMinutes,
                    "streakDays" to profile.streakDays.coerceAtLeast(1),
                    "unlockedAchievements" to unlocked.toList().take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(
                uid, profile.username, profile.avatarId, newXp, newLevel,
                newRank, profile.wins, newTotalQuizzes, profile.publicLeaderboard
            )

            if (newlyUnlocked.isNotEmpty()) {
                val titles = newlyUnlocked.mapNotNull { id -> Gamification.achievements.firstOrNull { it.id == id }?.title }
                addNotification(uid, "Achievement Unlocked!", "You earned: ${titles.joinToString(", ")}", "ACHIEVEMENT")
            }

            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- SAVED / BOOKMARKED QUESTIONS ----------------

    fun observeSavedQuestions(): Flow<List<SavedQuestion>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/savedQuestions"
        emitAll(
            db.collection("users").document(uid).collection("savedQuestions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(SavedQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun toggleBookmark(question: QuizQuestion, currentlySaved: Boolean): Result<Boolean> {
        var path = "users/unknown/savedQuestions"
        return try {
            val uid = requireUserId()
            val qDocId = safeDocId(question.id)
            val ref = db.collection("users").document(uid).collection("savedQuestions").document(qDocId)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "questionKey" to question.id.take(128),
                    "subjectId" to question.subjectId.take(40),
                    "chapterTitle" to question.chapterTitle.take(120),
                    "topic" to question.topic.take(120),
                    "difficulty" to question.difficulty.take(30),
                    "questionText" to question.text.take(1200),
                    "options" to question.options.take(4),
                    "correctAnswerIndex" to question.correctAnswerIndex.coerceIn(0, 3),
                    "explanation" to question.explanation.take(2000),
                    "formula" to question.formula.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- AI GENERATED QUIZZES ----------------

    fun observeAiQuizzes(): Flow<List<AiQuiz>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiQuizzes"
        emitAll(
            db.collection("users").document(uid).collection("aiQuizzes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(AiQuiz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveAiQuiz(
        title: String,
        subject: String,
        chapter: String,
        difficulty: String,
        targetExam: String,
        language: String,
        timePerQuestionSec: Int,
        sourceFileName: String,
        questions: List<QuizQuestion>
    ): Result<String> {
        var path = "users/unknown/aiQuizzes"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("aiQuizzes").document()
            path = ref.path
            val safeQuestions = questions.take(30).map { it.toFirestoreMap() }
            require(safeQuestions.isNotEmpty()) { "Quiz must have at least one question." }
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(160).ifBlank { "AI Study Quiz" },
                "subject" to subject.take(50),
                "chapter" to chapter.take(120),
                "difficulty" to difficulty.take(30),
                "targetExam" to targetExam.take(30),
                "language" to language.take(30),
                "timePerQuestionSec" to timePerQuestionSec.coerceIn(0, 300),
                "questionCount" to safeQuestions.size,
                "sourceFileName" to sourceFileName.take(200),
                "questions" to safeQuestions,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiQuiz(quizId: String): Result<Unit> {
        var path = "users/unknown/aiQuizzes/$quizId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("aiQuizzes").document(quizId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllAiQuizzes(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("aiQuizzes")
            val docs = col.get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/aiQuizzes")
            Result.failure(e)
        }
    }

    // ---------------- NOTIFICATIONS & REPORTS ----------------

    fun observeNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private suspend fun addNotification(uid: String, title: String, body: String, type: String) {
        val ref = db.collection("users").document(uid).collection("notifications").document()
        try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(120),
                    "body" to body.take(500),
                    "type" to type.take(30),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notificationId)
            path = ref.path
            ref.update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(category: String, referenceId: String, description: String): Result<Unit> {
        var path = "users/unknown/reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.take(50),
                    "referenceId" to referenceId.take(128),
                    "description" to description.trim().take(1000).ifBlank { "No details provided" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---------------- BATTLE ARENA (REAL-TIME 1v1 FIRESTORE) ----------------

    fun observeBattleHistory(): Flow<List<BattleRoom>> = flow {
        val uid = requireUserId()
        val path = "battleRooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BattleRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBattleRoom(roomId: String): Flow<BattleRoom?> = flow {
        val uid = requireUserId()
        val path = "battleRooms/$roomId"
        emitAll(
            db.collection("battleRooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BattleRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun createBattleRoom(
        profile: UserProfile,
        subjectId: String,
        chapterId: String,
        chapterTitle: String,
        difficulty: String,
        questionCount: Int,
        timePerQuestionSec: Int,
        customQuestions: List<QuizQuestion>? = null
    ): Result<BattleRoom> {
        var path = "battleRooms"
        return try {
            val uid = requireUserId()
            val questions = if (!customQuestions.isNullOrEmpty()) {
                customQuestions.take(questionCount.coerceIn(1, 30))
            } else if (chapterId.isNotBlank()) {
                val chapterQs = QuestionBank.questionsForChapter(chapterId, difficulty)
                if (chapterQs.size >= questionCount) chapterQs.shuffled().take(questionCount)
                else (chapterQs + QuestionBank.questionsForSubject(subjectId, questionCount)).distinctBy { it.id }.take(questionCount)
            } else {
                QuestionBank.questionsForSubject(subjectId, questionCount, difficulty)
            }
            require(questions.isNotEmpty()) { "No questions available for this battle configuration." }

            val code = Gamification.generateRoomCode()
            val token = UUID.randomUUID().toString().replace("-", "").take(16)
            val docRef = db.collection("battleRooms").document()
            path = docRef.path

            val payload = mapOf(
                "roomCode" to code,
                "inviteToken" to token,
                "hostId" to uid,
                "hostName" to profile.username.take(40).ifBlank { "Host" },
                "hostAvatar" to profile.avatarId.take(32),
                "guestId" to "",
                "guestName" to "",
                "guestAvatar" to "",
                "memberUids" to listOf(uid),
                "status" to "WAITING",
                "subjectId" to subjectId.take(40),
                "chapterId" to chapterId.take(100),
                "chapterTitle" to chapterTitle.ifBlank { "$subjectId Mixed" }.take(120),
                "difficulty" to difficulty.take(30),
                "questionCount" to questions.size,
                "timePerQuestionSec" to timePerQuestionSec.coerceIn(10, 180),
                "currentQuestionIndex" to 0,
                "hostReady" to false,
                "guestReady" to false,
                "hostScore" to 0,
                "guestScore" to 0,
                "hostCorrect" to 0,
                "guestCorrect" to 0,
                "hostAnsweredIndex" to -1,
                "guestAnsweredIndex" to -1,
                "hostTotalTimeMs" to 0L,
                "guestTotalTimeMs" to 0L,
                "questions" to questions.map { it.toFirestoreMap() },
                "winnerId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(BattleRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: BattleRoom(id = docRef.id, roomCode = code, inviteToken = token, hostId = uid, hostName = profile.username)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinBattleByCode(codeOrToken: String, profile: UserProfile): Result<String> {
        val cleaned = codeOrToken.trim()
            .substringAfterLast("/challenge/")
            .substringAfterLast("token=")
            .trim()
        val upperCode = cleaned.uppercase()
        return try {
            val uid = requireUserId()
            // Try matching 6-char roomCode first
            val querySnap = db.collection("battleRooms")
                .whereEqualTo("status", "WAITING")
                .whereEqualTo("roomCode", upperCode)
                .limit(1)
                .get()
                .await()

            val targetDoc = querySnap.documents.firstOrNull() ?: run {
                // Fallback: try inviteToken match
                val tokenSnap = db.collection("battleRooms")
                    .whereEqualTo("status", "WAITING")
                    .whereEqualTo("inviteToken", cleaned)
                    .limit(1)
                    .get()
                    .await()
                tokenSnap.documents.firstOrNull()
            } ?: return Result.failure(IllegalArgumentException("No active battle room found for '$cleaned'. It may have expired or already started."))

            val room = targetDoc.toObject(BattleRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Unable to read room details."))

            if (room.hostId == uid || room.guestId == uid) {
                return Result.success(targetDoc.id)
            }
            if (room.guestId.isNotBlank()) {
                return Result.failure(IllegalStateException("This battle room is already full."))
            }

            targetDoc.reference.update(
                mapOf(
                    "guestId" to uid,
                    "guestName" to profile.username.take(40).ifBlank { "Challenger" },
                    "guestAvatar" to profile.avatarId.take(32),
                    "memberUids" to listOf(room.hostId, uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(targetDoc.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "battleRooms")
            Result.failure(e)
        }
    }

    suspend fun updateBattleRoom(roomId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "battleRooms/$roomId"
        return try {
            requireUserId()
            val ref = db.collection("battleRooms").document(roomId)
            path = ref.path
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordBattleOutcome(room: BattleRoom, currentProfile: UserProfile?): Result<Unit> {
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val profile = currentProfile
                ?: userRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(Unit)

            val won = room.winnerId == uid
            val earnedXp = if (won) Gamification.XP_WIN_BATTLE else 25
            val newXp = profile.xp + earnedXp
            val newLevel = Gamification.levelForXp(newXp)
            val newRank = Gamification.rankForXp(newXp).name
            val newWins = profile.wins + (if (won) 1 else 0)
            val newBattles = profile.totalBattles + 1
            val unlocked = profile.unlockedAchievements.toMutableSet()
            if (won) unlocked.add("first_victory")

            userRef.update(
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "rank" to newRank,
                    "totalBattles" to newBattles,
                    "wins" to newWins,
                    "unlockedAchievements" to unlocked.toList().take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntry(
                uid, profile.username, profile.avatarId, newXp, newLevel,
                newRank, newWins, profile.totalQuizzes, profile.publicLeaderboard
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/battleOutcome")
            Result.failure(e)
        }
    }

    suspend fun deleteUserData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val subs = listOf(
                "quizAttempts", "savedQuestions", "topicPerformance", "aiQuizzes",
                "notifications", "reports", "mistakeNotebook", "revisionPlans",
                "revisionTasks", "mockTestAttempts", "notificationPreferences", "usageLimits"
            )
            for (sub in subs) {
                val snap = userRef.collection(sub).get().await()
                for (doc in snap.documents) doc.reference.delete().await()
            }
            val convSnap = userRef.collection("aiConversations").get().await()
            for (doc in convSnap.documents) {
                val msgs = doc.reference.collection("messages").get().await()
                for (m in msgs.documents) m.reference.delete().await()
                doc.reference.delete().await()
            }
            val deckSnap = userRef.collection("flashcardDecks").get().await()
            for (doc in deckSnap.documents) {
                val cards = doc.reference.collection("cards").get().await()
                for (c in cards.documents) c.reference.delete().await()
                doc.reference.delete().await()
            }
            db.collection("leaderboard").document(uid).delete().await()
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users")
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
