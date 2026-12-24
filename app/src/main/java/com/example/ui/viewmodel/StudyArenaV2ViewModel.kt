package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudyArenaAiV2Service
import com.example.data.StudyArenaV2Repository
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.ExtractedImageQuestion
import com.example.model.Flashcard
import com.example.model.FlashcardDeck
import com.example.model.MistakeRecord
import com.example.model.MockSessionResultData
import com.example.model.MockTestAttempt
import com.example.model.MockTestDef
import com.example.model.NotificationPreferences
import com.example.model.QuizQuestion
import com.example.model.RevisionPlan
import com.example.model.RevisionTask
import com.example.model.SubscriptionRecord
import com.example.model.TopicPerformance
import com.example.model.UiState
import com.example.model.UsageQuota
import com.example.util.RevisionScheduler
import com.example.util.SpacedRepetitionEngine
import com.example.util.formatQuotaDateKeys
import com.example.util.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyArenaV2ViewModel(
    private val repo: StudyArenaV2Repository,
    private val aiService: StudyArenaAiV2Service = StudyArenaAiV2Service(),
    private val onToast: (String) -> Unit
) : ViewModel() {

    private fun unwrapError(error: Throwable, fallback: String): UiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        return UiState.Error(friendlyFirestoreMessage(fsError ?: error, fallback))
    }

    val conversationsState: StateFlow<UiState<List<AiConversation>>> = repo.observeConversations()
        .map<List<AiConversation>, UiState<List<AiConversation>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load AI conversations")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val mistakesState: StateFlow<UiState<List<MistakeRecord>>> = repo.observeMistakes()
        .map<List<MistakeRecord>, UiState<List<MistakeRecord>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load mistake notebook")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val decksState: StateFlow<UiState<List<FlashcardDeck>>> = repo.observeFlashcardDecks()
        .map<List<FlashcardDeck>, UiState<List<FlashcardDeck>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load flashcard decks")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val revisionPlanState: StateFlow<UiState<RevisionPlan?>> = repo.observeRevisionPlan()
        .map<RevisionPlan?, UiState<RevisionPlan?>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load revision plan")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val revisionTasksState: StateFlow<UiState<List<RevisionTask>>> = repo.observeRevisionTasks()
        .map<List<RevisionTask>, UiState<List<RevisionTask>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load revision tasks")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val mockAttemptsState: StateFlow<UiState<List<MockTestAttempt>>> = repo.observeMockAttempts()
        .map<List<MockTestAttempt>, UiState<List<MockTestAttempt>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load mock attempts")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val notificationPrefsState: StateFlow<UiState<NotificationPreferences?>> = repo.observeNotificationPrefs()
        .map<NotificationPreferences?, UiState<NotificationPreferences?>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load notification preferences")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val usageQuotaState: StateFlow<UiState<UsageQuota?>> = repo.observeUsageQuota()
        .map<UsageQuota?, UiState<UsageQuota?>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load usage quota")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val subscriptionState: StateFlow<SubscriptionRecord?> = repo.observeSubscription()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    // Active AI Tutor conversation state
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val activeMessages: StateFlow<List<AiMessage>> = _activeMessages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _tutorLoading = MutableStateFlow(false)
    val tutorLoading: StateFlow<Boolean> = _tutorLoading.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private val _extractedImage = MutableStateFlow<ExtractedImageQuestion?>(null)
    val extractedImage: StateFlow<ExtractedImageQuestion?> = _extractedImage.asStateFlow()

    private val _extractingImage = MutableStateFlow(false)
    val extractingImage: StateFlow<Boolean> = _extractingImage.asStateFlow()

    // Flashcards generation state
    private val _generatingFlashcards = MutableStateFlow(false)
    val generatingFlashcards: StateFlow<Boolean> = _generatingFlashcards.asStateFlow()

    // Insights state
    private val _aiInsights = MutableStateFlow<List<String>>(emptyList())
    val aiInsights: StateFlow<List<String>> = _aiInsights.asStateFlow()

    private val _insightsLoading = MutableStateFlow(false)
    val insightsLoading: StateFlow<Boolean> = _insightsLoading.asStateFlow()

    private val _insightsError = MutableStateFlow<String?>(null)
    val insightsError: StateFlow<String?> = _insightsError.asStateFlow()

    // Mock test active session & result
    private val _selectedMockTest = MutableStateFlow<MockTestDef?>(null)
    val selectedMockTest: StateFlow<MockTestDef?> = _selectedMockTest.asStateFlow()

    private val _activeMockQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val activeMockQuestions: StateFlow<List<QuizQuestion>> = _activeMockQuestions.asStateFlow()

    private val _lastMockResult = MutableStateFlow<MockSessionResultData?>(null)
    val lastMockResult: StateFlow<MockSessionResultData?> = _lastMockResult.asStateFlow()

    // Pending prefill for StudyArena AI
    private val _pendingTutorPrompt = MutableStateFlow<String?>(null)
    val pendingTutorPrompt: StateFlow<String?> = _pendingTutorPrompt.asStateFlow()

    private var messagesJob: Job? = null

    fun observeDeckCards(deckId: String) = repo.observeFlashcards(deckId)
        .map<List<Flashcard>, UiState<List<Flashcard>>> { UiState.Success(it) }
        .catch { emit(unwrapError(it, "Unable to load cards")) }

    fun openConversation(conversationId: String?) {
        messagesJob?.cancel()
        _activeConversationId.value = conversationId
        _tutorError.value = null
        _streamingReply.value = null
        if (conversationId.isNullOrBlank()) {
            _activeMessages.value = emptyList()
            return
        }
        messagesJob = viewModelScope.launch {
            repo.observeMessages(conversationId)
                .catch { _tutorError.value = friendlyFirestoreMessage(it, "Could not sync messages.") }
                .collect { _activeMessages.value = it }
        }
    }

    fun startNewConversation() {
        openConversation(null)
        _extractedImage.value = null
    }

    fun consumePendingTutorPrompt(): String? {
        val v = _pendingTutorPrompt.value
        _pendingTutorPrompt.value = null
        return v
    }

    fun queueTutorPrompt(prompt: String) {
        _pendingTutorPrompt.value = prompt
    }

    fun clearExtractedImage() { _extractedImage.value = null }
    fun clearTutorError() { _tutorError.value = null }

    fun currentDailyDoubtCount(): Int {
        val (today, _) = formatQuotaDateKeys()
        val q = (usageQuotaState.value as? UiState.Success)?.data ?: return 0
        return if (q.dayKey == today) q.aiDoubtsToday else 0
    }

    fun currentDailyDoubtLimit(): Int {
        val sub = subscriptionState.value
        return if (sub?.isProActive == true) sub.aiDoubtsPerDayLimit.coerceAtLeast(30) else 5
    }

    fun currentMonthlyQuizCount(): Int {
        val (_, month) = formatQuotaDateKeys()
        val q = (usageQuotaState.value as? UiState.Success)?.data ?: return 0
        return if (q.monthKey == month) q.aiQuizzesThisMonth else 0
    }

    fun currentMonthlyQuizLimit(): Int {
        val sub = subscriptionState.value
        return if (sub?.isProActive == true) sub.aiQuizzesPerMonthLimit.coerceAtLeast(30) else 3
    }

    fun extractQuestionFromImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _extractingImage.value = true
            _tutorError.value = null
            aiService.analyzeQuestionImage(bitmap)
                .onSuccess { _extractedImage.value = it }
                .onFailure { _tutorError.value = it.localizedMessage ?: "Failed to read image." }
            _extractingImage.value = false
        }
    }

    fun sendDoubt(
        text: String,
        subject: String,
        targetExam: String,
        language: String,
        pdfBytes: ByteArray? = null,
        imageBitmap: Bitmap? = null,
        attachmentLabel: String = "",
        actionHint: String? = null
    ) {
        val clean = text.trim()
        if (clean.isBlank() && imageBitmap == null && pdfBytes == null) return
        val used = currentDailyDoubtCount()
        val limit = currentDailyDoubtLimit()
        if (used >= limit) {
            _tutorError.value = "Daily AI doubt limit reached ($used/$limit). Come back tomorrow or check StudyArena Pro."
            return
        }

        viewModelScope.launch {
            _tutorLoading.value = true
            _tutorError.value = null
            _streamingReply.value = ""

            var convId = _activeConversationId.value
            if (convId.isNullOrBlank()) {
                val created = repo.createConversation(
                    title = clean.take(48).ifBlank { "Image Question" },
                    subject = subject,
                    targetExam = targetExam,
                    language = language
                )
                convId = created.getOrNull()
                if (convId == null) {
                    _tutorError.value = friendlyFirestoreMessage(created.exceptionOrNull() ?: Exception(), "Could not start chat.")
                    _tutorLoading.value = false
                    _streamingReply.value = null
                    return@launch
                }
                openConversation(convId)
            }

            val sourceType = when {
                pdfBytes != null -> "uploaded_pdf"
                imageBitmap != null -> "question_image"
                else -> "general_ai"
            }

            repo.addAiMessage(
                conversationId = convId,
                role = "user",
                content = clean.ifBlank { "Please solve the attached question." },
                language = language,
                sourceType = sourceType,
                hasAttachment = pdfBytes != null || imageBitmap != null,
                attachmentLabel = attachmentLabel
            )

            try {
                var finalReply = ""
                aiService.streamDoubtReply(
                    history = _activeMessages.value,
                    userQuestion = clean.ifBlank { "Please solve the attached question carefully." },
                    targetExam = targetExam,
                    subject = subject,
                    language = language,
                    pdfBytes = pdfBytes,
                    imageBitmap = imageBitmap,
                    actionHint = actionHint
                ).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }
                _streamingReply.value = null
                if (finalReply.isNotBlank()) {
                    repo.addAiMessage(
                        conversationId = convId,
                        role = "assistant",
                        content = finalReply,
                        language = language,
                        sourceType = sourceType
                    )
                    repo.incrementUsage("doubt")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _streamingReply.value = null
                _tutorError.value = e.localizedMessage ?: "StudyArena AI could not respond right now."
            } finally {
                _tutorLoading.value = false
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) startNewConversation()
            repo.deleteConversation(conversationId)
                .onSuccess { onToast("Conversation deleted.") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not delete conversation.")) }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            startNewConversation()
            repo.clearAllConversations()
                .onSuccess { onToast("All conversations cleared.") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not clear history.")) }
        }
    }

    // ---------------- MISTAKE NOTEBOOK ----------------

    fun captureQuizMistakes(questions: List<QuizQuestion>, answers: Map<Int, Int>, source: String) {
        viewModelScope.launch {
            questions.forEachIndexed { idx, q ->
                val chosen = answers[idx]
                if (chosen != null && chosen != q.correctAnswerIndex) {
                    repo.recordMistake(q, chosen, source)
                }
            }
        }
    }

    fun markMistakeAttempt(record: MistakeRecord, correct: Boolean) {
        viewModelScope.launch {
            repo.markMistakeResult(record.id, correct, record.correctStreak)
                .onSuccess {
                    onToast(if (correct) "Great! Progress recorded." else "Kept in review queue.")
                }
        }
    }

    fun saveMistakeNote(mistakeId: String, note: String) {
        viewModelScope.launch {
            repo.updateMistakeNote(mistakeId, note)
                .onSuccess { onToast("Note saved.") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not save note.")) }
        }
    }

    fun toggleMistakeMastered(mistakeId: String, mastered: Boolean) {
        viewModelScope.launch {
            repo.markMistakeMastered(mistakeId, mastered)
                .onSuccess { onToast(if (mastered) "Marked as mastered!" else "Returned to review queue.") }
        }
    }

    // ---------------- FLASHCARDS ----------------

    fun createDeck(title: String, subjectId: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.createFlashcardDeck(title, subjectId, "manual")
                .onSuccess { id -> onToast("Deck created!"); onCreated(id) }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not create deck.")) }
        }
    }

    fun generateAiFlashcardDeck(
        title: String,
        subject: String,
        targetExam: String,
        sourceText: String,
        cardCount: Int,
        pdfBytes: ByteArray? = null,
        onCreated: (String) -> Unit = {}
    ) {
        if (sourceText.trim().length < 20 && pdfBytes == null) {
            onToast("Add at least 20 characters of notes or attach a PDF.")
            return
        }
        viewModelScope.launch {
            _generatingFlashcards.value = true
            val gen = aiService.generateFlashcards(sourceText, subject, targetExam, cardCount, pdfBytes)
            gen.onSuccess { cards ->
                repo.createFlashcardDeck(title, subject, if (pdfBytes != null) "pdf" else "ai_notes", cards)
                    .onSuccess { id ->
                        repo.incrementUsage("flashcard")
                        onToast("Generated ${cards.size} flashcards!")
                        onCreated(id)
                    }
                    .onFailure { onToast(friendlyFirestoreMessage(it, "Could not save flashcard deck.")) }
            }.onFailure {
                onToast(it.localizedMessage ?: "Flashcard generation failed.")
            }
            _generatingFlashcards.value = false
        }
    }

    fun addManualCard(deckId: String, front: String, back: String, formula: String, cardType: String) {
        if (front.isBlank() || back.isBlank()) {
            onToast("Enter both front and back text.")
            return
        }
        viewModelScope.launch {
            repo.addCardToDeck(deckId, front, back, formula, cardType)
                .onSuccess { onToast("Card added!") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not add card.")) }
        }
    }

    fun reviewCard(deckId: String, card: Flashcard, rating: SpacedRepetitionEngine.Rating) {
        viewModelScope.launch {
            repo.reviewFlashcard(deckId, card, rating)
        }
    }

    fun renameDeck(deckId: String, title: String) {
        viewModelScope.launch {
            repo.renameDeck(deckId, title)
                .onSuccess { onToast("Deck renamed.") }
        }
    }

    fun deleteCard(deckId: String, cardId: String) {
        viewModelScope.launch {
            repo.deleteCard(deckId, cardId)
                .onSuccess { onToast("Card deleted.") }
        }
    }

    fun deleteDeck(deckId: String) {
        viewModelScope.launch {
            repo.deleteDeck(deckId)
                .onSuccess { onToast("Deck deleted.") }
        }
    }

    // ---------------- REVISION PLANNER ----------------

    fun saveAndGenerateRevisionPlan(
        plan: RevisionPlan,
        weakTopics: List<TopicPerformance>,
        dueMistakesCount: Int,
        dueFlashcardsCount: Int
    ) {
        viewModelScope.launch {
            val tasks = RevisionScheduler.generatePlanTasks(plan, weakTopics, dueMistakesCount, dueFlashcardsCount)
            repo.saveRevisionPlanAndTasks(plan, tasks)
                .onSuccess { onToast("Personalized 7-day plan created (${tasks.size} blocks)!") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not save revision plan.")) }
        }
    }

    fun rebalanceMissedTasks(existingTasks: List<RevisionTask>) {
        viewModelScope.launch {
            val moves = RevisionScheduler.rebalanceMissedTasks(existingTasks)
            if (moves.isEmpty()) {
                onToast("All caught up — no overdue tasks to rebalance.")
                return@launch
            }
            for ((taskId, newDay) in moves) {
                repo.rescheduleRevisionTask(taskId, newDay)
            }
            onToast("Rebalanced ${moves.size} pending task(s) across upcoming days.")
        }
    }

    fun toggleTaskDone(taskId: String, done: Boolean) {
        viewModelScope.launch { repo.toggleRevisionTaskDone(taskId, done) }
    }

    fun rescheduleTask(taskId: String, newDayKey: String) {
        viewModelScope.launch {
            repo.rescheduleRevisionTask(taskId, newDayKey)
                .onSuccess { onToast("Task moved to $newDayKey.") }
        }
    }

    fun addQuickRevisionTask(subjectId: String, title: String, taskType: String = "revise", durationMinutes: Int = 25) {
        viewModelScope.launch {
            repo.addQuickRevisionTask(
                RevisionTask(
                    dayKey = RevisionScheduler.todayKey(),
                    startTimeLabel = "Today",
                    subjectId = subjectId,
                    chapterTitle = title,
                    taskType = taskType,
                    durationMinutes = durationMinutes,
                    priority = "High"
                )
            ).onSuccess { onToast("Added to Today's Revision Plan.") }
        }
    }

    // ---------------- MOCK TESTS ----------------

    fun selectMockTest(test: MockTestDef, questions: List<QuizQuestion>) {
        _selectedMockTest.value = test
        _activeMockQuestions.value = questions
    }

    fun finishMockTest(result: MockSessionResultData, onSaved: (String) -> Unit) {
        _lastMockResult.value = result
        captureQuizMistakes(result.questions, result.answers, "mock_test")
        viewModelScope.launch {
            val id = repo.recordMockAttempt(result).getOrDefault("")
            _lastMockResult.value = result.copy(attemptId = id)
            onSaved(id)
        }
    }

    // ---------------- AI PERFORMANCE INSIGHTS ----------------

    fun refreshAiInsights(targetExam: String, overallAcc: Int, totalAttempted: Int, topics: List<TopicPerformance>, pendingMistakes: Int) {
        viewModelScope.launch {
            _insightsLoading.value = true
            _insightsError.value = null
            aiService.generatePerformanceInsights(targetExam, overallAcc, totalAttempted, topics, pendingMistakes)
                .onSuccess { _aiInsights.value = it }
                .onFailure { _insightsError.value = it.localizedMessage ?: "Unable to generate insights right now." }
            _insightsLoading.value = false
        }
    }

    // ---------------- NOTIFICATIONS & USAGE ----------------

    fun saveNotificationPrefs(prefs: NotificationPreferences) {
        viewModelScope.launch {
            repo.saveNotificationPrefs(prefs)
                .onSuccess { onToast("Notification preferences saved.") }
                .onFailure { onToast(friendlyFirestoreMessage(it, "Could not save preferences.")) }
        }
    }

    fun recordAiQuizUsage() {
        viewModelScope.launch { repo.incrementUsage("quiz") }
    }
}
