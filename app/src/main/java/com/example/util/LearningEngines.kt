package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.core.content.FileProvider
import com.example.data.QuestionBank
import com.example.model.AdaptiveRecommendation
import com.example.model.ExamConfig
import com.example.model.Flashcard
import com.example.model.MockSessionResultData
import com.example.model.MockTestDef
import com.example.model.QuizAttempt
import com.example.model.QuizQuestion
import com.example.model.RevisionPlan
import com.example.model.RevisionTask
import com.example.model.SubjectMockStat
import com.example.model.TopicPerformance
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ---------------- SPACED REPETITION ENGINE (DETERMINISTIC) ----------------

object SpacedRepetitionEngine {
    // Initial revision milestones matching V2 spec: 1, 3, 7, 14, 30 days
    val INITIAL_INTERVALS = listOf(1, 3, 7, 14, 30)

    enum class Rating(val label: String, val quality: Int) {
        AGAIN("Again", 1),
        HARD("Hard", 3),
        GOOD("Good", 4),
        EASY("Easy", 5)
    }

    data class SrsUpdate(
        val intervalDays: Int,
        val repetitions: Int,
        val easeFactor: Double,
        val mastered: Boolean,
        val nextReviewAtMillis: Long
    )

    fun review(card: Flashcard, rating: Rating, nowMillis: Long = System.currentTimeMillis()): SrsUpdate {
        var ef = card.easeFactor.coerceIn(1.3, 3.2)
        var reps = card.repetitions.coerceAtLeast(0)
        val intervalDays: Int

        when (rating) {
            Rating.AGAIN -> {
                reps = 0
                ef = max(1.3, ef - 0.2)
                intervalDays = 1
            }
            Rating.HARD -> {
                reps = max(1, reps)
                ef = max(1.3, ef - 0.14)
                intervalDays = if (card.intervalDays <= 1) 2 else (card.intervalDays * 1.2).roundToInt().coerceAtLeast(2)
            }
            Rating.GOOD -> {
                intervalDays = when {
                    reps < INITIAL_INTERVALS.size -> INITIAL_INTERVALS[reps]
                    else -> (card.intervalDays * ef).roundToInt().coerceAtLeast(30)
                }
                reps += 1
            }
            Rating.EASY -> {
                ef = (ef + 0.15).coerceAtMost(3.2)
                intervalDays = when {
                    reps == 0 -> 3
                    reps == 1 -> 7
                    reps == 2 -> 14
                    reps == 3 -> 30
                    else -> (card.intervalDays * ef * 1.25).roundToInt().coerceAtLeast(30)
                }
                reps += 1
            }
        }

        val dayMs = 24L * 60L * 60L * 1000L
        val mastered = reps >= 4 && intervalDays >= 14
        return SrsUpdate(
            intervalDays = intervalDays,
            repetitions = reps,
            easeFactor = ef,
            mastered = mastered,
            nextReviewAtMillis = nowMillis + intervalDays * dayMs
        )
    }

    fun nextMistakeReviewMillis(correctStreak: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val days = INITIAL_INTERVALS.getOrElse(correctStreak.coerceAtLeast(0)) { 30 }
        return nowMillis + days * 24L * 60L * 60L * 1000L
    }
}

// ---------------- DETERMINISTIC REVISION SCHEDULER ----------------

object RevisionScheduler {
    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun dayKeyForOffset(dayOffset: Int, baseMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        return dayFmt.format(cal.time)
    }

    fun todayKey(): String = dayKeyForOffset(0)

    fun daysUntilExam(examDateMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        if (examDateMillis <= 0L) return -1
        val diff = examDateMillis - nowMillis
        if (diff <= 0L) return 0
        return (diff / (24L * 60L * 60L * 1000L)).toInt()
    }

    private fun formatHourMinute(totalMinutes: Int): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        val h24 = wrapped / 60
        val m = wrapped % 60
        val amPm = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun generatePlanTasks(
        plan: RevisionPlan,
        weakTopics: List<TopicPerformance>,
        dueMistakesCount: Int,
        dueFlashcardsCount: Int,
        daysToGenerate: Int = 7
    ): List<RevisionTask> {
        val allChapters = QuestionBank.subjects
            .flatMap { it.chapters }
            .filter { it.id !in plan.completedChapters && it.title !in plan.completedChapters }
            .sortedByDescending { ch ->
                val isDifficult = plan.difficultSubjects.any { it.equals(ch.subjectId, true) }
                val isWeak = weakTopics.any { it.chapterTitle.equals(ch.title, true) && it.accuracyPct < 60 }
                (if (isWeak) 3 else 0) + (if (isDifficult) 2 else 0) + (if (ch.difficulty == "Hard") 1 else 0)
            }
            .ifEmpty { QuestionBank.subjects.flatMap { it.chapters } }

        val tasks = mutableListOf<RevisionTask>()
        val cal = Calendar.getInstance()
        var chCursor = 0

        for (offset in 0 until daysToGenerate) {
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val isoWeekday = when (dayCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                else -> 7
            }
            if (plan.availableWeekdays.isNotEmpty() && isoWeekday !in plan.availableWeekdays) continue

            val dKey = dayFmt.format(dayCal.time)
            var cursorMin = plan.preferredStartHour.coerceIn(5, 21) * 60
            var remainingBudget = plan.dailyMinutes.coerceIn(30, 300)
            var blocksBeforeBreak = 0

            while (remainingBudget >= 15) {
                if (blocksBeforeBreak == 2 && plan.breakMinutes > 0 && remainingBudget >= plan.breakMinutes + 15) {
                    tasks.add(
                        RevisionTask(
                            planId = plan.id.ifBlank { "default" },
                            dayKey = dKey,
                            startTimeLabel = formatHourMinute(cursorMin),
                            subjectId = "Break",
                            chapterTitle = "Short Break & Stretch",
                            taskType = "break",
                            durationMinutes = plan.breakMinutes,
                            priority = "Low",
                            notes = "Rest your eyes and hydrate."
                        )
                    )
                    cursorMin += plan.breakMinutes
                    remainingBudget -= plan.breakMinutes
                    blocksBeforeBreak = 0
                    continue
                }

                val ch = allChapters[chCursor % allChapters.size]
                chCursor += 1

                val blockDuration = when {
                    remainingBudget >= 30 -> 30
                    else -> remainingBudget
                }
                val taskType = when {
                    offset == 0 && blocksBeforeBreak == 1 && dueMistakesCount > 0 -> "mistakes"
                    offset == 0 && dueFlashcardsCount > 0 && remainingBudget <= 30 -> "flashcards"
                    offset % 3 == 2 && blocksBeforeBreak == 0 -> "mock"
                    blocksBeforeBreak == 0 -> "revise"
                    else -> "practice"
                }
                val priority = when {
                    plan.difficultSubjects.any { it.equals(ch.subjectId, true) } -> "High"
                    weakTopics.any { it.subjectId.equals(ch.subjectId, true) && it.accuracyPct < 60 } -> "High"
                    else -> "Medium"
                }
                val title = when (taskType) {
                    "mistakes" -> "Mistake Notebook Review ($dueMistakesCount due)"
                    "flashcards" -> "Flashcards Due ($dueFlashcardsCount cards)"
                    "mock" -> "${ch.subjectId} Timed Mini-Mock"
                    "practice" -> "${ch.title} MCQs"
                    else -> "${ch.title} Revision"
                }
                tasks.add(
                    RevisionTask(
                        planId = plan.id.ifBlank { "default" },
                        dayKey = dKey,
                        startTimeLabel = formatHourMinute(cursorMin),
                        subjectId = ch.subjectId,
                        chapterId = ch.id,
                        chapterTitle = title,
                        taskType = taskType,
                        durationMinutes = blockDuration,
                        priority = priority,
                        intervalDays = SpacedRepetitionEngine.INITIAL_INTERVALS[offset % SpacedRepetitionEngine.INITIAL_INTERVALS.size],
                        notes = if (taskType == "mistakes") "Re-attempt pending questions cleanly." else ch.summary
                    )
                )
                cursorMin += blockDuration
                remainingBudget -= blockDuration
                blocksBeforeBreak += 1
            }
        }
        return tasks
    }

    /**
     * Redistributes missed unedited tasks across the next 3 days without overloading today.
     */
    fun rebalanceMissedTasks(existingTasks: List<RevisionTask>, maxTasksPerDay: Int = 5): List<Pair<String, String>> {
        val today = todayKey()
        val missed = existingTasks.filter {
            !it.completedFlag && !it.manuallyEditedFlag && it.taskType != "break" && it.dayKey < today
        }
        if (missed.isEmpty()) return emptyList()

        val futureCounts = mutableMapOf<String, Int>()
        val targetDays = (0..4).map { dayKeyForOffset(it) }
        targetDays.forEach { dk ->
            futureCounts[dk] = existingTasks.count { it.dayKey == dk && !it.completedFlag && it.taskType != "break" }
        }

        val updates = mutableListOf<Pair<String, String>>() // taskId -> newDayKey
        for (task in missed) {
            val dest = targetDays.firstOrNull { (futureCounts[it] ?: 0) < maxTasksPerDay }
                ?: targetDays.minByOrNull { futureCounts[it] ?: 0 }
                ?: today
            futureCounts[dest] = (futureCounts[dest] ?: 0) + 1
            if (task.id.isNotBlank()) updates.add(task.id to dest)
        }
        return updates
    }
}

// ---------------- ADAPTIVE LEARNING ENGINE ----------------

object AdaptiveLearningEngine {
    const val MIN_ATTEMPTS_FOR_SHIFT = 5

    fun recommendDifficulty(recentAttempted: Int, recentAccuracyPct: Int): String {
        if (recentAttempted < MIN_ATTEMPTS_FOR_SHIFT) return "Mixed"
        return when {
            recentAccuracyPct < 50 -> "Easy"
            recentAccuracyPct < 75 -> "Mixed"
            recentAccuracyPct < 90 -> "Medium"
            else -> "Hard"
        }
    }

    fun buildRecommendation(
        topics: List<TopicPerformance>,
        attempts: List<QuizAttempt>,
        preferredSubjects: List<String>,
        overrideDifficulty: String? = null
    ): AdaptiveRecommendation {
        val weakTopic = topics
            .filter { it.attemptedCount >= 3 }
            .minByOrNull { it.accuracyPct }

        val targetSubject = weakTopic?.subjectId
            ?: preferredSubjects.firstOrNull()
            ?: "Physics"

        val recentAttempted = attempts.take(5).sumOf { it.attemptedCount }
        val recentCorrect = attempts.take(5).sumOf { it.correctCount }
        val recentAcc = if (recentAttempted > 0) (recentCorrect * 100) / recentAttempted else 0

        val difficulty = overrideDifficulty ?: recommendDifficulty(recentAttempted, recentAcc)
        val focusTopic = weakTopic?.topicName ?: "Core Fundamentals"

        val subjectQs = QuestionBank.questionsForSubject(targetSubject, 30, "Mixed")
        val topicQs = if (weakTopic != null) {
            subjectQs.filter { it.topic.equals(weakTopic.topicName, true) }
        } else emptyList()

        val difficultyPool = when (difficulty) {
            "Easy" -> subjectQs.filter { it.difficulty == "Easy" }
            "Medium" -> subjectQs.filter { it.difficulty in listOf("Medium", "Hard") }
            "Hard" -> subjectQs.filter { it.difficulty == "Hard" }
            else -> subjectQs
        }

        val mixed = (topicQs + difficultyPool + subjectQs).distinctBy { it.id }.take(8)
        val reason = when {
            overrideDifficulty != null -> "Manual override set to $overrideDifficulty difficulty on $targetSubject."
            recentAttempted < MIN_ATTEMPTS_FOR_SHIFT -> "Complete at least $MIN_ATTEMPTS_FOR_SHIFT questions to unlock full difficulty calibration. Starting with a balanced $targetSubject warm-up."
            weakTopic != null && weakTopic.accuracyPct < 50 -> "Your accuracy in ${weakTopic.topicName} is ${weakTopic.accuracyPct}%. Prioritizing Easy foundational questions to rebuild confidence."
            weakTopic != null && weakTopic.accuracyPct < 75 -> "Focusing on ${weakTopic.topicName} (${weakTopic.accuracyPct}%) with Easy + Medium progression."
            recentAcc >= 90 -> "Strong recent accuracy ($recentAcc%)! Serving challenging Hard questions to keep you sharp."
            else -> "Balanced $difficulty session targeting $focusTopic based on your last $recentAttempted responses ($recentAcc% accuracy)."
        }

        return AdaptiveRecommendation(
            recommendedDifficulty = difficulty,
            focusTopic = focusTopic,
            focusSubject = targetSubject,
            reason = reason,
            questions = mixed
        )
    }
}

// ---------------- MULTI-EXAM CATALOG & MOCK TESTS ----------------

object ExamCatalog {
    val exams: List<ExamConfig> = listOf(
        ExamConfig(
            id = "KCET",
            name = "KCET",
            shortCode = "KCET",
            subtitle = "Karnataka Common Entrance Test",
            subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology"),
            questionTypes = listOf("Single-correct MCQ"),
            defaultDurationMinutes = 80,
            marksPerCorrect = 1.0,
            negativeMarkPerWrong = 0.0,
            coverageNote = "Primary bank populated · Expand via PDF AI Generator",
            accentHex = 0xFF8B5CF6
        ),
        ExamConfig(
            id = "JEE_MAIN",
            name = "JEE Main",
            shortCode = "JEE-M",
            subtitle = "Engineering Entrance (PCM)",
            subjects = listOf("Physics", "Chemistry", "Mathematics"),
            questionTypes = listOf("Single-correct MCQ", "Numerical (config)"),
            defaultDurationMinutes = 180,
            marksPerCorrect = 4.0,
            negativeMarkPerWrong = 1.0,
            coverageNote = "Sample PCM bank · Use AI Hub PDFs for full chapter depth",
            accentHex = 0xFF22D3EE
        ),
        ExamConfig(
            id = "JEE_ADV",
            name = "JEE Advanced",
            shortCode = "JEE-A",
            subtitle = "IIT Entrance Concept Mastery",
            subjects = listOf("Physics", "Chemistry", "Mathematics"),
            questionTypes = listOf("Single-correct MCQ", "Multi-concept Practice"),
            defaultDurationMinutes = 180,
            marksPerCorrect = 3.0,
            negativeMarkPerWrong = 1.0,
            coverageNote = "Starter conceptual set · Pattern configurable by year",
            accentHex = 0xFFE879F9
        ),
        ExamConfig(
            id = "NEET",
            name = "NEET UG",
            shortCode = "NEET",
            subtitle = "Medical Entrance (PCB)",
            subjects = listOf("Physics", "Chemistry", "Biology"),
            questionTypes = listOf("Single-correct MCQ", "Assertion-Reason (config)"),
            defaultDurationMinutes = 200,
            marksPerCorrect = 4.0,
            negativeMarkPerWrong = 1.0,
            coverageNote = "Core PCB bank · Add Biology notes via AI Hub",
            accentHex = 0xFF34D399
        ),
        ExamConfig(
            id = "KA_1PUC",
            name = "Karnataka 1st PUC",
            shortCode = "1PUC",
            subtitle = "Class 11 State Board Foundation",
            subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology"),
            questionTypes = listOf("Single-correct MCQ"),
            defaultDurationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarkPerWrong = 0.0,
            coverageNote = "Class 11 chapters ready for board prep",
            accentHex = 0xFF38BDF8
        ),
        ExamConfig(
            id = "KA_2PUC",
            name = "Karnataka 2nd PUC",
            shortCode = "2PUC",
            subtitle = "Class 12 State Board + CET Sync",
            subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology"),
            questionTypes = listOf("Single-correct MCQ"),
            defaultDurationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarkPerWrong = 0.0,
            coverageNote = "Class 12 chapters mapped to board syllabus",
            accentHex = 0xFFA855F7
        ),
        ExamConfig(
            id = "CBSE_11",
            name = "CBSE Class 11",
            shortCode = "CBSE11",
            subtitle = "NCERT Class 11 Concepts",
            subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology"),
            questionTypes = listOf("Single-correct MCQ"),
            defaultDurationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarkPerWrong = 0.0,
            coverageNote = "Starter NCERT-aligned objective questions",
            accentHex = 0xFFFBBF24
        ),
        ExamConfig(
            id = "CBSE_12",
            name = "CBSE Class 12",
            shortCode = "CBSE12",
            subtitle = "NCERT Class 12 Board Prep",
            subjects = listOf("Physics", "Chemistry", "Mathematics", "Biology"),
            questionTypes = listOf("Single-correct MCQ"),
            defaultDurationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarkPerWrong = 0.0,
            coverageNote = "Starter NCERT-aligned objective questions",
            accentHex = 0xFFFB7185
        )
    )

    fun examById(id: String): ExamConfig =
        exams.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: exams.first()

    @Volatile
    private var publishedRemoteMockTests: List<MockTestDef> = emptyList()

    fun updatePublishedMockTests(records: List<com.example.model.MockTestConfiguration>) {
        publishedRemoteMockTests = records.mapNotNull { rec ->
            if (rec.status != "PUBLISHED" || rec.title.isBlank()) return@mapNotNull null
            val perQ = if (rec.questionCount > 0) rec.maxMarks / rec.questionCount.toDouble() else 1.0
            MockTestDef(
                id = "fb_mock_${rec.id.ifBlank { rec.title.hashCode().toString() }}",
                examId = rec.exam.ifBlank { "KCET" },
                title = rec.title,
                category = "Full Syllabus",
                description = rec.description.ifBlank { "Published StudyArena mock test (${rec.exam})." },
                subjects = rec.subjects.ifEmpty { listOf("Physics", "Chemistry", "Mathematics") },
                questionCount = rec.questionCount.coerceAtLeast(1),
                durationMinutes = rec.durationMinutes.coerceAtLeast(5),
                marksPerCorrect = perQ.coerceAtLeast(0.5),
                negativeMarkPerWrong = rec.negativeMarking.coerceAtLeast(0.0),
                isPremium = rec.accessTier.equals("PRO", ignoreCase = true)
            )
        }
    }

    fun mockTestsForExam(examId: String): List<MockTestDef> {
        val exam = examById(examId)
        val hasNeg = exam.negativeMarkPerWrong > 0.0
        val negLabel = if (hasNeg) "+${exam.marksPerCorrect.toInt()} / -${exam.negativeMarkPerWrong.toInt()}" else "+${exam.marksPerCorrect.toInt()} / 0"
        val matchingRemote = publishedRemoteMockTests.filter {
            it.examId.equals(exam.id, ignoreCase = true) ||
                it.examId.equals(exam.name, ignoreCase = true) ||
                exam.name.contains(it.examId, ignoreCase = true)
        }
        return buildList {
            addAll(matchingRemote)
            add(
                MockTestDef(
                    id = "${exam.id.lowercase()}_full_mini",
                    examId = exam.id,
                    title = "${exam.name} Full-Syllabus Practice Mock",
                    category = "Full Syllabus",
                    description = "Balanced PCMB/PCB/PCM simulation using available bank questions ($negLabel marking).",
                    subjects = exam.subjects,
                    questionCount = 24,
                    durationMinutes = 30,
                    marksPerCorrect = exam.marksPerCorrect,
                    negativeMarkPerWrong = exam.negativeMarkPerWrong,
                    isPremium = false
                )
            )
            exam.subjects.forEach { subj ->
                add(
                    MockTestDef(
                        id = "${exam.id.lowercase()}_${subj.lowercase()}_sprint",
                        examId = exam.id,
                        title = "$subj Speed Mock",
                        category = "Subject-wise",
                        description = "Timed $subj mock covering core Class 11 & 12 chapters ($negLabel).",
                        subjects = listOf(subj),
                        questionCount = 15,
                        durationMinutes = 18,
                        marksPerCorrect = exam.marksPerCorrect,
                        negativeMarkPerWrong = exam.negativeMarkPerWrong,
                        isPremium = false
                    )
                )
            }
            add(
                MockTestDef(
                    id = "${exam.id.lowercase()}_weak_topic",
                    examId = exam.id,
                    title = "Targeted Weak-Topic Drill",
                    category = "Weak-topic",
                    description = "Pulls your lowest-accuracy chapters into an exam-style test.",
                    subjects = exam.subjects,
                    questionCount = 12,
                    durationMinutes = 15,
                    marksPerCorrect = exam.marksPerCorrect,
                    negativeMarkPerWrong = exam.negativeMarkPerWrong,
                    isPremium = false
                )
            )
        }
    }

    fun buildMockQuestions(test: MockTestDef, weakTopics: List<TopicPerformance>): List<QuizQuestion> {
        if (test.category == "Weak-topic" && weakTopics.isNotEmpty()) {
            val weakNames = weakTopics.sortedBy { it.accuracyPct }.take(4).map { it.topicName.lowercase() }
            val matched = QuestionBank.allQuestions.filter { q ->
                q.subjectId in test.subjects && q.topic.lowercase() in weakNames
            }
            val pool = (matched + QuestionBank.allQuestions.filter { it.subjectId in test.subjects })
                .distinctBy { it.id }
                .take(test.questionCount)
            return pool.shuffled()
        }
        val perSubject = (test.questionCount / test.subjects.size.coerceAtLeast(1)).coerceAtLeast(1)
        val picked = mutableListOf<QuizQuestion>()
        test.subjects.forEach { subj ->
            picked.addAll(QuestionBank.questionsForSubject(subj, perSubject, "Mixed"))
        }
        if (picked.size < test.questionCount) {
            val extra = QuestionBank.allQuestions.filter { it.subjectId in test.subjects && it.id !in picked.map { p -> p.id } }
            picked.addAll(extra.shuffled().take(test.questionCount - picked.size))
        }
        return picked.distinctBy { it.id }.take(test.questionCount)
    }
}

object MockScoringEngine {
    fun score(
        test: MockTestDef,
        questions: List<QuizQuestion>,
        answers: Map<Int, Int>,
        markedForReview: Set<Int>,
        totalTimeSeconds: Int
    ): MockSessionResultData {
        var correct = 0
        var incorrect = 0
        var unattempted = 0
        questions.forEachIndexed { idx, q ->
            val sel = answers[idx]
            when {
                sel == null -> unattempted += 1
                sel == q.correctAnswerIndex -> correct += 1
                else -> incorrect += 1
            }
        }
        val positive = correct * test.marksPerCorrect
        val negative = incorrect * test.negativeMarkPerWrong
        val totalMarks = (positive - negative)
        val maxMarks = questions.size * test.marksPerCorrect
        val accuracyPct = if (questions.isNotEmpty()) (correct * 100) / questions.size else 0

        val subjectStats = questions.groupBy { it.subjectId }.map { (subj, qs) ->
            val indices = questions.mapIndexedNotNull { idx, q -> if (q.subjectId == subj) idx else null }
            val attempted = indices.count { answers.containsKey(it) }
            val sCorrect = indices.count { answers[it] == questions[it].correctAnswerIndex }
            SubjectMockStat(
                subject = subj,
                attempted = attempted,
                correct = sCorrect,
                total = qs.size,
                accuracyPct = if (qs.isNotEmpty()) (sCorrect * 100) / qs.size else 0
            )
        }

        val weakChapters = questions
            .mapIndexedNotNull { idx, q ->
                val sel = answers[idx]
                if (sel == null || sel != q.correctAnswerIndex) q.chapterTitle.ifBlank { q.topic } else null
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }

        return MockSessionResultData(
            test = test,
            questions = questions,
            answers = answers,
            markedForReview = markedForReview,
            totalTimeSeconds = totalTimeSeconds,
            correctCount = correct,
            incorrectCount = incorrect,
            unattemptedCount = unattempted,
            positiveMarks = positive,
            negativeMarks = negative,
            totalMarks = totalMarks,
            maxMarks = maxMarks,
            accuracyPct = accuracyPct,
            subjectStats = subjectStats,
            weakChapters = weakChapters
        )
    }
}

// ---------------- LIVE NETWORK MONITOR (OFFLINE INDICATOR) ----------------

fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun checkOnline(): Boolean {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    trySend(checkOnline())

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { trySend(true) }
        override fun onLost(network: Network) { trySend(checkOnline()) }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            trySend(
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            )
        }
    }

    val req = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    cm.registerNetworkCallback(req, callback)
    awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
}.distinctUntilChanged()

// ---------------- SHAREABLE ACHIEVEMENT CARD PNG RENDERER ----------------

object AchievementCardRenderer {
    enum class CardFormat(val label: String, val widthPx: Int, val heightPx: Int) {
        SQUARE("Square (1:1)", 1080, 1080),
        PORTRAIT("Portrait (4:5)", 1080, 1350),
        STORY("Story (9:16)", 1080, 1920)
    }

    fun renderBitmap(
        format: CardFormat,
        username: String,
        achievementTitle: String,
        scoreText: String,
        accuracyPct: Int,
        rankName: String,
        level: Int
    ): Bitmap {
        val w = format.widthPx
        val h = format.heightPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Deep Neon Arena gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF080A18.toInt(), 0xFF241047.toInt(), 0xFF0D1024.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Outer glowing frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF8B5CF6.toInt(), 0xFF22D3EE.toInt(), 0xFFE879F9.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 44f, 44f, framePaint)

        // Inner card panel
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC15182F.toInt()
        }
        canvas.drawRoundRect(RectF(88f, 140f, w - 88f, h - 140f), 36f, 36f, cardPaint)

        val centerX = w / 2f
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA855F7.toInt()
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("StudyArena 2.0", centerX, 240f, logoPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF22D3EE.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("STUDY. BATTLE. CONQUER.", centerX, 290f, tagPaint)

        // Metallic gold badge circle
        val badgeCenterY = h * 0.42f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                centerX - 130f, badgeCenterY - 130f, centerX + 130f, badgeCenterY + 130f,
                intArrayOf(0xFFFFD166.toInt(), 0xFF8B5CF6.toInt(), 0xFFE879F9.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(centerX, badgeCenterY, 132f, badgePaint)
        val innerBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF15182F.toInt() }
        canvas.drawCircle(centerX, badgeCenterY, 118f, innerBadgePaint)

        val lvlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFD166.toInt()
            textSize = 42f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("LVL $level", centerX, badgeCenterY - 8f, lvlPaint)

        val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB5B9D6.toInt()
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(rankName.uppercase(Locale.US), centerX, badgeCenterY + 36f, rankPaint)

        // Achievement title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 58f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(achievementTitle.take(28), centerX, badgeCenterY + 230f, titlePaint)

        val userPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC084FC.toInt()
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("@${username.take(24)}", centerX, badgeCenterY + 295f, userPaint)

        // Stats bar
        val statsY = badgeCenterY + 380f
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF34D399.toInt()
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$accuracyPct%  |  ${scoreText.take(18)}", centerX, statsY, statValPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9198B8.toInt()
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("studyarena.app  •  Challenge me in the Arena", centerX, h - 185f, footerPaint)
        return bmp
    }

    fun saveAndShareBitmap(context: Context, bitmap: Bitmap, shareText: String): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "studyarena_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Achievement Card"))
    }
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "Not set"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
}

fun formatQuotaDateKeys(): Pair<String, String> {
    val now = Date()
    val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(now)
    return dayKey to monthKey
}
