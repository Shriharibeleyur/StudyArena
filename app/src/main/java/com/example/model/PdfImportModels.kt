package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.max

// ---------------- PDF IMPORT ENUMS ----------------

enum class PdfImportMode(
    val code: String,
    val title: String,
    val subtitle: String,
    val preservesOriginalWording: Boolean
) {
    EXTRACT_EXISTING(
        code = "EXTRACT_EXISTING",
        title = "Extract Existing Questions",
        subtitle = "Preserve exact wording, numbers, options, math, diagrams & sections",
        preservesOriginalWording = true
    ),
    GENERATE_NEW(
        code = "GENERATE_NEW",
        title = "Generate New Questions",
        subtitle = "Create original practice questions grounded in uploaded material",
        preservesOriginalWording = false
    ),
    IMPORT_MOCK_TEST(
        code = "IMPORT_MOCK_TEST",
        title = "Import Complete Mock Test",
        subtitle = "Convert full exam paper with sections, order, marks & duration",
        preservesOriginalWording = true
    ),
    EXTRACT_AND_CLASSIFY(
        code = "EXTRACT_AND_CLASSIFY",
        title = "Extract & Classify",
        subtitle = "Extract questions and auto-tag exam, class, subject, chapter & difficulty",
        preservesOriginalWording = true
    )
}

enum class PdfAnswerSource(val code: String, val label: String) {
    EXTRACTED("extracted", "Extracted"),
    AI_SUGGESTED("ai_suggested", "AI Suggested"),
    MANUAL_VERIFIED("manual_verified", "Verified"),
    MISSING("missing", "Missing"),
    CONFLICTING("conflicting", "Conflicting");

    companion object {
        fun fromCode(code: String?): PdfAnswerSource =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MISSING
    }
}

enum class PdfDuplicateStatus(val code: String, val label: String) {
    UNIQUE("UNIQUE", "Unique"),
    EXACT_DUPLICATE("EXACT_DUPLICATE", "Exact Duplicate"),
    POSSIBLE_DUPLICATE("POSSIBLE_DUPLICATE", "Possible Duplicate");

    companion object {
        fun fromCode(code: String?): PdfDuplicateStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNIQUE
    }
}

enum class PdfQuestionType(val code: String, val label: String, val requiresOptions: Boolean) {
    SINGLE_MCQ("single_mcq", "Single Correct MCQ", true),
    MULTI_MCQ("multi_mcq", "Multiple Correct MCQ", true),
    NUMERICAL("numerical", "Numerical Answer", false),
    FILL_BLANK("fill_blank", "Fill in the Blanks", false),
    ASSERTION_REASON("assertion_reason", "Assertion & Reason", true),
    MATCH_FOLLOWING("match_following", "Match the Following", true),
    TRUE_FALSE("true_false", "True or False", true),
    SHORT_ANSWER("short_answer", "Short Answer", false),
    LONG_ANSWER("long_answer", "Long Answer", false),
    DERIVATION("derivation", "Derivation", false),
    CASE_STUDY("case_study", "Case Study", false),
    DIAGRAM_BASED("diagram_based", "Diagram Based", false);

    /**
     * Maps extended PDF question types cleanly to the Firestore questionBank schema enum.
     */
    fun toBankTypeCode(): String = when (this) {
        SINGLE_MCQ -> "SINGLE_MCQ"
        MULTI_MCQ -> "MULTI_MCQ"
        NUMERICAL, FILL_BLANK -> "NUMERICAL"
        ASSERTION_REASON -> "ASSERTION_REASON"
        MATCH_FOLLOWING -> "MATCH"
        TRUE_FALSE -> "SINGLE_MCQ"
        SHORT_ANSWER -> "SHORT_ANSWER"
        LONG_ANSWER, DERIVATION, CASE_STUDY -> "LONG_ANSWER"
        DIAGRAM_BASED -> "SHORT_ANSWER"
    }

    companion object {
        fun fromCode(code: String?): PdfQuestionType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
                ?: when (code?.uppercase()) {
                    "SINGLE_MCQ" -> SINGLE_MCQ
                    "MULTI_MCQ" -> MULTI_MCQ
                    "NUMERICAL" -> NUMERICAL
                    "ASSERTION_REASON" -> ASSERTION_REASON
                    "MATCH" -> MATCH_FOLLOWING
                    "SHORT_ANSWER" -> SHORT_ANSWER
                    "LONG_ANSWER" -> LONG_ANSWER
                    else -> SINGLE_MCQ
                }
    }
}

enum class PdfPublishTarget(val code: String, val label: String, val description: String) {
    CHAPTER_PRACTICE("CHAPTER_PRACTICE", "Chapter-wise Practice", "Publish approved questions into subject/chapter bank"),
    MOCK_TEST("MOCK_TEST", "Complete Mock Examination", "Create a timed mock test from approved questions"),
    BATTLE_BANK("BATTLE_BANK", "Multiplayer Battle Bank", "Tag MCQs for live 1v1 StudyArena battles"),
    PREVIOUS_YEAR("PREVIOUS_YEAR", "Previous-Year Paper", "Publish as a tagged previous-year question paper"),
    PREMIUM_PRACTICE("PREMIUM_PRACTICE", "Premium Practice Material", "Publish with Pro/Premium access tier"),
    BANK_DRAFT("BANK_DRAFT", "Save as Bank Draft", "Store in questionBank without publishing to students")
}

object PdfImportCatalog {
    const val DEFAULT_MAX_FILE_MB = 25
    val exams = listOf(
        "KCET", "JEE Main", "JEE Advanced", "NEET",
        "Karnataka 1st PUC", "Karnataka 2nd PUC", "CBSE", "Custom"
    )
    val academicLevels = listOf("Class 11", "Class 12", "Both")
    val subjects = listOf(
        "Auto Detect", "Physics", "Chemistry", "Mathematics", "Biology", "Mixed Subjects"
    )
    val paperTypes = listOf(
        "Previous-year question paper", "Model question paper", "Sample paper",
        "Mock examination", "Textbook", "Question bank", "Revision material", "Custom document"
    )
    val languages = listOf("English", "Kannada", "Hindi")
    val difficulties = listOf("Easy", "Medium", "Hard", "Mixed")
}

// ---------------- CONFIGURATION & LOCAL DOCUMENT META ----------------

data class PdfDocumentMeta(
    val fileName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val localPath: String,
    val mimeType: String = "application/pdf",
    val isAnswerKey: Boolean = false
)

sealed interface PdfValidationOutcome {
    data object Valid : PdfValidationOutcome
    data class Invalid(val message: String) : PdfValidationOutcome
}

data class PdfImportConfig(
    val mode: PdfImportMode = PdfImportMode.EXTRACT_EXISTING,
    val exam: String = "KCET",
    val customExamName: String = "",
    val academicLevel: String = "Class 12",
    val subject: String = "Auto Detect",
    val paperType: String = "Previous-year question paper",
    val examYear: Int = 2025,
    val paperTitle: String = "",
    val chapter: String = "",
    val topic: String = "",
    val language: String = "English",
    val pageRange: String = "",
    val difficulty: String = "Mixed",
    val marksPerQuestion: Double = 1.0,
    val negativeMarking: Double = 0.0,
    val premiumAccess: Boolean = false,
    val generateQuestionCount: Int = 10,
    val mockDurationMinutes: Int = 60,
    val mockInstructions: String = "",
    val autoDetectChapters: Boolean = true,
    val extractAnswerOptions: Boolean = true,
    val extractDiagrams: Boolean = true,
    val extractAnswerKey: Boolean = true,
    val generateMissingSolutions: Boolean = false,
    val generateDetailedExplanations: Boolean = true,
    val detectDuplicates: Boolean = true,
    val preserveOriginalNumbering: Boolean = true,
    val preserveSectionInfo: Boolean = true
) {
    val effectiveExam: String
        get() = if (exam == "Custom" && customExamName.isNotBlank()) customExamName.trim() else exam
}

// ---------------- FIRESTORE ENTITIES ----------------

@Keep
@IgnoreExtraProperties
data class PdfImportJobRecord(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val localPdfPath: String = "",
    val answerKeyFileName: String = "",
    val answerKeyLocalPath: String = "",
    val importMode: String = PdfImportMode.EXTRACT_EXISTING.code,
    val exam: String = "KCET",
    val academicLevel: String = "Class 12",
    val subject: String = "Auto Detect",
    val paperType: String = "Previous-year question paper",
    val paperTitle: String = "",
    val examYear: Int = 2025,
    val language: String = "English",
    val totalPages: Int = 0,
    val pagesProcessed: Int = 0,
    val lastCompletedPage: Int = 0,
    val currentStage: String = "READY",
    val status: String = "PROCESSING", // PROCESSING, REVIEW_READY, COMPLETED, FAILED, CANCELLED, ARCHIVED
    val extractedCount: Int = 0,
    val approvedCount: Int = 0,
    val publishedCount: Int = 0,
    val needsReviewCount: Int = 0,
    val failedPages: List<Int> = emptyList(),
    val errorMessages: List<String> = emptyList(),
    val sourceRemovedFlag: Boolean = false,
    val archivedFlag: Boolean = false,
    val premiumAccessFlag: Boolean = false,
    val uploadedByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExtractedQuestionRecord(
    @DocumentId val id: String = "",
    val importId: String = "",
    val questionNumber: Int = 0,
    val exam: String = "KCET",
    val year: Int = 2025,
    val classLevel: String = "12",
    val subject: String = "Physics",
    val chapter: String = "",
    val topic: String = "",
    val section: String = "A",
    val paperCode: String = "",
    val questionType: String = PdfQuestionType.SINGLE_MCQ.code,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswerIndex: Int? = null,
    val correctAnswerIndices: List<Int> = emptyList(),
    val correctAnswerText: String = "",
    val answerSource: String = PdfAnswerSource.MISSING.code,
    val explanation: String = "",
    val formula: String = "",
    val difficulty: String = "Medium",
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val internalChoice: String = "",
    val subQuestions: List<String> = emptyList(),
    val sourcePages: List<Int> = emptyList(),
    val diagramRequired: Boolean = false,
    val diagramRegionHint: String = "",
    val diagramLocalPath: String = "",
    val diagramUrl: String = "",
    val duplicateStatus: String = PdfDuplicateStatus.UNIQUE.code,
    val duplicateMatchId: String = "",
    val uncertainFlag: Boolean = false,
    val uncertaintyNote: String = "",
    val premiumAccessFlag: Boolean = false,
    val reviewStatus: String = "pending", // pending, approved, rejected
    val publicationStatus: String = "draft", // draft, published, archived
    val publishedQuestionId: String = "",
    val updatedByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnswerKeyEntry(
    val section: String = "",
    val subject: String = "",
    val paperCode: String = "",
    val questionNumber: Int = 0,
    val answerText: String = "",
    val answerIndex: Int? = null
)

data class PdfLiveProgressState(
    val importId: String = "",
    val stage: String = "Idle",
    val isRunning: Boolean = false,
    val isCancelled: Boolean = false,
    val pagesProcessed: Int = 0,
    val totalPages: Int = 0,
    val questionsExtracted: Int = 0,
    val questionsNeedingReview: Int = 0,
    val failedPages: List<Int> = emptyList(),
    val errorMessages: List<String> = emptyList()
)

data class PdfPublishValidation(
    val isValid: Boolean,
    val blockingReasons: List<String>
)

// ---------------- PURE VALIDATION, DEDUP & MATCHING HELPERS ----------------

object PdfImportLogic {

    fun validatePdfFileMeta(
        fileName: String,
        mimeType: String?,
        sizeBytes: Long,
        maxSizeMb: Int = PdfImportCatalog.DEFAULT_MAX_FILE_MB
    ): PdfValidationOutcome {
        val cleanName = fileName.trim()
        val isPdfMime = mimeType == null || mimeType.equals("application/pdf", ignoreCase = true) ||
            mimeType.equals("application/octet-stream", ignoreCase = true)
        val isPdfExt = cleanName.endsWith(".pdf", ignoreCase = true)
        if (!isPdfExt && !mimeType.equals("application/pdf", ignoreCase = true)) {
            return PdfValidationOutcome.Invalid("Unsupported file type. Please select a PDF document (.pdf).")
        }
        if (!isPdfMime) {
            return PdfValidationOutcome.Invalid("Unsupported MIME type ($mimeType). Only PDF files are accepted.")
        }
        if (sizeBytes <= 0L) {
            return PdfValidationOutcome.Invalid("This file is empty or unreadable.")
        }
        val maxBytes = maxSizeMb.coerceIn(1, 100) * 1024L * 1024L
        if (sizeBytes > maxBytes) {
            return PdfValidationOutcome.Invalid("File size exceeds the ${maxSizeMb} MB limit. Select a smaller PDF or split by chapter.")
        }
        return PdfValidationOutcome.Valid
    }

    /**
     * Parses ranges like "1-5, 8, 10-12" into sorted unique 1-based page numbers within [1, totalPages].
     * Blank input returns all pages [1..totalPages].
     */
    fun parsePageRange(rawRange: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val trimmed = rawRange.trim()
        if (trimmed.isEmpty()) return (1..totalPages).toList()

        val result = sortedSetOf<Int>()
        trimmed.split(',', ';').forEach { token ->
            val part = token.trim()
            if (part.isEmpty()) return@forEach
            if ('-' in part) {
                val bounds = part.split('-', limit = 2).map { it.trim().toIntOrNull() }
                val start = bounds.getOrNull(0)
                val end = bounds.getOrNull(1)
                if (start != null && end != null) {
                    val lo = minOf(start, end).coerceIn(1, totalPages)
                    val hi = maxOf(start, end).coerceIn(1, totalPages)
                    for (p in lo..hi) result.add(p)
                }
            } else {
                part.toIntOrNull()?.takeIf { it in 1..totalPages }?.let { result.add(it) }
            }
        }
        return if (result.isEmpty()) (1..totalPages).toList() else result.toList()
    }

    fun normalizeQuestionForDedup(text: String): String =
        text.lowercase()
            .replace(Regex("\\\\[a-z]+"), " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun tokenJaccardSimilarity(a: String, b: String): Double {
        val tokensA = a.split(' ').filter { it.length > 2 }.toSet()
        val tokensB = b.split(' ').filter { it.length > 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
        val intersection = tokensA.intersect(tokensB).size.toDouble()
        val union = max(tokensA.union(tokensB).size, 1).toDouble()
        return intersection / union
    }

    fun classifyDuplicate(
        candidateText: String,
        candidateOptions: List<String>,
        existingQuestions: List<AdminQuestionRecord>
    ): Pair<PdfDuplicateStatus, String> {
        val normCandidate = normalizeQuestionForDedup(candidateText)
        if (normCandidate.length < 8) return PdfDuplicateStatus.UNIQUE to ""
        val normCandOpts = candidateOptions.map { normalizeQuestionForDedup(it) }.filter { it.isNotEmpty() }.toSet()

        var bestPossibleId = ""
        var bestScore = 0.0

        for (existing in existingQuestions) {
            val normExisting = normalizeQuestionForDedup(existing.questionText)
            if (normExisting.isEmpty()) continue
            if (normCandidate == normExisting) {
                return PdfDuplicateStatus.EXACT_DUPLICATE to existing.id
            }
            val textSim = tokenJaccardSimilarity(normCandidate, normExisting)
            val normExOpts = existing.options.map { normalizeQuestionForDedup(it) }.filter { it.isNotEmpty() }.toSet()
            val optBoost = if (normCandOpts.isNotEmpty() && normCandOpts == normExOpts) 0.15 else 0.0
            val totalScore = (textSim + optBoost).coerceAtMost(1.0)
            if (totalScore >= 0.92) {
                return PdfDuplicateStatus.EXACT_DUPLICATE to existing.id
            }
            if (totalScore >= 0.72 && totalScore > bestScore) {
                bestScore = totalScore
                bestPossibleId = existing.id
            }
        }
        return if (bestPossibleId.isNotEmpty()) {
            PdfDuplicateStatus.POSSIBLE_DUPLICATE to bestPossibleId
        } else {
            PdfDuplicateStatus.UNIQUE to ""
        }
    }

    /**
     * Matches answer key entries strictly by (questionNumber, section, subject, paperCode)
     * so restarted numbering across sections never cross-contaminates answers.
     */
    fun matchAnswerKeyEntry(
        questionNumber: Int,
        section: String,
        subject: String,
        paperCode: String,
        entries: List<AnswerKeyEntry>
    ): AnswerKeyEntry? {
        if (questionNumber <= 0 || entries.isEmpty()) return null
        val qSec = section.trim().uppercase()
        val qSub = subject.trim().lowercase()
        val qCode = paperCode.trim().uppercase()

        val candidates = entries.filter { it.questionNumber == questionNumber }
        if (candidates.isEmpty()) return null

        // 1. Exact section + subject + paperCode match
        candidates.firstOrNull {
            val sameSec = it.section.trim().uppercase() == qSec && qSec.isNotEmpty()
            val sameSub = it.subject.trim().lowercase() == qSub && qSub.isNotEmpty()
            val sameCode = qCode.isEmpty() || it.paperCode.isBlank() || it.paperCode.trim().uppercase() == qCode
            sameSec && sameSub && sameCode
        }?.let { return it }

        // 2. Exact section match (when answer key omits subject)
        if (qSec.isNotEmpty()) {
            val secMatches = candidates.filter { it.section.trim().uppercase() == qSec }
            if (secMatches.size == 1) return secMatches.first()
        }

        // 3. Exact subject match (when answer key groups by subject without section letter)
        if (qSub.isNotEmpty()) {
            val subMatches = candidates.filter {
                it.section.isBlank() && it.subject.trim().lowercase() == qSub
            }
            if (subMatches.size == 1) return subMatches.first()
        }

        // 4. Only allow bare question-number match if unambiguous and neither side defines conflicting sections
        if (candidates.size == 1 && (candidates[0].section.isBlank() || qSec.isBlank())) {
            return candidates.first()
        }
        return null
    }

    fun validateForPublish(q: ExtractedQuestionRecord): PdfPublishValidation {
        val reasons = mutableListOf<String>()
        val qType = PdfQuestionType.fromCode(q.questionType)
        if (q.reviewStatus != "approved") {
            reasons.add("Must be approved before publishing")
        }
        if (q.questionText.trim().length < 5) {
            reasons.add("Question text is too short")
        }
        if (q.subject.isBlank()) {
            reasons.add("Subject is required")
        }
        if (q.chapter.isBlank()) {
            reasons.add("Chapter is required")
        }
        if (qType.requiresOptions && q.options.count { it.isNotBlank() } < 2) {
            reasons.add("Answer options are incomplete")
        }
        val hasAnswer = q.correctAnswerIndex != null ||
            q.correctAnswerIndices.isNotEmpty() ||
            q.correctAnswerText.isNotBlank()
        if (qType.requiresOptions && !hasAnswer) {
            reasons.add("Correct answer is unresolved")
        }
        if (q.answerSource == PdfAnswerSource.CONFLICTING.code) {
            reasons.add("Conflicting answer must be resolved manually")
        }
        if (q.diagramRequired && q.diagramLocalPath.isBlank() && q.diagramUrl.isBlank()) {
            reasons.add("Required diagram asset is missing")
        }
        return PdfPublishValidation(isValid = reasons.isEmpty(), blockingReasons = reasons)
    }

    fun formatAnswerDisplay(q: ExtractedQuestionRecord): String {
        val idx = q.correctAnswerIndex
        return when {
            idx != null && idx in 0..3 -> listOf("A", "B", "C", "D")[idx]
            q.correctAnswerIndices.isNotEmpty() ->
                q.correctAnswerIndices.sorted().mapNotNull { listOf("A", "B", "C", "D").getOrNull(it) }.joinToString(",")
            q.correctAnswerText.isNotBlank() -> q.correctAnswerText.trim()
            else -> ""
        }
    }

    fun formatFileSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.2f MB".format(mb) else "%.0f KB".format(bytes / 1024.0)
    }
}
