package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuestionBank
import com.example.model.ChapterInfo
import com.example.model.QuizAttempt
import com.example.model.QuizMode
import com.example.model.QuizSessionConfig
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.GradientButton
import com.example.ui.components.LearningProgressBar
import com.example.ui.components.StudyArenaCard
import com.example.ui.components.SubjectIllustrationBox
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Gamification

@Composable
fun LearnSubjectsScreen(
    attempts: List<QuizAttempt>,
    onSelectSubject: (String) -> Unit,
    adaptiveReason: String = "",
    targetExam: String = "KCET",
    onStartAdaptive: (() -> Unit)? = null,
    onOpenMockTests: (() -> Unit)? = null,
    onOpenRevision: (() -> Unit)? = null,
    onOpenMistakes: (() -> Unit)? = null,
    onSwitchExam: (() -> Unit)? = null
) {
    val subjectPairs = remember { QuestionBank.subjects.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Learn", style = MaterialTheme.typography.displayMedium)
                Text(
                    "KCET Chapter-wise Practice across Class 11 & 12",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_learn_banner),
                    contentDescription = "Science and Mathematics subjects banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE0080A18), Color(0x66241047))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(
                            "PCMB Foundations",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            "31 core chapters · Cyan mastery tracking",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCyan
                        )
                    }
                }
            }
        }

        if (onStartAdaptive != null) {
            item {
                StudyArenaCard(
                    onClick = onStartAdaptive,
                    borderColor = SecondaryCyan.copy(alpha = 0.55f),
                    modifier = Modifier.testTag("learn_adaptive_practice")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SecondaryCyan)
                                Text(
                                    "Adaptive Practice",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(targetExam, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonPurple)
                        }
                        Text(
                            adaptiveReason.ifBlank { "Automatically adjusts difficulty and targets your weakest topics." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            onOpenMockTests?.let { cb ->
                                FilterChip(selected = false, onClick = cb, label = { Text("Mock Tests") }, modifier = Modifier.height(40.dp))
                            }
                            onOpenRevision?.let { cb ->
                                FilterChip(selected = false, onClick = cb, label = { Text("Revision Plan") }, modifier = Modifier.height(40.dp))
                            }
                            onOpenMistakes?.let { cb ->
                                FilterChip(selected = false, onClick = cb, label = { Text("Mistakes") }, modifier = Modifier.height(40.dp))
                            }
                            onSwitchExam?.let { cb ->
                                FilterChip(selected = false, onClick = cb, label = { Text("Switch Exam") }, modifier = Modifier.height(40.dp))
                            }
                        }
                    }
                }
            }
        }

        // Responsive 2-column Subject Grid
        items(subjectPairs) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { subject ->
                    val color = Gamification.subjectColor(subject.id)
                    val sAttempts = attempts.filter { it.subjectId.equals(subject.id, ignoreCase = true) }
                    val completedChapterIds = sAttempts.map { it.chapterId }.distinct().size
                    val totalChapters = subject.chapters.size
                    val progress = if (totalChapters > 0) completedChapterIds.toFloat() / totalChapters else 0f
                    val pct = (progress * 100).toInt()

                    StudyArenaCard(
                        onClick = { onSelectSubject(subject.id) },
                        borderColor = color.copy(alpha = 0.45f),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_card_${subject.id.lowercase()}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                SubjectIllustrationBox(subjectId = subject.id, size = 50.dp)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = color.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        "$pct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    subject.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "$completedChapterIds / $totalChapters chapters",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedLinearProgress(
                                progress = progress,
                                height = 6.dp,
                                brush = Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))
                            )
                            Text(
                                "Continue →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonPurple
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SubjectChaptersScreen(
    subjectId: String,
    attempts: List<QuizAttempt>,
    onBack: () -> Unit,
    onSelectChapter: (ChapterInfo) -> Unit
) {
    val subject = remember(subjectId) { QuestionBank.subjectById(subjectId) }
    val color = Gamification.subjectColor(subject.id)
    val extra = StudyArenaColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = Class 11, 2 = Class 12
    var search by remember { mutableStateOf("") }
    var diffFilter by remember { mutableStateOf("All") }

    val filtered = remember(subject, selectedTab, search, diffFilter) {
        subject.chapters.filter { ch ->
            val matchClass = when (selectedTab) {
                1 -> ch.classLevel == 11
                2 -> ch.classLevel == 12
                else -> true
            }
            val matchSearch = search.isBlank() || ch.title.contains(search, ignoreCase = true) ||
                ch.summary.contains(search, ignoreCase = true)
            val matchDiff = diffFilter == "All" || ch.difficulty.equals(diffFilter, ignoreCase = true)
            matchClass && matchSearch && matchDiff
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(subject.name, style = MaterialTheme.typography.headlineSmall, color = color)
                Text("${subject.chapters.size} chapters available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = color,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(positions[selectedTab]),
                    color = color
                )
            }
        ) {
            listOf("All", "Class 11", "Class 12").forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search chapters...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = color,
                    unfocusedBorderColor = extra.border,
                    focusedContainerColor = extra.cardBg,
                    unfocusedContainerColor = extra.cardBg
                )
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Easy", "Medium", "Hard").forEach { d ->
                    FilterChip(
                        selected = diffFilter == d,
                        onClick = { diffFilter = d },
                        modifier = Modifier.height(48.dp),
                        label = { Text(d, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = extra.cardBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = color.copy(alpha = 0.2f),
                            selectedLabelColor = color
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = diffFilter == d,
                            borderColor = extra.border,
                            selectedBorderColor = color.copy(alpha = 0.65f)
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item(key = "empty_chapters") {
                    StudyArenaCard(
                        containerColor = extra.secondaryBg,
                        borderColor = extra.border
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                "No chapters match your filters",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Try a different search keyword, class tab, or difficulty level.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    search = ""
                                    diffFilter = "All"
                                    selectedTab = 0
                                }
                            ) {
                                Text("Clear filters", color = SecondaryCyan)
                            }
                        }
                    }
                }
            }
            items(filtered, key = { it.id }) { ch ->
                val qCount = QuestionBank.questionCountForChapter(ch.id)
                val chAttempts = attempts.filter { it.chapterId == ch.id }
                val bestAcc = chAttempts.maxOfOrNull { it.accuracyPct }
                val diffColor = when (ch.difficulty) {
                    "Easy" -> SuccessGreen
                    "Hard" -> StudyArenaColors.current.error
                    else -> WarningAmber
                }

                StudyArenaCard(
                    onClick = { onSelectChapter(ch) },
                    modifier = Modifier.testTag("chapter_${ch.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Class ${ch.classLevel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = color
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = diffColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    ch.difficulty,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = diffColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(ch.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(ch.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (bestAcc != null) "$qCount MCQs · Best $bestAcc%" else "$qCount MCQs ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bestAcc != null) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                                Text("Start Practice", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizSetupScreen(
    chapterId: String,
    subjectId: String,
    onBack: () -> Unit,
    onStartQuiz: (QuizSessionConfig) -> Unit
) {
    val chapter = remember(chapterId) { QuestionBank.chapterById(chapterId) }
    val allSubjectQs = remember(subjectId, chapterId) {
        if (chapter != null) QuestionBank.questionsForChapter(chapter.id, "Mixed")
        else QuestionBank.questionsForSubject(subjectId, 30, "Mixed")
    }
    val availableCount = allSubjectQs.size.coerceAtLeast(1)

    var selectedCount by remember { mutableIntStateOf(minOf(5, availableCount)) }
    var difficulty by remember { mutableStateOf("Mixed") }
    var mode by remember { mutableStateOf(QuizMode.PRACTICE) }
    var timePerQ by remember { mutableIntStateOf(60) }

    val extra = StudyArenaColors.current
    val accent = Gamification.subjectColor(subjectId)
    val estMinutes = if (timePerQ == 0) (selectedCount * 45) / 60 else ((selectedCount * timePerQ) / 60).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Configure Quiz", style = MaterialTheme.typography.headlineSmall)
                Text(
                    chapter?.title ?: "$subjectId Practice",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        StudyArenaCard {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Question count
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Number of Questions ($availableCount unique available)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(5, 10, 15, 20, 30).forEach { count ->
                            val enabled = count <= availableCount
                            val chosen = selectedCount == count
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = enabled) { selectedCount = count },
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    chosen -> PrimaryViolet
                                    enabled -> extra.elevatedSurface
                                    else -> extra.secondaryBg
                                },
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "$count",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        color = when {
                                            chosen -> Color.White
                                            enabled -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Difficulty
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Difficulty", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Easy", "Medium", "Hard", "Mixed").forEach { d ->
                            val chosen = difficulty == d
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { difficulty = d },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d, style = MaterialTheme.typography.labelMedium, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                // Quiz Mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quiz Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuizMode.entries.forEach { m ->
                            val chosen = mode == m
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { mode = m },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(m.label, style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    Text(
                        if (mode == QuizMode.PRACTICE) "Immediate step-by-step explanations after selecting each answer."
                        else "Exam simulation — explanations appear after submitting the quiz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Time per question
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Time per Question", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(30 to "30s", 60 to "60s", 90 to "90s", 0 to "None").forEach { (sec, label) ->
                            val chosen = timePerQ == sec
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { timePerQ = sec },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        StudyArenaCard(containerColor = extra.secondaryBg) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = SecondaryCyan)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Estimated time: ~$estMinutes min · $selectedCount questions · $difficulty", style = MaterialTheme.typography.bodySmall)
            }
        }
        }

        GradientButton(
            text = "Start Quiz",
            icon = Icons.Rounded.PlayArrow,
            onClick = {
                val chosenQs = if (chapter != null) {
                    QuestionBank.questionsForChapter(chapter.id, difficulty).shuffled().take(selectedCount)
                } else {
                    QuestionBank.questionsForSubject(subjectId, selectedCount, difficulty)
                }
                onStartQuiz(
                    QuizSessionConfig(
                        title = chapter?.title ?: "$subjectId Practice",
                        subjectId = subjectId,
                        chapterId = chapter?.id ?: "subject_mix",
                        chapterTitle = chapter?.title ?: "$subjectId Mixed",
                        difficulty = difficulty,
                        mode = mode,
                        timePerQuestionSec = timePerQ,
                        questions = chosenQs
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            testTag = "start_quiz_button"
        )
    }
}
