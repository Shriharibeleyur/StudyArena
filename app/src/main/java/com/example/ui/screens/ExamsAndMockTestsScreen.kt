package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MockSessionResultData
import com.example.model.MockTestAttempt
import com.example.model.MockTestDef
import com.example.model.PaletteState
import com.example.model.QuizQuestion
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.ExamCatalog
import com.example.util.MockScoringEngine
import kotlinx.coroutines.delay

@Composable
fun ExamSelectionScreen(
    primaryExam: String,
    selectedExams: List<String>,
    onBack: () -> Unit,
    onSaveExams: (primaryExam: String, selectedList: List<String>) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current

    var primary by remember { mutableStateOf(ExamCatalog.examById(primaryExam).id) }
    var chosen by remember { mutableStateOf(selectedExams.map { ExamCatalog.examById(it).id }.toSet().ifEmpty { setOf(primary) }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Select Target Exams", style = MaterialTheme.typography.headlineSmall)
                Text("Track multiple exams in one dashboard", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ExamCatalog.exams, key = { it.id }) { exam ->
                val isSelected = exam.id in chosen
                val isPrimary = exam.id == primary
                val accent = Color(exam.accentHex)

                StudyArenaCard(
                    onClick = {
                        chosen = if (isSelected && chosen.size > 1) chosen - exam.id else chosen + exam.id
                        if (!isSelected && chosen.size == 1) primary = exam.id
                        if (primary !in chosen) primary = chosen.first()
                    },
                    borderColor = if (isPrimary) accent else if (isSelected) accent.copy(alpha = 0.5f) else extra.border
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = accent)
                                }
                                Column {
                                    Text(exam.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(exam.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent)
                            }
                        }
                        Text(
                            "Marking: +${exam.marksPerCorrect.toInt()} / -${exam.negativeMarkPerWrong.toInt()} · ${exam.subjects.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryCyan
                        )
                        Text(
                            exam.coverageNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isSelected && !isPrimary) {
                            TextButton(onClick = { primary = exam.id }) {
                                Text("Set as Primary Exam", color = accent)
                            }
                        } else if (isPrimary) {
                            Text("PRIMARY EXAM", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            GradientButton(
                text = "Save Exams (${chosen.size})",
                onClick = { onSaveExams(primary, chosen.toList()) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_selected_exams"
            )
        }
    }
}

@Composable
fun MockTestCatalogScreen(
    primaryExam: String,
    pastAttempts: List<MockTestAttempt>,
    onBack: () -> Unit,
    onSwitchExam: () -> Unit,
    onSelectMock: (MockTestDef) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current
    val exam = remember(primaryExam) { ExamCatalog.examById(primaryExam) }
    val allTests = remember(exam.id) { ExamCatalog.mockTestsForExam(exam.id) }
    var categoryFilter by remember { mutableStateOf("All") }

    val filtered = remember(allTests, categoryFilter) {
        if (categoryFilter == "All") allTests else allTests.filter { it.category == categoryFilter }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Mock Tests", style = MaterialTheme.typography.headlineSmall)
                Text("${exam.name} · Negative marking supported", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
            }
            TextButton(onClick = onSwitchExam) {
                Text("Switch", color = NeonPurple)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Full Syllabus", "Subject-wise", "Weak-topic").forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat) },
                            modifier = Modifier.height(48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryViolet.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White,
                                containerColor = extra.cardBg
                            )
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { test ->
                val attemptsForTest = pastAttempts.filter { it.testId == test.id }
                val bestMarks = attemptsForTest.maxOfOrNull { it.totalMarks }

                StudyArenaCard(
                    onClick = { onSelectMock(test) },
                    borderColor = PrimaryViolet.copy(alpha = 0.4f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Surface(shape = RoundedCornerShape(50), color = SecondaryCyan.copy(alpha = 0.14f)) {
                                Text(
                                    test.category,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SecondaryCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                "${test.questionCount} Qs · ${test.durationMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(test.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(test.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (bestMarks != null) "Best: ${"%.1f".format(bestMarks)} marks" else "Marking: +${test.marksPerCorrect.toInt()} / -${test.negativeMarkPerWrong.toInt()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (bestMarks != null) SuccessGreen else WarningAmber
                            )
                            Text("View Details →", style = MaterialTheme.typography.labelLarge, color = NeonPurple)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MockTestDetailsScreen(
    test: MockTestDef,
    onBack: () -> Unit,
    onStart: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Test Instructions", style = MaterialTheme.typography.headlineSmall)
        }

        StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.5f)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(test.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                Text(test.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MockInfoTile("Questions", "${test.questionCount}", SecondaryCyan, Modifier.weight(1f))
                    MockInfoTile("Duration", "${test.durationMinutes} min", NeonPurple, Modifier.weight(1f))
                    MockInfoTile("Marking", "+${test.marksPerCorrect.toInt()}/-${test.negativeMarkPerWrong.toInt()}", WarningAmber, Modifier.weight(1f))
                }
            }
        }

        StudyArenaCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Question Palette Legend", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                PaletteLegendItem(Icons.Rounded.CheckCircle, SuccessGreen, "Answered")
                PaletteLegendItem(Icons.Rounded.Flag, WarningAmber, "Marked for Review")
                PaletteLegendItem(Icons.Rounded.HelpOutline, ErrorRed, "Visited & Unanswered")
                PaletteLegendItem(Icons.Rounded.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, "Not Visited")
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        GradientButton(
            text = "Start Mock Test",
            icon = Icons.Rounded.PlayArrow,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            testTag = "mock_start_button"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MockTestEngineScreen(
    test: MockTestDef,
    questions: List<QuizQuestion>,
    onExit: () -> Unit,
    onSubmitResult: (MockSessionResultData) -> Unit
) {
    val extra = StudyArenaColors.current
    var currentIndex by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    val visited = remember { mutableStateMapOf<Int, Boolean>().apply { put(0, true) } }
    val markedReview = remember { mutableStateMapOf<Int, Boolean>() }

    var secondsLeft by remember { mutableIntStateOf(test.durationMinutes * 60) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }

    fun submitNow() {
        val markedSet = markedReview.filterValues { it }.keys
        val res = MockScoringEngine.score(test, questions, answers.toMap(), markedSet, elapsedSec)
        onSubmitResult(res)
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            elapsedSec += 1
        }
        submitNow()
    }

    BackHandler { showSubmitConfirm = true }

    val q = questions.getOrNull(currentIndex)
    val sections = remember(questions) { questions.map { it.subjectId }.distinct() }
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Timer & Palette header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = "Time left", tint = if (secondsLeft < 120) ErrorRed else SecondaryCyan)
                Text(
                    String.format("%02d:%02d", mins, secs),
                    style = StatDisplaySmall,
                    color = if (secondsLeft < 120) ErrorRed else SecondaryCyan
                )
            }
            Text("Q ${currentIndex + 1}/${questions.size}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row {
                IconButton(onClick = { showPalette = true }, modifier = Modifier.testTag("mock_open_palette")) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Question palette", tint = NeonPurple)
                }
                TextButton(onClick = { showSubmitConfirm = true }) {
                    Text("Submit", color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section tabs
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sections.forEach { subj ->
                val isCurrentSec = q?.subjectId == subj
                FilterChip(
                    selected = isCurrentSec,
                    onClick = {
                        val idx = questions.indexOfFirst { it.subjectId == subj }
                        if (idx >= 0) {
                            currentIndex = idx
                            visited[idx] = true
                        }
                    },
                    label = { Text(subj) },
                    modifier = Modifier.height(40.dp)
                )
            }
        }

        if (q != null) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.45f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${q.subjectId} · ${q.topic} · ${q.difficulty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryCyan
                            )
                            Text(q.text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
                items(q.options.size) { optIdx ->
                    val selected = answers[currentIndex] == optIdx
                    Surface(
                        onClick = { answers[currentIndex] = optIdx },
                        modifier = Modifier.fillMaxWidth().testTag("mock_opt_$optIdx"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) PrimaryViolet.copy(alpha = 0.25f) else extra.cardBg,
                        border = BorderStroke(1.5.dp, if (selected) SecondaryCyan else extra.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) SecondaryCyan else extra.elevatedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${'A' + optIdx}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color(0xFF042128) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(q.options[optIdx], style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Control Bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineActionButton(
                text = if (markedReview[currentIndex] == true) "Unmark" else "Review",
                icon = Icons.Rounded.Flag,
                accentColor = WarningAmber,
                onClick = { markedReview[currentIndex] = !(markedReview[currentIndex] ?: false) },
                modifier = Modifier.weight(1f)
            )
            OutlineActionButton(
                text = "Clear",
                onClick = { answers.remove(currentIndex) },
                modifier = Modifier.weight(0.75f)
            )
            GradientButton(
                text = if (currentIndex < questions.lastIndex) "Save & Next" else "Finish",
                onClick = {
                    if (currentIndex < questions.lastIndex) {
                        currentIndex += 1
                        visited[currentIndex] = true
                    } else {
                        showSubmitConfirm = true
                    }
                },
                modifier = Modifier.weight(1.2f)
            )
        }
    }

    if (showPalette) {
        ModalBottomSheet(onDismissRequest = { showPalette = false }, containerColor = extra.modalBg) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Question Palette", style = MaterialTheme.typography.headlineSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    questions.indices.forEach { idx ->
                        val state = when {
                            idx == currentIndex -> PaletteState.CURRENT
                            markedReview[idx] == true -> PaletteState.MARKED_REVIEW
                            answers.containsKey(idx) -> PaletteState.ANSWERED
                            visited[idx] == true -> PaletteState.VISITED_UNANSWERED
                            else -> PaletteState.NOT_VISITED
                        }
                        val tint = when (state) {
                            PaletteState.CURRENT -> PrimaryViolet
                            PaletteState.ANSWERED -> SuccessGreen
                            PaletteState.MARKED_REVIEW -> WarningAmber
                            PaletteState.VISITED_UNANSWERED -> ErrorRed
                            PaletteState.NOT_VISITED -> extra.border
                        }
                        Surface(
                            onClick = {
                                currentIndex = idx
                                visited[idx] = true
                                showPalette = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = tint.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, tint),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Mock Test?") },
            text = {
                Text("Answered: ${answers.size}/${questions.size}\nUnanswered: ${questions.size - answers.size}\nMarked for review: ${markedReview.count { it.value }}")
            },
            confirmButton = {
                TextButton(onClick = { showSubmitConfirm = false; submitNow() }) {
                    Text("Submit Now", color = SuccessGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Keep Solving") }
            }
        )
    }
}

@Composable
fun MockTestResultsScreen(
    result: MockSessionResultData,
    onDone: () -> Unit,
    onReviewMistakes: () -> Unit
) {
    BackHandler(onBack = onDone)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.6f)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(result.test.title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                    Text(
                        "${"%.1f".format(result.totalMarks)} / ${"%.0f".format(result.maxMarks)}",
                        style = StatDisplayMedium,
                        color = SecondaryCyan
                    )
                    Text(
                        "+${"%.1f".format(result.positiveMarks)} positive  ·  −${"%.1f".format(result.negativeMarks)} negative",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarningAmber
                    )
                    Text("Accuracy: ${result.accuracyPct}%", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MockInfoTile("Correct", "${result.correctCount}", SuccessGreen, Modifier.weight(1f))
                MockInfoTile("Wrong", "${result.incorrectCount}", ErrorRed, Modifier.weight(1f))
                MockInfoTile("Skipped", "${result.unattemptedCount}", WarningAmber, Modifier.weight(1f))
            }
        }
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subject Breakdown", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    result.subjectStats.forEach { st ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(st.subject, style = MaterialTheme.typography.bodyMedium)
                                Text("${st.correct}/${st.total} (${st.accuracyPct}%)", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            }
                            AnimatedLinearProgress(progress = st.accuracyPct / 100f, height = 6.dp)
                        }
                    }
                }
            }
        }
        if (result.weakChapters.isNotEmpty()) {
            item {
                StudyArenaCard(borderColor = WarningAmber.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chapters to Revise", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = WarningAmber)
                        result.weakChapters.forEach { ch ->
                            Text("• $ch", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineActionButton(text = "Mistakes", onClick = onReviewMistakes, modifier = Modifier.weight(1f), accentColor = WarningAmber)
                GradientButton(text = "Done", onClick = onDone, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MockInfoTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    StudyArenaCard(modifier = modifier, contentPadding = PaddingValues(10.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = StatDisplaySmall, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PaletteLegendItem(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
