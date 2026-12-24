package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AnswerKeyEntry
import com.example.model.ExtractedQuestionRecord
import com.example.model.MockTestConfiguration
import com.example.model.PdfImportJobRecord
import com.example.model.PdfImportLogic
import com.example.model.PdfPublishTarget
import com.example.model.PdfQuestionType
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

/**
 * Firestore persistence layer for the PDF Question Import System.
 * All collections (`pdfImports`, `pdfImportJobs`, `extractedQuestions`, `answerKeys`,
 * `questionAssets`, `questionSources`) are strictly protected by `canManageContent()`
 * rules in `firestore.rules`. Students cannot read unpublished drafts or answer keys.
 */
class AdminPdfImportRepository(
    private val db: FirebaseFirestore,
    private val adminRepo: AdminRepository
) {
    constructor(context: Context, adminRepo: AdminRepository) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        adminRepo = adminRepo
    )

    private val auth = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Administrator must be signed in.")

    private fun requireContentManager(role: AdminRole) {
        if (!role.canManageContent) {
            throw SecurityException("Only Super Admins and Content Managers can manage PDF imports.")
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val ex = fsError ?: (error as? Exception)
        if (ex != null) handleFirestoreError(ex, op, path)
    }

    fun observePdfImports(): Flow<List<PdfImportJobRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("pdfImports")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PdfImportJobRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch {
                    handleFlowError(it, OperationType.LIST, "pdfImports")
                    emit(emptyList())
                }
        )
    }

    fun observeExtractedQuestions(importId: String): Flow<List<ExtractedQuestionRecord>> = flow {
        requireUid()
        emitAll(
            db.collection("extractedQuestions")
                .whereEqualTo("importId", importId)
                .limit(500)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExtractedQuestionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.sourcePages.firstOrNull() ?: 9999 }, { it.section }, { it.questionNumber }))
                }
                .catch {
                    handleFlowError(it, OperationType.LIST, "extractedQuestions")
                    emit(emptyList())
                }
        )
    }

    suspend fun loadAnswerKeyEntries(importId: String): List<AnswerKeyEntry> = try {
        val snap = db.collection("answerKeys").document(importId).get().await()
        @Suppress("UNCHECKED_CAST")
        val raw = snap.get("entries") as? List<Map<String, Any?>> ?: return emptyList()
        raw.map { m ->
            AnswerKeyEntry(
                section = m["section"]?.toString().orEmpty(),
                subject = m["subject"]?.toString().orEmpty(),
                paperCode = m["paperCode"]?.toString().orEmpty(),
                questionNumber = (m["questionNumber"] as? Number)?.toInt() ?: 0,
                answerText = m["answerText"]?.toString().orEmpty(),
                answerIndex = (m["answerIndex"] as? Number)?.toInt()
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    suspend fun createImportJob(role: AdminRole, job: PdfImportJobRecord): Result<String> = try {
        val uid = requireUid()
        requireContentManager(role)
        val ref = if (job.id.isNotBlank()) db.collection("pdfImports").document(job.id)
        else db.collection("pdfImports").document()

        val payload = hashMapOf<String, Any>(
            "fileName" to job.fileName.ifBlank { "question_paper.pdf" }.take(200),
            "fileSizeBytes" to job.fileSizeBytes,
            "localPdfPath" to job.localPdfPath.take(400),
            "answerKeyFileName" to job.answerKeyFileName.take(200),
            "answerKeyLocalPath" to job.answerKeyLocalPath.take(400),
            "importMode" to job.importMode,
            "exam" to job.exam.take(60),
            "academicLevel" to job.academicLevel.take(40),
            "subject" to job.subject.take(60),
            "paperType" to job.paperType.take(80),
            "paperTitle" to job.paperTitle.take(160),
            "examYear" to job.examYear,
            "language" to job.language.take(40),
            "totalPages" to job.totalPages,
            "pagesProcessed" to job.pagesProcessed,
            "lastCompletedPage" to job.lastCompletedPage,
            "currentStage" to job.currentStage.take(80),
            "status" to job.status,
            "extractedCount" to job.extractedCount,
            "approvedCount" to job.approvedCount,
            "publishedCount" to job.publishedCount,
            "needsReviewCount" to job.needsReviewCount,
            "failedPages" to job.failedPages,
            "errorMessages" to job.errorMessages.take(50).map { it.take(400) },
            "sourceRemovedFlag" to job.sourceRemovedFlag,
            "archivedFlag" to job.archivedFlag,
            "premiumAccessFlag" to job.premiumAccessFlag,
            "uploadedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        db.collection("pdfImportJobs").document(ref.id).set(
            mapOf(
                "importId" to ref.id,
                "status" to job.status,
                "stage" to job.currentStage.take(80),
                "pagesProcessed" to job.pagesProcessed,
                "totalPages" to job.totalPages,
                "lastCompletedPage" to job.lastCompletedPage,
                "failedPages" to job.failedPages,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        db.collection("questionSources").document(ref.id).set(
            mapOf(
                "importId" to ref.id,
                "fileName" to job.fileName.ifBlank { "question_paper.pdf" }.take(200),
                "exam" to job.exam.take(60),
                "year" to job.examYear,
                "paperType" to job.paperType.take(80),
                "paperTitle" to job.paperTitle.take(160),
                "uploadedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        adminRepo.logAudit(
            role,
            "CREATE_PDF_IMPORT",
            "pdf_import",
            ref.id,
            changesSummary = "${job.fileName} (${job.totalPages}p, ${job.importMode})"
        )
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "pdfImports")
        Result.failure(e)
    }

    suspend fun updateImportProgress(role: AdminRole, job: PdfImportJobRecord): Result<Unit> = try {
        requireUid()
        requireContentManager(role)
        if (job.id.isBlank()) return Result.failure(IllegalArgumentException("Missing importId"))
        db.collection("pdfImports").document(job.id).update(
            mapOf(
                "totalPages" to job.totalPages,
                "pagesProcessed" to job.pagesProcessed,
                "lastCompletedPage" to job.lastCompletedPage,
                "currentStage" to job.currentStage.take(80),
                "status" to job.status,
                "extractedCount" to job.extractedCount,
                "approvedCount" to job.approvedCount,
                "publishedCount" to job.publishedCount,
                "needsReviewCount" to job.needsReviewCount,
                "failedPages" to job.failedPages,
                "errorMessages" to job.errorMessages.take(50).map { it.take(400) },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("pdfImportJobs").document(job.id).set(
            mapOf(
                "importId" to job.id,
                "status" to job.status,
                "stage" to job.currentStage.take(80),
                "pagesProcessed" to job.pagesProcessed,
                "totalPages" to job.totalPages,
                "lastCompletedPage" to job.lastCompletedPage,
                "failedPages" to job.failedPages,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "pdfImports/${job.id}")
        Result.failure(e)
    }

    suspend fun saveAnswerKeyDoc(
        role: AdminRole,
        importId: String,
        fileName: String,
        entries: List<AnswerKeyEntry>
    ): Result<Unit> = try {
        val uid = requireUid()
        requireContentManager(role)
        db.collection("answerKeys").document(importId).set(
            mapOf(
                "importId" to importId,
                "fileName" to fileName.take(200),
                "entryCount" to entries.size,
                "entries" to entries.map { e ->
                    mapOf(
                        "section" to e.section.take(40),
                        "subject" to e.subject.take(60),
                        "paperCode" to e.paperCode.take(40),
                        "questionNumber" to e.questionNumber,
                        "answerText" to e.answerText.take(200),
                        "answerIndex" to e.answerIndex
                    )
                },
                "uploadedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "answerKeys/$importId")
        Result.failure(e)
    }

    private fun extractedToMap(q: ExtractedQuestionRecord, uid: String, isCreate: Boolean): HashMap<String, Any> {
        val map = hashMapOf<String, Any>(
            "importId" to q.importId.take(128),
            "questionNumber" to q.questionNumber,
            "exam" to q.exam.take(60),
            "year" to q.year,
            "classLevel" to q.classLevel.take(30),
            "subject" to q.subject.take(60),
            "chapter" to q.chapter.take(140),
            "topic" to q.topic.take(140),
            "section" to q.section.take(40),
            "paperCode" to q.paperCode.take(40),
            "questionType" to q.questionType.take(40),
            "questionText" to q.questionText.take(4000),
            "options" to q.options.take(6).map { it.take(1000) },
            "correctAnswerIndices" to q.correctAnswerIndices.take(6),
            "correctAnswerText" to q.correctAnswerText.take(1000),
            "answerSource" to q.answerSource.take(32),
            "explanation" to q.explanation.take(5000),
            "formula" to q.formula.take(600),
            "difficulty" to q.difficulty.take(20),
            "marks" to q.marks,
            "negativeMarks" to q.negativeMarks,
            "internalChoice" to q.internalChoice.take(400),
            "subQuestions" to q.subQuestions.take(10).map { it.take(600) },
            "sourcePages" to q.sourcePages.take(20),
            "diagramRequired" to q.diagramRequired,
            "diagramRegionHint" to q.diagramRegionHint.take(400),
            "diagramLocalPath" to q.diagramLocalPath.take(400),
            "diagramUrl" to q.diagramUrl.take(400),
            "duplicateStatus" to q.duplicateStatus.take(32),
            "duplicateMatchId" to q.duplicateMatchId.take(128),
            "uncertainFlag" to q.uncertainFlag,
            "uncertaintyNote" to q.uncertaintyNote.take(600),
            "premiumAccessFlag" to q.premiumAccessFlag,
            "reviewStatus" to q.reviewStatus.lowercase().takeIf { it in listOf("pending", "approved", "rejected") }.orEmpty().ifBlank { "pending" },
            "publicationStatus" to q.publicationStatus.lowercase().takeIf { it in listOf("draft", "published", "archived") }.orEmpty().ifBlank { "draft" },
            "publishedQuestionId" to q.publishedQuestionId.take(128),
            "updatedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (q.correctAnswerIndex != null) {
            map["correctAnswerIndex"] = q.correctAnswerIndex
        } else {
            map["correctAnswerIndex"] = FieldValue.delete()
        }
        if (isCreate) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }

    suspend fun saveExtractedQuestionsBatch(
        role: AdminRole,
        questions: List<ExtractedQuestionRecord>
    ): Result<List<String>> = try {
        val uid = requireUid()
        requireContentManager(role)
        if (questions.isEmpty()) return Result.success(emptyList())
        val savedIds = mutableListOf<String>()
        questions.chunked(200).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { q ->
                val isNew = q.id.isBlank()
                val ref = if (isNew) db.collection("extractedQuestions").document()
                else db.collection("extractedQuestions").document(q.id)
                batch.set(ref, extractedToMap(q, uid, isCreate = isNew), SetOptions.merge())
                savedIds.add(ref.id)
            }
            batch.commit().await()
        }
        Result.success(savedIds)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "extractedQuestions")
        Result.failure(e)
    }

    suspend fun saveSingleExtractedQuestion(
        role: AdminRole,
        question: ExtractedQuestionRecord
    ): Result<String> = try {
        val uid = requireUid()
        requireContentManager(role)
        val isNew = question.id.isBlank()
        val ref = if (isNew) db.collection("extractedQuestions").document()
        else db.collection("extractedQuestions").document(question.id)
        val map = extractedToMap(question, uid, isCreate = isNew)
        if (!isNew && question.correctAnswerIndex == null) {
            ref.set(map, SetOptions.merge()).await()
        } else {
            ref.set(map, SetOptions.merge()).await()
        }
        if (question.diagramLocalPath.isNotBlank()) {
            db.collection("questionAssets").document(ref.id).set(
                mapOf(
                    "importId" to question.importId.take(128),
                    "extractedQuestionId" to ref.id,
                    "localPath" to question.diagramLocalPath.take(400),
                    "regionHint" to question.diagramRegionHint.take(400),
                    "sourcePage" to (question.sourcePages.firstOrNull() ?: 1),
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "extractedQuestions")
        Result.failure(e)
    }

    suspend fun deleteExtractedQuestion(role: AdminRole, questionId: String): Result<Unit> = try {
        requireUid()
        requireContentManager(role)
        db.collection("extractedQuestions").document(questionId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun archiveImport(role: AdminRole, importId: String, archived: Boolean): Result<Unit> = try {
        requireUid()
        requireContentManager(role)
        db.collection("pdfImports").document(importId).update(
            mapOf(
                "archivedFlag" to archived,
                "status" to if (archived) "ARCHIVED" else "REVIEW_READY",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        adminRepo.logAudit(
            role,
            if (archived) "ARCHIVE_PDF_IMPORT" else "RESTORE_PDF_IMPORT",
            "pdf_import",
            importId
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun markSourcePdfRemoved(role: AdminRole, importId: String): Result<Unit> = try {
        requireUid()
        requireContentManager(role)
        db.collection("pdfImports").document(importId).update(
            mapOf(
                "sourceRemovedFlag" to true,
                "localPdfPath" to "",
                "answerKeyLocalPath" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        adminRepo.logAudit(role, "REMOVE_TEMP_PDF_SOURCE", "pdf_import", importId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Publishes ONLY validated, approved questions into `questionBank` and optionally creates
     * a `mockTestConfigurations` document for complete mock examinations.
     */
    suspend fun publishExtractedQuestions(
        role: AdminRole,
        importId: String,
        selectedQuestions: List<ExtractedQuestionRecord>,
        target: PdfPublishTarget,
        mockTitle: String = "",
        mockDurationMinutes: Int = 60,
        mockInstructions: String = ""
    ): Result<Int> = try {
        val uid = requireUid()
        requireContentManager(role)
        if (selectedQuestions.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one approved question to publish."))
        }
        val invalid = selectedQuestions.mapNotNull { q ->
            val v = PdfImportLogic.validateForPublish(q)
            if (!v.isValid) "Q${q.questionNumber}: ${v.blockingReasons.first()}" else null
        }
        if (invalid.isNotEmpty()) {
            return Result.failure(
                IllegalStateException("Resolve issues before publishing:\n${invalid.take(4).joinToString("\n")}")
            )
        }

        val pubStatus = if (target == PdfPublishTarget.BANK_DRAFT) "DRAFT" else "PUBLISHED"
        var published = 0
        val subjects = linkedSetOf<String>()
        var totalMarks = 0.0
        var maxNegative = 0.0

        selectedQuestions.forEach { q ->
            val bankType = PdfQuestionType.fromCode(q.questionType).toBankTypeCode()
            val tags = buildList {
                add("pdf_import")
                add(target.code.lowercase())
                if (q.premiumAccessFlag || target == PdfPublishTarget.PREMIUM_PRACTICE) add("premium")
                if (target == PdfPublishTarget.BATTLE_BANK) add("battle_ready")
                if (target == PdfPublishTarget.PREVIOUS_YEAR) add("pyq_${q.year}")
                if (q.section.isNotBlank()) add("section_${q.section.lowercase()}")
                if (q.diagramRequired) add("diagram")
            }.distinct()

            val bankRecord = AdminQuestionRecord(
                id = q.publishedQuestionId,
                exam = q.exam.ifBlank { "KCET" },
                academicYear = q.year.toString(),
                classLevel = q.classLevel.ifBlank { "Class 12" },
                subject = q.subject.ifBlank { "Physics" },
                chapter = q.chapter.ifBlank { "General" },
                topic = q.topic,
                difficulty = q.difficulty.uppercase().takeIf { it in listOf("EASY", "MEDIUM", "HARD") } ?: "MEDIUM",
                questionType = bankType,
                questionText = q.questionText.trim(),
                diagramUrl = q.diagramUrl.ifBlank { q.diagramLocalPath },
                options = if (q.options.size >= 4) q.options.take(4) else q.options + List(4 - q.options.size) { "" },
                correctAnswer = PdfImportLogic.formatAnswerDisplay(q).ifBlank { "Subjective" },
                explanation = q.explanation,
                formula = q.formula,
                source = "PDF Import ($importId) · P${q.sourcePages.joinToString(",")}",
                tags = tags,
                reviewStatus = "APPROVED",
                publicationStatus = pubStatus,
                publishedFlag = pubStatus == "PUBLISHED",
                aiGeneratedFlag = q.answerSource == "ai_suggested",
                createdByUid = uid,
                updatedByUid = uid
            )
            val savedId = adminRepo.saveQuestion(role, bankRecord).getOrThrow()
            subjects.add(bankRecord.subject)
            totalMarks += q.marks
            if (q.negativeMarks > maxNegative) maxNegative = q.negativeMarks

            saveSingleExtractedQuestion(
                role,
                q.copy(
                    publicationStatus = if (pubStatus == "PUBLISHED") "published" else "draft",
                    publishedQuestionId = savedId
                )
            )
            published++
        }

        if (target == PdfPublishTarget.MOCK_TEST && published > 0) {
            val first = selectedQuestions.first()
            adminRepo.saveMockTest(
                role,
                MockTestConfiguration(
                    title = mockTitle.ifBlank { "${first.exam} ${first.year} Imported Mock Test" },
                    description = "Imported from PDF job $importId ($published questions).",
                    exam = first.exam.ifBlank { "KCET" },
                    academicYear = first.year.toString(),
                    subjects = subjects.toList(),
                    questionCount = published,
                    durationMinutes = mockDurationMinutes.coerceIn(5, 360),
                    maxMarks = totalMarks.coerceAtLeast(published.toDouble()),
                    negativeMarking = maxNegative,
                    instructions = mockInstructions.ifBlank { "Attempt all questions within the allotted time." },
                    accessTier = if (selectedQuestions.any { it.premiumAccessFlag }) "PRO" else "FREE",
                    status = "PUBLISHED"
                )
            )
        }

        // Refresh import job counters
        val jobSnap = db.collection("pdfImports").document(importId).get().await()
        val prevPub = (jobSnap.getLong("publishedCount") ?: 0L).toInt()
        db.collection("pdfImports").document(importId).update(
            mapOf(
                "publishedCount" to (prevPub + if (pubStatus == "PUBLISHED") published else 0),
                "status" to if (pubStatus == "PUBLISHED") "COMPLETED" else "REVIEW_READY",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        adminRepo.logAudit(
            role,
            "PUBLISH_PDF_QUESTIONS",
            "pdf_import",
            importId,
            changesSummary = "target=${target.code} count=$published"
        )
        Result.success(published)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "questionBank")
        Result.failure(e)
    }
}
