package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiQuizService
import com.example.data.GeneratedQuizPayload
import com.example.data.StudyArenaRepository
import com.example.model.AiQuiz
import com.example.model.AppNotification
import com.example.model.BattleRoom
import com.example.model.LeaderboardEntry
import com.example.model.QuizAttempt
import com.example.model.QuizQuestion
import com.example.model.QuizSessionConfig
import com.example.model.QuizSessionResult
import com.example.model.SavedQuestion
import com.example.model.TopicPerformance
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.util.Gamification
import com.example.util.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyArenaViewModel(
    private val repository: StudyArenaRepository,
    private val aiQuizService: AiQuizService = AiQuizService()
) : ViewModel() {

    private fun unwrapFirestoreFlowError(error: Throwable, fallback: String): UiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        return UiState.Error(friendlyFirestoreMessage(fsError ?: error, fallback))
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val attemptsState: StateFlow<UiState<List<QuizAttempt>>> = repository.observeQuizAttempts()
        .map<List<QuizAttempt>, UiState<List<QuizAttempt>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load quiz history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val savedQuestionsState: StateFlow<UiState<List<SavedQuestion>>> = repository.observeSavedQuestions()
        .map<List<SavedQuestion>, UiState<List<SavedQuestion>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load saved questions")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val topicPerformanceState: StateFlow<UiState<List<TopicPerformance>>> = repository.observeTopicPerformance()
        .map<List<TopicPerformance>, UiState<List<TopicPerformance>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load topic analytics")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val aiQuizzesState: StateFlow<UiState<List<AiQuiz>>> = repository.observeAiQuizzes()
        .map<List<AiQuiz>, UiState<List<AiQuiz>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load AI quizzes")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load leaderboard")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val battleHistoryState: StateFlow<UiState<List<BattleRoom>>> = repository.observeBattleHistory()
        .map<List<BattleRoom>, UiState<List<BattleRoom>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load battle history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications()
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to load notifications")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    // Session state
    private val _activeQuizConfig = MutableStateFlow<QuizSessionConfig?>(null)
    val activeQuizConfig: StateFlow<QuizSessionConfig?> = _activeQuizConfig.asStateFlow()

    private val _lastQuizResult = MutableStateFlow<QuizSessionResult?>(null)
    val lastQuizResult: StateFlow<QuizSessionResult?> = _lastQuizResult.asStateFlow()

    private val _aiGenStatus = MutableStateFlow<String?>(null)
    val aiGenStatus: StateFlow<String?> = _aiGenStatus.asStateFlow()

    private val _aiPreview = MutableStateFlow<GeneratedQuizPayload?>(null)
    val aiPreview: StateFlow<GeneratedQuizPayload?> = _aiPreview.asStateFlow()

    private val _aiPreviewMeta = MutableStateFlow(AiPreviewMeta())
    val aiPreviewMeta: StateFlow<AiPreviewMeta> = _aiPreviewMeta.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingInviteToken = MutableStateFlow<String?>(null)
    val pendingInviteToken: StateFlow<String?> = _pendingInviteToken.asStateFlow()

    private val _battleRoomError = MutableStateFlow<String?>(null)
    val battleRoomError: StateFlow<String?> = _battleRoomError.asStateFlow()

    data class AiPreviewMeta(
        val subject: String = "Physics",
        val chapter: String = "Custom PDF",
        val difficulty: String = "Medium",
        val targetExam: String = "KCET",
        val language: String = "English",
        val timePerQuestionSec: Int = 60,
        val sourceFileName: String = ""
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }
    fun setPendingInvite(token: String?) { _pendingInviteToken.value = token }
    fun clearAiError() { _aiError.value = null }
    fun clearBattleError() { _battleRoomError.value = null }

    fun completeOnboarding(
        username: String,
        avatarId: String,
        academicLevel: String,
        subjects: List<String>,
        dailyGoalMinutes: Int,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.completeOnboarding(username, avatarId, academicLevel, subjects, dailyGoalMinutes)
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save onboarding preferences.") }
        }
    }

    fun updateProfile(updates: Map<String, Any>, message: String? = null) {
        viewModelScope.launch {
            repository.updateProfileFields(updates)
                .onSuccess { if (message != null) _snackbarMessage.value = message }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update profile.") }
        }
    }

    fun startQuiz(config: QuizSessionConfig) {
        val shuffledQuestions = config.questions.distinctBy { it.id }.shuffled().map { q ->
            val indexed = q.options.mapIndexed { idx, text -> idx to text }.shuffled()
            val newCorrect = indexed.indexOfFirst { it.first == q.correctAnswerIndex }.coerceAtLeast(0)
            q.copy(options = indexed.map { it.second }, correctAnswerIndex = newCorrect)
        }
        _activeQuizConfig.value = config.copy(questions = shuffledQuestions)
    }

    fun finishQuiz(
        config: QuizSessionConfig,
        answers: Map<Int, Int>,
        totalTimeSeconds: Int,
        onRecorded: () -> Unit
    ) {
        val correct = config.questions.indices.count { answers[it] == config.questions[it].correctAnswerIndex }
        val attempted = answers.size
        val incorrect = (attempted - correct).coerceAtLeast(0)
        val skipped = (config.questions.size - attempted).coerceAtLeast(0)
        val accuracy = if (config.questions.isNotEmpty()) (correct * 100) / config.questions.size else 0
        val profile = currentProfile()
        val isBest = accuracy > (profile?.bestScorePct ?: 0) && accuracy > 0
        val xp = Gamification.XP_COMPLETE_QUIZ +
            (if (accuracy == 100) Gamification.XP_PERFECT_QUIZ else 0)

        val draftResult = QuizSessionResult(
            config = config,
            answers = answers,
            totalTimeSeconds = totalTimeSeconds,
            correctCount = correct,
            incorrectCount = incorrect,
            skippedCount = skipped,
            accuracyPct = accuracy,
            xpEarned = xp,
            personalBest = isBest
        )
        _lastQuizResult.value = draftResult
        onRecorded()

        viewModelScope.launch {
            repository.recordQuizResult(draftResult, profile)
                .onSuccess { unlocked ->
                    if (unlocked.isNotEmpty()) {
                        _lastQuizResult.value = _lastQuizResult.value?.copy(newlyUnlockedAchievements = unlocked)
                    }
                }
                .onFailure {
                    _snackbarMessage.value = friendlyFirestoreMessage(it, "Quiz finished, but failed to sync to cloud.")
                }
        }
    }

    fun toggleBookmark(question: QuizQuestion, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(question, currentlySaved)
                .onSuccess { saved ->
                    _snackbarMessage.value = if (saved) "Question bookmarked" else "Removed from saved questions"
                }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update bookmark.") }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun submitReport(category: String, refId: String, description: String) {
        viewModelScope.launch {
            repository.submitReport(category, refId, description)
                .onSuccess { _snackbarMessage.value = "Report submitted. Thank you for helping improve StudyArena." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to submit report.") }
        }
    }

    // ---------------- AI QUIZ GENERATOR ----------------

    fun generateAiQuiz(
        pdfBytes: ByteArray?,
        fileName: String,
        notesText: String,
        subject: String,
        chapter: String,
        targetExam: String,
        questionCount: Int,
        difficulty: String,
        language: String,
        timePerQuestionSec: Int,
        pageRangeHint: String,
        onGenerated: () -> Unit
    ) {
        viewModelScope.launch {
            _aiError.value = null
            _aiGenStatus.value = "Reading your document"
            val result = aiQuizService.generateQuiz(
                pdfBytes = pdfBytes,
                notesText = notesText,
                subject = subject,
                chapter = chapter,
                targetExam = targetExam,
                questionCount = questionCount,
                difficulty = difficulty,
                language = language,
                pageRangeHint = pageRangeHint,
                onStageChanged = { stage -> _aiGenStatus.value = stage }
            )
            _aiGenStatus.value = null
            result
                .onSuccess { payload ->
                    _aiPreview.value = payload
                    _aiPreviewMeta.value = AiPreviewMeta(
                        subject = subject,
                        chapter = chapter.ifBlank { payload.title },
                        difficulty = difficulty,
                        targetExam = targetExam,
                        language = language,
                        timePerQuestionSec = timePerQuestionSec,
                        sourceFileName = fileName
                    )
                    onGenerated()
                }
                .onFailure { err ->
                    _aiError.value = err.localizedMessage ?: "Failed to generate quiz from the provided material."
                }
        }
    }

    fun saveCurrentAiQuiz() {
        val payload = _aiPreview.value ?: return
        val meta = _aiPreviewMeta.value
        viewModelScope.launch {
            repository.saveAiQuiz(
                title = payload.title,
                subject = meta.subject,
                chapter = meta.chapter,
                difficulty = meta.difficulty,
                targetExam = meta.targetExam,
                language = meta.language,
                timePerQuestionSec = meta.timePerQuestionSec,
                sourceFileName = meta.sourceFileName,
                questions = payload.questions
            ).onSuccess {
                _snackbarMessage.value = "AI quiz saved privately to your library!"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save AI quiz.")
            }
        }
    }

    fun deleteAiQuiz(quizId: String) {
        viewModelScope.launch {
            repository.deleteAiQuiz(quizId)
                .onSuccess { _snackbarMessage.value = "AI quiz deleted." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete quiz.") }
        }
    }

    fun deleteAllAiQuizzes() {
        viewModelScope.launch {
            repository.deleteAllAiQuizzes()
                .onSuccess { _snackbarMessage.value = "All generated AI quizzes deleted." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete documents.") }
        }
    }

    fun deleteAccountData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteUserData()
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete account data.") }
        }
    }

    // ---------------- BATTLE ARENA ----------------

    fun observeRoom(roomId: String) = repository.observeBattleRoom(roomId)
        .map<BattleRoom?, UiState<BattleRoom?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Unable to sync battle room")) }

    fun createBattleRoom(
        subjectId: String,
        chapterId: String,
        chapterTitle: String,
        difficulty: String,
        questionCount: Int,
        timePerQuestionSec: Int,
        customQuestions: List<QuizQuestion>? = null,
        onCreated: (String) -> Unit
    ) {
        val profile = currentProfile() ?: UserProfile(username = "Host")
        viewModelScope.launch {
            _battleRoomError.value = null
            repository.createBattleRoom(
                profile = profile,
                subjectId = subjectId,
                chapterId = chapterId,
                chapterTitle = chapterTitle,
                difficulty = difficulty,
                questionCount = questionCount,
                timePerQuestionSec = timePerQuestionSec,
                customQuestions = customQuestions
            ).onSuccess { room ->
                onCreated(room.id)
            }.onFailure {
                _battleRoomError.value = friendlyFirestoreMessage(it, "Could not create battle room.")
            }
        }
    }

    fun joinBattle(codeOrLink: String, onJoined: (String) -> Unit) {
        val profile = currentProfile() ?: UserProfile(username = "Challenger")
        viewModelScope.launch {
            _battleRoomError.value = null
            repository.joinBattleByCode(codeOrLink, profile)
                .onSuccess { roomId ->
                    _pendingInviteToken.value = null
                    onJoined(roomId)
                }
                .onFailure {
                    _battleRoomError.value = friendlyFirestoreMessage(it, it.message ?: "Invalid or expired room code.")
                }
        }
    }

    fun updateBattleRoom(roomId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateBattleRoom(roomId, updates)
                .onFailure { _battleRoomError.value = friendlyFirestoreMessage(it, "Could not sync battle action.") }
        }
    }

    fun recordBattleOutcome(room: BattleRoom) {
        viewModelScope.launch {
            repository.recordBattleOutcome(room, currentProfile())
        }
    }
}
