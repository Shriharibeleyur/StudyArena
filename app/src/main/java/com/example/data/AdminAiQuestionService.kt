package com.example.data

import android.util.Log
import com.example.model.AdminQuestionRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG_ADMIN_AI = "AdminAiQuestionSvc"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

class AdminAiQuestionService {

    private val questionListSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionText" to Schema.string(description = "Clear academic question statement"),
                        "options" to Schema.array(items = Schema.string(), description = "4 answer options for MCQ or empty array"),
                        "correctAnswer" to Schema.string(description = "Correct option letter A/B/C/D or exact numeric/text answer"),
                        "explanation" to Schema.string(description = "Step-by-step solution explanation"),
                        "formula" to Schema.string(description = "Relevant formula or law if applicable"),
                        "topic" to Schema.string(description = "Specific syllabus topic"),
                        "difficulty" to Schema.enumeration(listOf("EASY", "MEDIUM", "HARD")),
                        "sourceRef" to Schema.string(description = "Brief section or page hint if available")
                    ),
                    optionalProperties = listOf("formula", "sourceRef")
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = questionListSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "quota", "rate limit", "deadline exceeded").any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG_ADMIN_AI, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG_ADMIN_AI, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateDraftQuestions(
        exam: String,
        classLevel: String,
        subject: String,
        chapter: String,
        topic: String,
        pageRangeHint: String,
        count: Int,
        difficulty: String,
        questionType: String,
        language: String,
        includeExplanations: Boolean,
        includeFormulas: Boolean,
        sourceText: String,
        pdfBytes: ByteArray?,
        adminUid: String
    ): Result<List<AdminQuestionRecord>> = try {
        val safeCount = count.coerceIn(1, 15)
        val prompt = buildString {
            appendLine("You are an expert Indian competitive exam paper setter for $exam ($classLevel).")
            appendLine("Generate exactly $safeCount original, syllabus-accurate $questionType questions.")
            appendLine("Subject: $subject | Chapter: $chapter | Topic: ${topic.ifBlank { "Core concepts" }}")
            appendLine("Difficulty: $difficulty | Language: $language")
            if (pageRangeHint.isNotBlank()) appendLine("Focus on pages/sections: $pageRangeHint")
            appendLine("Include step-by-step explanation: $includeExplanations | Include formula: $includeFormulas")
            appendLine("Every question must be suitable for student review. Provide 4 distinct options for MCQ types.")
            if (sourceText.isNotBlank()) {
                appendLine("Reference material:")
                appendLine(sourceText.take(16000))
            }
        }

        val inputContent = content {
            if (pdfBytes != null && pdfBytes.size <= 15 * 1024 * 1024) {
                inlineData(pdfBytes, "application/pdf")
            }
            text(prompt)
        }

        val rawJson = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            Result.failure(IllegalStateException("Model returned an empty response."))
        } else {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("questions")
                ?: return Result.failure(IllegalStateException("No questions array returned."))
            val parsed = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val qText = obj.optString("questionText").trim()
                if (qText.isBlank()) return@mapNotNull null
                val optArr = obj.optJSONArray("options")
                val opts = if (optArr != null) {
                    (0 until optArr.length()).map { optArr.optString(it).trim() }.filter { it.isNotBlank() }
                } else emptyList()
                AdminQuestionRecord(
                    exam = exam,
                    classLevel = classLevel,
                    subject = subject,
                    chapter = chapter.ifBlank { "General" },
                    topic = obj.optString("topic").ifBlank { topic },
                    difficulty = obj.optString("difficulty").uppercase().takeIf { it in listOf("EASY", "MEDIUM", "HARD") } ?: difficulty,
                    questionType = questionType,
                    questionText = qText,
                    options = if (opts.size >= 4) opts.take(4) else listOf("", "", "", ""),
                    correctAnswer = obj.optString("correctAnswer").trim(),
                    explanation = obj.optString("explanation").trim(),
                    formula = obj.optString("formula").trim(),
                    source = obj.optString("sourceRef").ifBlank { "AI Draft ($exam)" },
                    reviewStatus = "PENDING_REVIEW",
                    publicationStatus = "DRAFT",
                    publishedFlag = false,
                    aiGeneratedFlag = true,
                    createdByUid = adminUid,
                    updatedByUid = adminUid
                )
            }
            Result.success(parsed)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG_ADMIN_AI, "Admin AI generation timed out", e)
        Result.failure(IllegalStateException("AI generation timed out. Try fewer questions or shorter notes."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG_ADMIN_AI, "Admin AI question generation failed", e)
        Result.failure(e)
    }
}
