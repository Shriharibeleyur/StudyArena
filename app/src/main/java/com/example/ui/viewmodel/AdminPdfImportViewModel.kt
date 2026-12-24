package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminPdfImportRepository
import com.example.data.PdfDocumentProcessor
import com.example.data.PdfQuestionAiEngine
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AnswerKeyEntry
import com.example.model.ExtractedQuestionRecord
import com.example.model.PdfAnswerSource
import com.example.model.PdfDocumentMeta
import com.example.model.PdfImportConfig
import com.example.model.PdfImportJobRecord
import com.example.model.PdfImportLogic
import com.example.model.PdfLiveProgressState
import com.example.model.PdfPublishTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdminPdfImportViewModel(
    private val repo: AdminPdfImportRepository,
    private val aiEngine: PdfQuestionAiEngine = PdfQuestionAiEngine()
) : ViewModel() {

    private val _config = MutableStateFlow(PdfImportConfig())
    val config: StateFlow<PdfImportConfig> = _config.asStateFlow()

    private val _questionPdf = MutableStateFlow<PdfDocumentMeta?>(null)
    val questionPdf: StateFlow<PdfDocumentMeta?> = _questionPdf.asStateFlow()

    private val _answerKeyPdf = MutableStateFlow<PdfDocumentMeta?>(null)
    val answerKeyPdf: StateFlow<PdfDocumentMeta?> = _answerKeyPdf.asStateFlow()

    private val _fileError = MutableStateFlow<String?>(null)
    val fileError: StateFlow<String?> = _fileError.asStateFlow()

    private val _answerKeyError = MutableStateFlow<String?>(null)
    val answerKeyError: StateFlow<String?> = _answerKeyError.asStateFlow()

    private val _validatingFile = MutableStateFlow(false)
    val validatingFile: StateFlow<Boolean> = _validatingFile.asStateFlow()

    private val _progress = MutableStateFlow(PdfLiveProgressState())
    val progress: StateFlow<PdfLiveProgressState> = _progress.asStateFlow()

    private val _imports = MutableStateFlow<List<PdfImportJobRecord>>(emptyList())
    val imports: StateFlow<List<PdfImportJobRecord>> = _imports.asStateFlow()

    private val _activeImportId = MutableStateFlow<String?>(null)
    val activeImportId: StateFlow<String?> = _activeImportId.asStateFlow()

    private val _extractedQuestions = MutableStateFlow<List<ExtractedQuestionRecord>>(emptyList())
    val extractedQuestions: StateFlow<List<ExtractedQuestionRecord>> = _extractedQuestions.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedIds: StateFlow<Set<String>> = _selectedIds.asStateFlow()

    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var processingJob: Job? = null
    private var importsObserverJob: Job? = null
    private var questionsObserverJob: Job? = null
    private var cancelRequested = false

    fun clearMessage() {
        _message.value = null
    }

    fun updateConfig(transform: (PdfImportConfig) -> PdfImportConfig) {
        _config.update(transform)
    }

    fun startObservingImports(role: AdminRole) {
        if (!role.canManageContent) return
        if (importsObserverJob?.isActive == true) return
        importsObserverJob = viewModelScope.launch {
            repo.observePdfImports()
                .catch { /* surfaced via repository */ }
                .collect { _imports.value = it }
        }
    }

    fun loadImportForReview(importId: String, role: AdminRole) {
        if (!role.canManageContent || importId.isBlank()) return
        if (_activeImportId.value == importId && questionsObserverJob?.isActive == true) return
        _activeImportId.value = importId
        _selectedIds.value = emptySet()
        questionsObserverJob?.cancel()
        questionsObserverJob = viewModelScope.launch {
            repo.observeExtractedQuestions(importId)
                .catch { /* handled in repo */ }
                .collect { _extractedQuestions.value = it }
        }
    }

    fun selectQuestionPdf(context: Context, uri: Uri, maxMb: Int = 25) {
        viewModelScope.launch {
            _validatingFile.value = true
            _fileError.value = null
            val res = PdfDocumentProcessor.importAndValidatePdf(context, uri, isAnswerKey = false, maxSizeMb = maxMb)
            res.onSuccess { meta ->
                _questionPdf.value?.localPath?.takeIf { it != meta.localPath }?.let { PdfDocumentProcessor.deleteLocalFile(it) }
                _questionPdf.value = meta
                if (_config.value.paperTitle.isBlank()) {
                    _config.update { it.copy(paperTitle = meta.fileName.removeSuffix(".pdf").replace('_', ' ')) }
                }
            }.onFailure { err ->
                _fileError.value = err.message ?: "Unable to read the selected PDF."
            }
            _validatingFile.value = false
        }
    }

    fun selectAnswerKeyPdf(context: Context, uri: Uri, maxMb: Int = 25) {
        viewModelScope.launch {
            _validatingFile.value = true
            _answerKeyError.value = null
            val res = PdfDocumentProcessor.importAndValidatePdf(context, uri, isAnswerKey = true, maxSizeMb = maxMb)
            res.onSuccess { meta ->
                _answerKeyPdf.value?.localPath?.takeIf { it != meta.localPath }?.let { PdfDocumentProcessor.deleteLocalFile(it) }
                _answerKeyPdf.value = meta
            }.onFailure { err ->
                _answerKeyError.value = err.message ?: "Unable to read the selected answer key PDF."
            }
            _validatingFile.value = false
        }
    }

    fun removeQuestionPdf() {
        _questionPdf.value?.localPath?.let { PdfDocumentProcessor.deleteLocalFile(it) }
        _questionPdf.value = null
        _fileError.value = null
    }

    fun removeAnswerKeyPdf() {
        _answerKeyPdf.value?.localPath?.let { PdfDocumentProcessor.deleteLocalFile(it) }
        _answerKeyPdf.value = null
        _answerKeyError.value = null
    }

    fun cancelProcessing() {
        cancelRequested = true
        processingJob?.cancel()
        _progress.update {
            it.copy(
                isRunning = false,
                isCancelled = true,
                stage = "Cancelled — partial results saved"
            )
        }
    }

    fun startProcessing(
        adminUid: String,
        role: AdminRole,
        existingBankQuestions: List<AdminQuestionRecord>,
        onOpenReview: (String) -> Unit
    ) {
        if (!role.canManageContent) {
            _message.value = "You do not have permission to import PDFs."
            return
        }
        val doc = _questionPdf.value
        if (doc == null) {
            _fileError.value = "Please upload a valid question paper PDF first."
            return
        }
        if (processingJob?.isActive == true) return
        val cfg = _config.value
        val targetPages = PdfImportLogic.parsePageRange(cfg.pageRange, doc.pageCount)
        if (targetPages.isEmpty()) {
            _fileError.value = "Selected page range is outside this document (1–${doc.pageCount})."
            return
        }
        val keyDoc = _answerKeyPdf.value

        cancelRequested = false
        processingJob = viewModelScope.launch {
            _progress.value = PdfLiveProgressState(
                stage = "Creating import job...",
                isRunning = true,
                totalPages = targetPages.size
            )
            val initialJob = PdfImportJobRecord(
                fileName = doc.fileName,
                fileSizeBytes = doc.sizeBytes,
                localPdfPath = doc.localPath,
                answerKeyFileName = keyDoc?.fileName.orEmpty(),
                answerKeyLocalPath = keyDoc?.localPath.orEmpty(),
                importMode = cfg.mode.code,
                exam = cfg.effectiveExam,
                academicLevel = cfg.academicLevel,
                subject = cfg.subject,
                paperType = cfg.paperType,
                paperTitle = cfg.paperTitle.ifBlank { doc.fileName.removeSuffix(".pdf") },
                examYear = cfg.examYear,
                language = cfg.language,
                totalPages = targetPages.size,
                currentStage = "INITIALIZING",
                status = "PROCESSING",
                premiumAccessFlag = cfg.premiumAccess,
                uploadedByUid = adminUid
            )
            val importId = repo.createImportJob(role, initialJob).getOrElse { err ->
                _progress.update {
                    it.copy(isRunning = false, stage = "Failed to initialize", errorMessages = listOf(err.message ?: "Database error"))
                }
                _message.value = err.message ?: "Could not create PDF import job."
                return@launch
            }
            _activeImportId.value = importId
            _progress.update { it.copy(importId = importId) }

            val activeJob = initialJob.copy(id = importId)
            val answerKeyEntries = extractOptionalAnswerKey(keyDoc, cfg, role, importId)

            runPageExtractionLoop(
                role = role,
                adminUid = adminUid,
                job = activeJob,
                pagesToProcess = targetPages,
                cfg = cfg,
                answerKeyEntries = answerKeyEntries,
                existingBankQuestions = existingBankQuestions,
                startingExtractedCount = 0,
                startingReviewCount = 0,
                onOpenReview = onOpenReview
            )
        }
    }

    fun retryFailedPages(
        importJob: PdfImportJobRecord,
        role: AdminRole,
        adminUid: String,
        existingBankQuestions: List<AdminQuestionRecord>,
        onOpenReview: (String) -> Unit
    ) {
        if (!role.canManageContent || processingJob?.isActive == true) return
        val pages = importJob.failedPages.distinct().sorted()
        if (pages.isEmpty()) {
            _message.value = "No failed pages recorded for this import."
            return
        }
        if (importJob.localPdfPath.isBlank() || importJob.sourceRemovedFlag) {
            _message.value = "Source PDF was removed from this device; cannot retry pages."
            return
        }
        cancelRequested = false
        val cfg = _config.value.copy(
            exam = importJob.exam,
            academicLevel = importJob.academicLevel,
            subject = importJob.subject,
            paperType = importJob.paperType,
            paperTitle = importJob.paperTitle,
            examYear = importJob.examYear,
            language = importJob.language,
            premiumAccess = importJob.premiumAccessFlag
        )
        processingJob = viewModelScope.launch {
            _activeImportId.value = importJob.id
            _progress.value = PdfLiveProgressState(
                importId = importJob.id,
                stage = "Retrying ${pages.size} failed page(s)...",
                isRunning = true,
                totalPages = pages.size,
                questionsExtracted = importJob.extractedCount,
                questionsNeedingReview = importJob.needsReviewCount
            )
            val keyEntries = repo.loadAnswerKeyEntries(importJob.id)
            runPageExtractionLoop(
                role = role,
                adminUid = adminUid,
                job = importJob.copy(failedPages = emptyList(), status = "PROCESSING"),
                pagesToProcess = pages,
                cfg = cfg,
                answerKeyEntries = keyEntries,
                existingBankQuestions = existingBankQuestions,
                startingExtractedCount = importJob.extractedCount,
                startingReviewCount = importJob.needsReviewCount,
                onOpenReview = onOpenReview
            )
        }
    }

    fun resumeImport(
        importJob: PdfImportJobRecord,
        role: AdminRole,
        adminUid: String,
        existingBankQuestions: List<AdminQuestionRecord>,
        onOpenReview: (String) -> Unit
    ) {
        if (!role.canManageContent || processingJob?.isActive == true) return
        if (importJob.localPdfPath.isBlank() || importJob.sourceRemovedFlag) {
            _message.value = "Source PDF is unavailable on this device."
            return
        }
        cancelRequested = false
        processingJob = viewModelScope.launch {
            val total = PdfDocumentProcessor.getPageCount(importJob.localPdfPath)
            if (total <= 0) {
                _message.value = "Unable to reopen source PDF for resume."
                return@launch
            }
            val startPage = (importJob.lastCompletedPage + 1).coerceAtLeast(1)
            val remaining = (startPage..total).toList() + importJob.failedPages.filter { it < startPage }
            if (remaining.isEmpty()) {
                onOpenReview(importJob.id)
                return@launch
            }
            val cfg = _config.value.copy(
                exam = importJob.exam,
                academicLevel = importJob.academicLevel,
                subject = importJob.subject,
                paperType = importJob.paperType,
                paperTitle = importJob.paperTitle,
                examYear = importJob.examYear,
                language = importJob.language,
                premiumAccess = importJob.premiumAccessFlag
            )
            _activeImportId.value = importJob.id
            _progress.value = PdfLiveProgressState(
                importId = importJob.id,
                stage = "Resuming from page $startPage...",
                isRunning = true,
                pagesProcessed = importJob.pagesProcessed,
                totalPages = total,
                questionsExtracted = importJob.extractedCount,
                questionsNeedingReview = importJob.needsReviewCount
            )
            val keyEntries = repo.loadAnswerKeyEntries(importJob.id)
            runPageExtractionLoop(
                role = role,
                adminUid = adminUid,
                job = importJob.copy(totalPages = total, failedPages = emptyList(), status = "PROCESSING"),
                pagesToProcess = remaining.distinct().sorted(),
                cfg = cfg,
                answerKeyEntries = keyEntries,
                existingBankQuestions = existingBankQuestions,
                startingExtractedCount = importJob.extractedCount,
                startingReviewCount = importJob.needsReviewCount,
                onOpenReview = onOpenReview
            )
        }
    }

    private suspend fun extractOptionalAnswerKey(
        keyDoc: PdfDocumentMeta?,
        cfg: PdfImportConfig,
        role: AdminRole,
        importId: String
    ): List<AnswerKeyEntry> {
        if (keyDoc == null) return emptyList()
        val entries = mutableListOf<AnswerKeyEntry>()
        val keyPages = (1..keyDoc.pageCount).toList()
        keyPages.chunked(2).forEach { batch ->
            _progress.update {
                it.copy(stage = "Reading Answer Key pages ${batch.first()}–${batch.last()} of ${keyDoc.pageCount}...")
            }
            val bitmaps = mutableListOf<android.graphics.Bitmap>()
            try {
                batch.forEach { p ->
                    PdfDocumentProcessor.renderPageBitmap(keyDoc.localPath, p, maxWidthPx = 1100)
                        .onSuccess { bitmaps.add(it) }
                }
                if (bitmaps.isNotEmpty()) {
                    aiEngine.extractAnswerKeyFromPages(bitmaps, batch, cfg)
                        .onSuccess { entries.addAll(it) }
                        .onFailure { err ->
                            _progress.update {
                                it.copy(errorMessages = it.errorMessages + "Answer key p${batch.joinToString(",")}: ${err.message}")
                            }
                        }
                }
            } finally {
                bitmaps.forEach { it.recycle() }
            }
        }
        if (entries.isNotEmpty()) {
            repo.saveAnswerKeyDoc(role, importId, keyDoc.fileName, entries)
        }
        return entries
    }

    private suspend fun runPageExtractionLoop(
        role: AdminRole,
        adminUid: String,
        job: PdfImportJobRecord,
        pagesToProcess: List<Int>,
        cfg: PdfImportConfig,
        answerKeyEntries: List<AnswerKeyEntry>,
        existingBankQuestions: List<AdminQuestionRecord>,
        startingExtractedCount: Int,
        startingReviewCount: Int,
        onOpenReview: (String) -> Unit
    ) {
        var processed = 0
        var totalExtracted = startingExtractedCount
        var totalReview = startingReviewCount
        var lastCompleted = job.lastCompletedPage
        val failedPages = mutableListOf<Int>()
        val errors = job.errorMessages.toMutableList()

        try {
            // 1 page per Gemini call ensures exact checkpointing, low RAM, and isolated retry on failure
            for (pageNum in pagesToProcess) {
                if (cancelRequested) break
                _progress.update {
                    it.copy(
                        stage = "Analyzing page $pageNum (${processed + 1}/${pagesToProcess.size}) with Gemini...",
                        pagesProcessed = processed,
                        totalPages = pagesToProcess.size
                    )
                }

                val bmpResult = PdfDocumentProcessor.renderPageBitmap(job.localPdfPath, pageNum, maxWidthPx = 1280)
                if (bmpResult.isFailure) {
                    failedPages.add(pageNum)
                    errors.add("Page $pageNum render error: ${bmpResult.exceptionOrNull()?.message}")
                } else {
                    val bmp = bmpResult.getOrThrow()
                    try {
                        val aiRes = aiEngine.extractQuestionsFromPages(
                            pageBitmaps = listOf(bmp),
                            pageNumbers = listOf(pageNum),
                            config = cfg,
                            answerKeyEntries = answerKeyEntries,
                            existingQuestions = existingBankQuestions,
                            importId = job.id,
                            adminUid = adminUid
                        )
                        aiRes.onSuccess { (extracted, warning) ->
                            if (!warning.isNullOrBlank()) {
                                errors.add("Page $pageNum notice: $warning")
                            }
                            if (extracted.isNotEmpty()) {
                                repo.saveExtractedQuestionsBatch(role, extracted)
                                    .onFailure { saveErr ->
                                        failedPages.add(pageNum)
                                        errors.add("Page $pageNum save error: ${saveErr.message}")
                                    }
                                totalExtracted += extracted.size
                                totalReview += extracted.count {
                                    it.uncertainFlag || it.diagramRequired ||
                                        it.answerSource in listOf(PdfAnswerSource.MISSING.code, PdfAnswerSource.CONFLICTING.code) ||
                                        it.duplicateStatus != "UNIQUE"
                                }
                            }
                            lastCompleted = maxOf(lastCompleted, pageNum)
                        }.onFailure { err ->
                            failedPages.add(pageNum)
                            errors.add("Page $pageNum AI error: ${err.message ?: "unknown error"}")
                        }
                    } finally {
                        bmp.recycle()
                    }
                }

                processed++
                _progress.update {
                    it.copy(
                        pagesProcessed = processed,
                        questionsExtracted = totalExtracted,
                        questionsNeedingReview = totalReview,
                        failedPages = failedPages.toList(),
                        errorMessages = errors.toList()
                    )
                }
                // Checkpoint saved after every page so progress survives cancellation/interruption
                repo.updateImportProgress(
                    role,
                    job.copy(
                        pagesProcessed = processed,
                        lastCompletedPage = lastCompleted,
                        currentStage = "PAGE_${pageNum}_DONE",
                        status = "PROCESSING",
                        extractedCount = totalExtracted,
                        needsReviewCount = totalReview,
                        failedPages = failedPages.toList(),
                        errorMessages = errors.toList()
                    )
                )
            }

            val finalStatus = when {
                cancelRequested -> "CANCELLED"
                totalExtracted == 0 && failedPages.isNotEmpty() -> "FAILED"
                else -> "REVIEW_READY"
            }
            val finalStage = when (finalStatus) {
                "CANCELLED" -> "Cancelled — $totalExtracted question(s) saved"
                "FAILED" -> "Failed — tap Retry Failed Pages"
                else -> if (failedPages.isEmpty()) "Ready for Admin Review" else "Partial completion (${failedPages.size} failed)"
            }
            repo.updateImportProgress(
                role,
                job.copy(
                    pagesProcessed = processed,
                    lastCompletedPage = lastCompleted,
                    currentStage = finalStage,
                    status = finalStatus,
                    extractedCount = totalExtracted,
                    needsReviewCount = totalReview,
                    failedPages = failedPages.toList(),
                    errorMessages = errors.toList()
                )
            )
            _progress.update {
                it.copy(
                    isRunning = false,
                    isCancelled = cancelRequested,
                    stage = finalStage,
                    pagesProcessed = processed,
                    questionsExtracted = totalExtracted,
                    questionsNeedingReview = totalReview,
                    failedPages = failedPages.toList(),
                    errorMessages = errors.toList()
                )
            }
            if (finalStatus == "REVIEW_READY" && totalExtracted > 0) {
                loadImportForReview(job.id, role)
                onOpenReview(job.id)
            }
        } catch (e: CancellationException) {
            repo.updateImportProgress(
                role,
                job.copy(
                    pagesProcessed = processed,
                    lastCompletedPage = lastCompleted,
                    currentStage = "Cancelled",
                    status = "CANCELLED",
                    extractedCount = totalExtracted,
                    needsReviewCount = totalReview,
                    failedPages = failedPages.toList(),
                    errorMessages = errors.toList()
                )
            )
            throw e
        }
    }

    // ---------------- REVIEW WORKSPACE ACTIONS ----------------

    fun toggleSelect(questionId: String) {
        _selectedIds.update { current ->
            if (questionId in current) current - questionId else current + questionId
        }
    }

    fun selectAll(ids: List<String>) {
        _selectedIds.value = ids.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun saveEditedQuestion(role: AdminRole, question: ExtractedQuestionRecord, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            _isWorking.value = true
            repo.saveSingleExtractedQuestion(role, question)
                .onSuccess {
                    _message.value = "Question saved."
                    onDone?.invoke()
                }
                .onFailure { _message.value = it.message ?: "Save failed." }
            _isWorking.value = false
        }
    }

    fun approveQuestion(role: AdminRole, question: ExtractedQuestionRecord) {
        saveEditedQuestion(role, question.copy(reviewStatus = "approved", uncertainFlag = false))
    }

    fun rejectQuestion(role: AdminRole, question: ExtractedQuestionRecord) {
        saveEditedQuestion(role, question.copy(reviewStatus = "rejected"))
    }

    fun deleteQuestion(role: AdminRole, questionId: String) {
        viewModelScope.launch {
            repo.deleteExtractedQuestion(role, questionId)
                .onSuccess {
                    _selectedIds.update { it - questionId }
                    _message.value = "Extracted question deleted."
                }
                .onFailure { _message.value = it.message ?: "Delete failed." }
        }
    }

    fun regenerateExplanation(role: AdminRole, question: ExtractedQuestionRecord, onResult: (String, String) -> Unit) {
        viewModelScope.launch {
            _isWorking.value = true
            aiEngine.regenerateExplanation(question)
                .onSuccess { (exp, formula) ->
                    val updated = question.copy(explanation = exp, formula = formula.ifBlank { question.formula })
                    repo.saveSingleExtractedQuestion(role, updated)
                    onResult(exp, updated.formula)
                    _message.value = "AI explanation updated."
                }
                .onFailure { _message.value = it.message ?: "Failed to generate explanation." }
            _isWorking.value = false
        }
    }

    fun suggestAnswer(
        role: AdminRole,
        question: ExtractedQuestionRecord,
        onResult: (Int?, String, String) -> Unit
    ) {
        viewModelScope.launch {
            _isWorking.value = true
            aiEngine.suggestAnswer(question)
                .onSuccess { (idx, ansText, exp) ->
                    val updated = question.copy(
                        correctAnswerIndex = idx,
                        correctAnswerText = if (idx != null) "" else ansText,
                        answerSource = PdfAnswerSource.AI_SUGGESTED.code,
                        explanation = question.explanation.ifBlank { exp },
                        uncertainFlag = true,
                        uncertaintyNote = "AI-suggested answer — verify before approving."
                    )
                    repo.saveSingleExtractedQuestion(role, updated)
                    onResult(idx, ansText, updated.explanation)
                    _message.value = "AI answer suggested (marked AI Suggested — verify before approving)."
                }
                .onFailure { _message.value = it.message ?: "Failed to suggest answer." }
            _isWorking.value = false
        }
    }

    fun cropAndAttachDiagram(
        context: Context,
        role: AdminRole,
        question: ExtractedQuestionRecord,
        localPdfPath: String,
        pageNumber: Int,
        leftPct: Float,
        topPct: Float,
        rightPct: Float,
        bottomPct: Float,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isWorking.value = true
            PdfDocumentProcessor.cropAndSaveDiagram(
                context = context,
                localPdfPath = localPdfPath,
                pageNumber1Based = pageNumber,
                leftPct = leftPct,
                topPct = topPct,
                rightPct = rightPct,
                bottomPct = bottomPct,
                tag = "q${question.questionNumber}"
            ).onSuccess { path ->
                val updated = question.copy(diagramLocalPath = path)
                repo.saveSingleExtractedQuestion(role, updated)
                    .onSuccess {
                        onDone(path)
                        _message.value = "Diagram cropped and attached."
                    }
                    .onFailure { _message.value = it.message ?: "Failed to link diagram." }
            }.onFailure { err ->
                _message.value = err.message ?: "Diagram crop failed."
            }
            _isWorking.value = false
        }
    }

    fun replaceDiagramFromUri(
        context: Context,
        role: AdminRole,
        question: ExtractedQuestionRecord,
        uri: Uri,
        onDone: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isWorking.value = true
            PdfDocumentProcessor.importDiagramImage(context, uri, "q${question.questionNumber}")
                .onSuccess { path ->
                    val updated = question.copy(diagramLocalPath = path)
                    repo.saveSingleExtractedQuestion(role, updated)
                        .onSuccess {
                            onDone(path)
                            _message.value = "Diagram image replaced."
                        }
                        .onFailure { _message.value = it.message ?: "Failed to save diagram link." }
                }
                .onFailure { err ->
                    _message.value = err.message ?: "Could not import selected image."
                }
            _isWorking.value = false
        }
    }

    fun applyBulkUpdate(
        role: AdminRole,
        targets: List<ExtractedQuestionRecord>,
        subject: String? = null,
        chapter: String? = null,
        difficulty: String? = null,
        reviewStatus: String? = null,
        premiumFlag: Boolean? = null,
        exam: String? = null,
        marks: Double? = null
    ) {
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _isWorking.value = true
            val updated = targets.map { q ->
                q.copy(
                    exam = exam?.takeIf { it.isNotBlank() } ?: q.exam,
                    subject = subject?.takeIf { it.isNotBlank() } ?: q.subject,
                    chapter = chapter?.takeIf { it.isNotBlank() } ?: q.chapter,
                    difficulty = difficulty?.takeIf { it.isNotBlank() } ?: q.difficulty,
                    marks = marks?.takeIf { it > 0.0 } ?: q.marks,
                    reviewStatus = reviewStatus?.takeIf { it.isNotBlank() } ?: q.reviewStatus,
                    premiumAccessFlag = premiumFlag ?: q.premiumAccessFlag
                )
            }
            repo.saveExtractedQuestionsBatch(role, updated)
                .onSuccess {
                    _selectedIds.value = emptySet()
                    _message.value = "Updated ${updated.size} question(s)."
                }
                .onFailure { _message.value = it.message ?: "Bulk update failed." }
            _isWorking.value = false
        }
    }

    fun publishSelected(
        role: AdminRole,
        importId: String,
        selected: List<ExtractedQuestionRecord>,
        target: PdfPublishTarget,
        mockTitle: String,
        mockDurationMinutes: Int,
        mockInstructions: String,
        onPublished: () -> Unit
    ) {
        viewModelScope.launch {
            _isWorking.value = true
            repo.publishExtractedQuestions(
                role = role,
                importId = importId,
                selectedQuestions = selected,
                target = target,
                mockTitle = mockTitle,
                mockDurationMinutes = mockDurationMinutes,
                mockInstructions = mockInstructions
            ).onSuccess { count ->
                _selectedIds.value = emptySet()
                _message.value = "Published $count question(s) to ${target.label}."
                onPublished()
            }.onFailure { err ->
                _message.value = err.message ?: "Publishing blocked."
            }
            _isWorking.value = false
        }
    }

    // ---------------- HISTORY ACTIONS ----------------

    fun archiveImport(role: AdminRole, importId: String, archived: Boolean) {
        viewModelScope.launch {
            repo.archiveImport(role, importId, archived)
                .onSuccess { _message.value = if (archived) "Import archived." else "Import restored." }
                .onFailure { _message.value = it.message ?: "Update failed." }
        }
    }

    fun removeTempSourcePdf(role: AdminRole, job: PdfImportJobRecord) {
        viewModelScope.launch {
            PdfDocumentProcessor.deleteLocalFile(job.localPdfPath)
            PdfDocumentProcessor.deleteLocalFile(job.answerKeyLocalPath)
            repo.markSourcePdfRemoved(role, job.id)
                .onSuccess { _message.value = "Temporary PDF removed. Published questions remain intact." }
                .onFailure { _message.value = it.message ?: "Failed to update import record." }
        }
    }
}
