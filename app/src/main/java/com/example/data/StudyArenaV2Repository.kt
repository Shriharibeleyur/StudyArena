package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.Flashcard
import com.example.model.FlashcardDeck
import com.example.model.GeneratedFlashcardItem
import com.example.model.MistakeRecord
import com.example.model.MockSessionResultData
import com.example.model.MockTestAttempt
import com.example.model.NotificationPreferences
import com.example.model.QuizQuestion
import com.example.model.RevisionPlan
import com.example.model.RevisionTask
import com.example.model.SubscriptionRecord
import com.example.model.UsageQuota
import com.example.util.OperationType
import com.example.util.SpacedRepetitionEngine
import com.example.util.formatQuotaDateKeys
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

class StudyArenaV2Repository(private val db: FirebaseFirestore) {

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

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }

    // ---------------- STUDYARENA AI CONVERSATIONS ----------------

    fun observeConversations(): Flow<List<AiConversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiConversations"
        emitAll(
            db.collection("users").document(uid).collection("aiConversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    fun observeMessages(conversationId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiConversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("aiConversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { it.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    suspend fun createConversation(title: String, subject: String, targetExam: String, language: String): Result<String> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("aiConversations").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "title" to title.trim().take(100).ifBlank { "Study Chat" },
                "subject" to subject.take(40),
                "targetExam" to targetExam.take(30),
                "language" to language.take(30),
                "messageCount" to 0,
                "lastSnippet" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/aiConversations")
        Result.failure(e)
    }

    suspend fun addAiMessage(
        conversationId: String,
        role: String,
        content: String,
        language: String,
        sourceType: String = "general_ai",
        hasAttachment: Boolean = false,
        attachmentLabel: String = ""
    ): Result<String> = try {
        val uid = requireUserId()
        val convRef = db.collection("users").document(uid).collection("aiConversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val trimmed = content.trim().take(8000)
        msgRef.set(
            mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to role.take(20),
                "content" to trimmed,
                "language" to language.take(30),
                "sourceType" to sourceType.take(30),
                "hasAttachment" to hasAttachment,
                "attachmentLabel" to attachmentLabel.take(120),
                "savedFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        convRef.update(
            mapOf(
                "lastSnippet" to trimmed.take(100),
                "messageCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(msgRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/aiConversations/$conversationId/messages")
        Result.failure(e)
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = try {
        val uid = requireUserId()
        val convRef = db.collection("users").document(uid).collection("aiConversations").document(conversationId)
        val msgs = convRef.collection("messages").get().await()
        for (doc in msgs.documents) doc.reference.delete().await()
        convRef.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/aiConversations/$conversationId")
        Result.failure(e)
    }

    suspend fun clearAllConversations(): Result<Unit> = try {
        val uid = requireUserId()
        val convs = db.collection("users").document(uid).collection("aiConversations").get().await()
        for (doc in convs.documents) {
            val msgs = doc.reference.collection("messages").get().await()
            for (m in msgs.documents) m.reference.delete().await()
            doc.reference.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/aiConversations")
        Result.failure(e)
    }

    // ---------------- MISTAKE NOTEBOOK ----------------

    fun observeMistakes(): Flow<List<MistakeRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/mistakeNotebook"
        emitAll(
            db.collection("users").document(uid).collection("mistakeNotebook")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { it.toObjects(MistakeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    suspend fun recordMistake(question: QuizQuestion, studentAnswerIndex: Int, source: String): Result<Unit> = try {
        val uid = requireUserId()
        val docId = safeDocId(question.id)
        val ref = db.collection("users").document(uid).collection("mistakeNotebook").document(docId)
        val snap = ref.get().await()
        val nextReview = SpacedRepetitionEngine.nextMistakeReviewMillis(0)
        if (snap.exists()) {
            val prevWrong = (snap.getLong("wrongCount") ?: 1L).toInt()
            ref.update(
                mapOf(
                    "studentAnswerIndex" to studentAnswerIndex,
                    "wrongCount" to prevWrong + 1,
                    "correctStreak" to 0,
                    "masteredFlag" to false,
                    "nextReviewAtMillis" to nextReview,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "questionKey" to question.id.take(128),
                    "source" to source.take(30),
                    "subjectId" to question.subjectId.take(40),
                    "chapterId" to question.chapterId.take(100),
                    "chapterTitle" to question.chapterTitle.take(120),
                    "topic" to question.topic.take(120),
                    "difficulty" to question.difficulty.take(30),
                    "questionText" to question.text.take(1200),
                    "options" to question.options.take(4),
                    "studentAnswerIndex" to studentAnswerIndex.coerceIn(-1, 3),
                    "correctAnswerIndex" to question.correctAnswerIndex.coerceIn(0, 3),
                    "explanation" to question.explanation.take(2000),
                    "formula" to question.formula.take(300),
                    "personalNote" to "",
                    "wrongCount" to 1,
                    "correctStreak" to 0,
                    "masteredFlag" to false,
                    "nextReviewAtMillis" to nextReview,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/mistakeNotebook")
        Result.failure(e)
    }

    suspend fun markMistakeResult(mistakeId: String, correct: Boolean, currentStreak: Int): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("mistakeNotebook").document(mistakeId)
        val newStreak = if (correct) currentStreak + 1 else 0
        val mastered = newStreak >= 2
        val nextReview = SpacedRepetitionEngine.nextMistakeReviewMillis(newStreak)
        ref.update(
            mapOf(
                "correctStreak" to newStreak,
                "masteredFlag" to mastered,
                "nextReviewAtMillis" to nextReview,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/mistakeNotebook/$mistakeId")
        Result.failure(e)
    }

    suspend fun updateMistakeNote(mistakeId: String, note: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("mistakeNotebook").document(mistakeId)
            .update(
                mapOf(
                    "personalNote" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/mistakeNotebook/$mistakeId")
        Result.failure(e)
    }

    suspend fun markMistakeMastered(mistakeId: String, mastered: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("mistakeNotebook").document(mistakeId)
            .update(
                mapOf(
                    "masteredFlag" to mastered,
                    "correctStreak" to if (mastered) 2 else 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/mistakeNotebook/$mistakeId")
        Result.failure(e)
    }

    // ---------------- FLASHCARD DECKS & CARDS ----------------

    fun observeFlashcardDecks(): Flow<List<FlashcardDeck>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/flashcardDecks"
        emitAll(
            db.collection("users").document(uid).collection("flashcardDecks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FlashcardDeck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    fun observeFlashcards(deckId: String): Flow<List<Flashcard>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/flashcardDecks/$deckId/cards"
        emitAll(
            db.collection("users").document(uid)
                .collection("flashcardDecks").document(deckId)
                .collection("cards")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(Flashcard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    suspend fun createFlashcardDeck(
        title: String,
        subjectId: String,
        sourceType: String,
        initialCards: List<GeneratedFlashcardItem> = emptyList()
    ): Result<String> = try {
        val uid = requireUserId()
        val deckRef = db.collection("users").document(uid).collection("flashcardDecks").document()
        deckRef.set(
            mapOf(
                "userId" to uid,
                "title" to title.trim().take(100).ifBlank { "Study Deck" },
                "subjectId" to subjectId.take(40),
                "sourceType" to sourceType.take(30),
                "totalCards" to initialCards.size,
                "masteredCards" to 0,
                "dueCards" to initialCards.size,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        initialCards.forEach { card ->
            deckRef.collection("cards").document().set(
                mapOf(
                    "userId" to uid,
                    "deckId" to deckRef.id,
                    "cardType" to card.cardType.take(30),
                    "frontText" to card.frontText.take(600),
                    "backText" to card.backText.take(1200),
                    "formula" to card.formula.take(300),
                    "easeFactor" to 2.5,
                    "intervalDays" to 0,
                    "repetitions" to 0,
                    "nextReviewAtMillis" to System.currentTimeMillis(),
                    "masteredFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(deckRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/flashcardDecks")
        Result.failure(e)
    }

    suspend fun addCardToDeck(deckId: String, front: String, back: String, formula: String, cardType: String): Result<Unit> = try {
        val uid = requireUserId()
        val deckRef = db.collection("users").document(uid).collection("flashcardDecks").document(deckId)
        deckRef.collection("cards").document().set(
            mapOf(
                "userId" to uid,
                "deckId" to deckId,
                "cardType" to cardType.take(30),
                "frontText" to front.trim().take(600),
                "backText" to back.trim().take(1200),
                "formula" to formula.trim().take(300),
                "easeFactor" to 2.5,
                "intervalDays" to 0,
                "repetitions" to 0,
                "nextReviewAtMillis" to System.currentTimeMillis(),
                "masteredFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recountDeck(deckRef)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/flashcardDecks/$deckId/cards")
        Result.failure(e)
    }

    suspend fun reviewFlashcard(deckId: String, card: Flashcard, rating: SpacedRepetitionEngine.Rating): Result<Unit> = try {
        val uid = requireUserId()
        val deckRef = db.collection("users").document(uid).collection("flashcardDecks").document(deckId)
        val cardRef = deckRef.collection("cards").document(card.id)
        val update = SpacedRepetitionEngine.review(card, rating)
        cardRef.update(
            mapOf(
                "easeFactor" to update.easeFactor,
                "intervalDays" to update.intervalDays,
                "repetitions" to update.repetitions,
                "masteredFlag" to update.mastered,
                "nextReviewAtMillis" to update.nextReviewAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recountDeck(deckRef)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/flashcardDecks/$deckId/cards/${card.id}")
        Result.failure(e)
    }

    suspend fun renameDeck(deckId: String, newTitle: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("flashcardDecks").document(deckId)
            .update(mapOf("title" to newTitle.trim().take(100), "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/flashcardDecks/$deckId")
        Result.failure(e)
    }

    suspend fun deleteCard(deckId: String, cardId: String): Result<Unit> = try {
        val uid = requireUserId()
        val deckRef = db.collection("users").document(uid).collection("flashcardDecks").document(deckId)
        deckRef.collection("cards").document(cardId).delete().await()
        recountDeck(deckRef)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/flashcardDecks/$deckId/cards/$cardId")
        Result.failure(e)
    }

    suspend fun deleteDeck(deckId: String): Result<Unit> = try {
        val uid = requireUserId()
        val deckRef = db.collection("users").document(uid).collection("flashcardDecks").document(deckId)
        val cards = deckRef.collection("cards").get().await()
        for (doc in cards.documents) doc.reference.delete().await()
        deckRef.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/flashcardDecks/$deckId")
        Result.failure(e)
    }

    private suspend fun recountDeck(deckRef: com.google.firebase.firestore.DocumentReference) {
        val snap = deckRef.collection("cards").get().await()
        val now = System.currentTimeMillis()
        var mastered = 0
        var due = 0
        for (d in snap.documents) {
            if (d.getBoolean("masteredFlag") == true) mastered += 1
            val nextAt = d.getLong("nextReviewAtMillis") ?: 0L
            if (nextAt <= now) due += 1
        }
        deckRef.update(
            mapOf(
                "totalCards" to snap.size(),
                "masteredCards" to mastered,
                "dueCards" to due,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---------------- REVISION PLAN & TASKS ----------------

    fun observeRevisionPlan(): Flow<RevisionPlan?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/revisionPlans/default"
        emitAll(
            db.collection("users").document(uid).collection("revisionPlans").document("default")
                .snapshots()
                .map { if (it.exists()) it.toObject(RevisionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }
                .catch { handleFlowError(it, OperationType.GET, path, uid); throw it }
        )
    }

    fun observeRevisionTasks(): Flow<List<RevisionTask>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/revisionTasks"
        emitAll(
            db.collection("users").document(uid).collection("revisionTasks")
                .orderBy("dayKey", Query.Direction.ASCENDING)
                .limit(120)
                .snapshots()
                .map { it.toObjects(RevisionTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    suspend fun saveRevisionPlanAndTasks(plan: RevisionPlan, tasks: List<RevisionTask>): Result<Unit> = try {
        val uid = requireUserId()
        val planRef = db.collection("users").document(uid).collection("revisionPlans").document("default")
        planRef.set(
            mapOf(
                "userId" to uid,
                "targetExam" to plan.targetExam.take(30),
                "examDateMillis" to plan.examDateMillis,
                "dailyMinutes" to plan.dailyMinutes.coerceIn(30, 300),
                "breakMinutes" to plan.breakMinutes.coerceIn(0, 45),
                "preferredStartHour" to plan.preferredStartHour.coerceIn(5, 21),
                "availableWeekdays" to plan.availableWeekdays.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) },
                "difficultSubjects" to plan.difficultSubjects.take(6),
                "completedChapters" to plan.completedChapters.take(60),
                "activeFlag" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val taskCol = db.collection("users").document(uid).collection("revisionTasks")
        val existing = taskCol.get().await()
        for (doc in existing.documents) {
            if (doc.getBoolean("completedFlag") != true && doc.getBoolean("manuallyEditedFlag") != true) {
                doc.reference.delete().await()
            }
        }
        tasks.take(60).forEach { t ->
            taskCol.document().set(
                mapOf(
                    "userId" to uid,
                    "planId" to "default",
                    "dayKey" to t.dayKey.take(20),
                    "startTimeLabel" to t.startTimeLabel.take(20),
                    "subjectId" to t.subjectId.take(40),
                    "chapterId" to t.chapterId.take(100),
                    "chapterTitle" to t.chapterTitle.take(140),
                    "taskType" to t.taskType.take(30),
                    "durationMinutes" to t.durationMinutes.coerceIn(5, 180),
                    "priority" to t.priority.take(20),
                    "completedFlag" to false,
                    "manuallyEditedFlag" to false,
                    "intervalDays" to t.intervalDays.coerceIn(1, 60),
                    "notes" to t.notes.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/revisionPlans")
        Result.failure(e)
    }

    suspend fun toggleRevisionTaskDone(taskId: String, done: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("revisionTasks").document(taskId)
            .update(mapOf("completedFlag" to done, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/revisionTasks/$taskId")
        Result.failure(e)
    }

    suspend fun rescheduleRevisionTask(taskId: String, newDayKey: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("revisionTasks").document(taskId)
            .update(
                mapOf(
                    "dayKey" to newDayKey.take(20),
                    "manuallyEditedFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/revisionTasks/$taskId")
        Result.failure(e)
    }

    suspend fun addQuickRevisionTask(task: RevisionTask): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("revisionTasks").document().set(
            mapOf(
                "userId" to uid,
                "planId" to "default",
                "dayKey" to task.dayKey.take(20),
                "startTimeLabel" to task.startTimeLabel.take(20),
                "subjectId" to task.subjectId.take(40),
                "chapterId" to task.chapterId.take(100),
                "chapterTitle" to task.chapterTitle.take(140),
                "taskType" to task.taskType.take(30),
                "durationMinutes" to task.durationMinutes.coerceIn(5, 180),
                "priority" to task.priority.take(20),
                "completedFlag" to false,
                "manuallyEditedFlag" to true,
                "intervalDays" to task.intervalDays.coerceIn(1, 60),
                "notes" to task.notes.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/revisionTasks")
        Result.failure(e)
    }

    // ---------------- MOCK TEST ATTEMPTS ----------------

    fun observeMockAttempts(): Flow<List<MockTestAttempt>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/mockTestAttempts"
        emitAll(
            db.collection("users").document(uid).collection("mockTestAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(MockTestAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleFlowError(it, OperationType.LIST, path, uid); throw it }
        )
    }

    suspend fun recordMockAttempt(result: MockSessionResultData): Result<String> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("mockTestAttempts").document()
        val breakdownMap = result.subjectStats.associate {
            it.subject to "${it.correct}/${it.total} (${it.accuracyPct}%)"
        }
        ref.set(
            mapOf(
                "userId" to uid,
                "examId" to result.test.examId.take(30),
                "testId" to result.test.id.take(80),
                "testTitle" to result.test.title.take(140),
                "category" to result.test.category.take(40),
                "totalQuestions" to result.questions.size,
                "correctCount" to result.correctCount,
                "incorrectCount" to result.incorrectCount,
                "unattemptedCount" to result.unattemptedCount,
                "positiveMarks" to result.positiveMarks,
                "negativeMarks" to result.negativeMarks,
                "totalMarks" to result.totalMarks,
                "maxMarks" to result.maxMarks,
                "accuracyPct" to result.accuracyPct.coerceIn(0, 100),
                "totalTimeSeconds" to result.totalTimeSeconds.coerceIn(0, 36000),
                "subjectBreakdown" to breakdownMap,
                "weakChapters" to result.weakChapters.take(5),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/mockTestAttempts")
        Result.failure(e)
    }

    // ---------------- NOTIFICATION PREFERENCES ----------------

    fun observeNotificationPrefs(): Flow<NotificationPreferences?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notificationPreferences/default"
        emitAll(
            db.collection("users").document(uid).collection("notificationPreferences").document("default")
                .snapshots()
                .map { if (it.exists()) it.toObject(NotificationPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }
                .catch { handleFlowError(it, OperationType.GET, path, uid); throw it }
        )
    }

    suspend fun saveNotificationPrefs(prefs: NotificationPreferences): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("notificationPreferences").document("default").set(
            mapOf(
                "userId" to uid,
                "pushEnabled" to prefs.pushEnabled,
                "pausedFlag" to prefs.pausedFlag,
                "revisionReminders" to prefs.revisionReminders,
                "mockTestAlerts" to prefs.mockTestAlerts,
                "battleChallenges" to prefs.battleChallenges,
                "achievementAlerts" to prefs.achievementAlerts,
                "flashcardsDue" to prefs.flashcardsDue,
                "dailyStudyReminder" to prefs.dailyStudyReminder,
                "promotionalDisabled" to prefs.promotionalDisabled,
                "reminderHour" to prefs.reminderHour.coerceIn(5, 22),
                "reminderMinute" to prefs.reminderMinute.coerceIn(0, 59),
                "quietStartHour" to prefs.quietStartHour.coerceIn(18, 23),
                "quietEndHour" to prefs.quietEndHour.coerceIn(4, 10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/notificationPreferences")
        Result.failure(e)
    }

    // ---------------- USAGE QUOTAS & SUBSCRIPTION READ ----------------

    fun observeUsageQuota(): Flow<UsageQuota?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/usageLimits/current"
        emitAll(
            db.collection("users").document(uid).collection("usageLimits").document("current")
                .snapshots()
                .map { if (it.exists()) it.toObject(UsageQuota::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }
                .catch { handleFlowError(it, OperationType.GET, path, uid); throw it }
        )
    }

    fun observeSubscription(): Flow<SubscriptionRecord?> = flow {
        val uid = requireUserId()
        val path = "subscriptions/$uid"
        emitAll(
            db.collection("subscriptions").document(uid)
                .snapshots()
                .map { if (it.exists()) it.toObject(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }
                .catch {
                    // Unprovisioned subscription doc defaults gracefully to Free tier display
                    emit(null)
                }
        )
    }

    suspend fun incrementUsage(kind: String): Result<Unit> = try {
        val uid = requireUserId()
        val (dayKey, monthKey) = formatQuotaDateKeys()
        val ref = db.collection("users").document(uid).collection("usageLimits").document("current")
        val snap = ref.get().await()
        val prevDay = snap.getString("dayKey").orEmpty()
        val prevMonth = snap.getString("monthKey").orEmpty()
        val doubts = if (prevDay == dayKey) (snap.getLong("aiDoubtsToday") ?: 0L).toInt() else 0
        val quizzes = if (prevMonth == monthKey) (snap.getLong("aiQuizzesThisMonth") ?: 0L).toInt() else 0
        val cards = if (prevDay == dayKey) (snap.getLong("aiFlashcardsToday") ?: 0L).toInt() else 0

        ref.set(
            mapOf(
                "userId" to uid,
                "dayKey" to dayKey,
                "monthKey" to monthKey,
                "aiDoubtsToday" to (doubts + if (kind == "doubt") 1 else 0),
                "aiQuizzesThisMonth" to (quizzes + if (kind == "quiz") 1 else 0),
                "aiFlashcardsToday" to (cards + if (kind == "flashcard") 1 else 0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/usageLimits")
        Result.failure(e)
    }
}
