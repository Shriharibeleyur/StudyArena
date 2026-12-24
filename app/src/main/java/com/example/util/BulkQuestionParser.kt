package com.example.util

import com.example.model.AdminQuestionRecord
import com.example.model.BulkImportResult
import com.example.model.BulkImportRow
import com.example.model.QuestionType
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BulkQuestionParser {

    val CSV_HEADER = "exam,class,subject,chapter,topic,difficulty,questionType,question,optionA,optionB,optionC,optionD,correctAnswer,explanation,source"

    fun csvTemplate(): String = buildString {
        appendLine(CSV_HEADER)
        appendLine("KCET,Class 12,Physics,Electrostatics,Coulomb's Law,MEDIUM,SINGLE_MCQ,\"Force between two unit charges 1 m apart in vacuum is?\",\"9×10⁹ N\",\"1 N\",\"8.85×10⁻¹² N\",\"0 N\",\"A\",\"By Coulomb's law F = kq1q2/r^2\",\"NCERT Class 12\"")
    }

    fun jsonTemplate(): String = JSONArray().put(
        JSONObject().apply {
            put("exam", "KCET")
            put("class", "Class 12")
            put("subject", "Chemistry")
            put("chapter", "Solutions")
            put("topic", "Molarity")
            put("difficulty", "EASY")
            put("questionType", "SINGLE_MCQ")
            put("question", "What is the SI unit of molarity?")
            put("optionA", "mol/L")
            put("optionB", "mol/kg")
            put("optionC", "g/L")
            put("optionD", "eq/L")
            put("correctAnswer", "A")
            put("explanation", "Molarity is moles of solute per litre of solution.")
            put("source", "NCERT")
        }
    ).toString(2)

    fun parse(
        fileName: String,
        content: String,
        existingQuestions: List<AdminQuestionRecord>,
        adminUid: String
    ): BulkImportResult {
        val isJson = fileName.lowercase().endsWith(".json") || content.trimStart().startsWith("[")
        val existingSet = existingQuestions.map { normalizeText(it.questionText) }.toHashSet()
        val seenInFile = mutableSetOf<String>()
        val rawRows = if (isJson) parseJsonRows(content) else parseCsvRows(content)

        val evaluated = rawRows.mapIndexed { idx, map ->
            val rowNum = idx + 1
            val exam = map["exam"].orEmpty().trim()
            val classLevel = map["class"].orEmpty().trim().ifBlank { "Class 12" }
            val subject = map["subject"].orEmpty().trim()
            val chapter = map["chapter"].orEmpty().trim()
            val topic = map["topic"].orEmpty().trim()
            val difficulty = map["difficulty"].orEmpty().trim().uppercase().ifBlank { "MEDIUM" }
            val qTypeRaw = map["questionType"].orEmpty().trim().uppercase().ifBlank { "SINGLE_MCQ" }
            val questionText = map["question"].orEmpty().trim()
            val optA = map["optionA"].orEmpty().trim()
            val optB = map["optionB"].orEmpty().trim()
            val optC = map["optionC"].orEmpty().trim()
            val optD = map["optionD"].orEmpty().trim()
            val correctAnswer = map["correctAnswer"].orEmpty().trim()
            val explanation = map["explanation"].orEmpty().trim()
            val source = map["source"].orEmpty().trim()

            val errors = mutableListOf<String>()
            if (exam.isBlank()) errors += "Missing exam"
            if (subject.isBlank()) errors += "Missing subject"
            if (chapter.isBlank()) errors += "Missing chapter"
            if (questionText.length < 5) errors += "Question text too short"
            if (difficulty !in listOf("EASY", "MEDIUM", "HARD")) errors += "Invalid difficulty ($difficulty)"
            val qType = QuestionType.fromCode(qTypeRaw)
            if (qTypeRaw != qType.code) errors += "Unknown questionType ($qTypeRaw)"
            if (qType == QuestionType.SINGLE_MCQ || qType == QuestionType.MULTI_MCQ || qType == QuestionType.ASSERTION_REASON) {
                if (optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                    errors += "MCQ requires options A-D"
                }
            }
            if (correctAnswer.isBlank()) errors += "Missing correctAnswer"

            val norm = normalizeText(questionText)
            val isDup = norm.isNotBlank() && (norm in existingSet || !seenInFile.add(norm))

            val record = AdminQuestionRecord(
                exam = exam.ifBlank { "KCET" },
                classLevel = classLevel,
                subject = subject.ifBlank { "Physics" },
                chapter = chapter,
                topic = topic,
                difficulty = if (difficulty in listOf("EASY", "MEDIUM", "HARD")) difficulty else "MEDIUM",
                questionType = qType.code,
                questionText = questionText,
                options = listOf(optA, optB, optC, optD),
                correctAnswer = correctAnswer,
                explanation = explanation,
                source = source,
                reviewStatus = "PENDING_REVIEW",
                publicationStatus = "DRAFT",
                publishedFlag = false,
                createdByUid = adminUid,
                updatedByUid = adminUid
            )
            BulkImportRow(rowNumber = rowNum, record = record, errors = errors, isDuplicate = isDup)
        }

        return BulkImportResult(
            fileName = fileName,
            format = if (isJson) "JSON" else "CSV",
            rows = evaluated
        )
    }

    fun buildRejectedReportCsv(result: BulkImportResult): String = buildString {
        appendLine("row,status,reasons,question")
        result.rows.filter { !it.isValid }.forEach { row ->
            val status = if (row.isDuplicate) "DUPLICATE" else "INVALID"
            val reasons = row.errors.joinToString("; ").ifBlank { "Duplicate question text" }
            val safeQ = row.record.questionText.replace("\"", "\"\"")
            appendLine("${row.rowNumber},$status,\"$reasons\",\"$safeQ\"")
        }
    }

    private fun parseJsonRows(content: String): List<Map<String, String>> {
        val arr = JSONArray(content.trim())
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k, ""))
                }
            }
        }
    }

    private fun parseCsvRows(content: String): List<Map<String, String>> {
        val lines = content.replace("\r\n", "\n").split("\n").filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        val headers = splitCsvLine(lines.first()).map { it.trim() }
        return lines.drop(1).map { line ->
            val values = splitCsvLine(line)
            buildMap {
                headers.forEachIndexed { idx, h ->
                    put(h, values.getOrNull(idx).orEmpty())
                }
            }
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(c)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    private fun normalizeText(text: String): String =
        text.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").take(180)
}

object AdminFormatters {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    fun formatInr(amount: Number): String = inrFormat.format(amount)

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    /**
     * Lightweight offline-safe math/chemical notation renderer for KaTeX-like LaTeX snippets
     * inside Jetpack Compose without requiring heavy WebViews on 4GB RAM devices.
     */
    fun prettifyMath(input: String): String {
        if (input.isBlank()) return input
        return input
            .replace("$$", "")
            .replace("$", "")
            .replace("\\times", "×")
            .replace("\\div", "÷")
            .replace("\\pm", "±")
            .replace("\\sqrt", "√")
            .replace("\\pi", "π")
            .replace("\\theta", "θ")
            .replace("\\alpha", "α")
            .replace("\\beta", "β")
            .replace("\\gamma", "γ")
            .replace("\\lambda", "λ")
            .replace("\\omega", "ω")
            .replace("\\Delta", "Δ")
            .replace("\\Sigma", "Σ")
            .replace("\\infty", "∞")
            .replace("\\rightarrow", "→")
            .replace("\\to", "→")
            .replace("\\leq", "≤")
            .replace("\\geq", "≥")
            .replace("\\neq", "≠")
            .replace("^2", "²")
            .replace("^3", "³")
            .replace("^0", "⁰")
            .replace("^1", "¹")
            .replace("^-1", "⁻¹")
            .replace("^-2", "⁻²")
            .replace("_0", "₀")
            .replace("_1", "₁")
            .replace("_2", "₂")
            .replace("_3", "₃")
            .replace("_4", "₄")
            .replace("\\frac{", "(")
            .replace("}{", ") / (")
            .replace("}", ")")
            .replace("{", "")
    }
}
