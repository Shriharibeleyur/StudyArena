package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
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
import com.example.model.QuizMode
import com.example.model.QuizQuestion
import com.example.model.QuizSessionConfig
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizEngineScreen(
    config: QuizSessionConfig,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (QuizQuestion, Boolean) -> Unit,
    onExit: () -> Unit,
    onSubmit: (answers: Map<Int, Int>, totalSeconds: Int) -> Unit
) {
    val extra = StudyArenaColors.current
    val questions = config.questions
    var currentIndex by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    val markedForReview = remember { mutableStateSetOf<Int>() }
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val totalLimitSec = remember(config) {
        if (config.timePerQuestionSec > 0) config.timePerQuestionSec * questions.size else 0
    }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var remainingSec by remember { mutableIntStateOf(totalLimitSec) }

    LaunchedEffect(config) {
        while (true) {
            delay(1000L)
            elapsedSec += 1
            if (totalLimitSec > 0) {
                remainingSec = (totalLimitSec - elapsedSec).coerceAtLeast(0)
                if (remainingSec == 0) {
                    onSubmit(answers.toMap(), elapsedSec)
                    break
                }
            }
        }
    }

    BackHandler { showExitConfirm = true }

    if (questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No questions available for this quiz.")
        }
        return
    }

    val currentQ = questions[currentIndex]
    val selectedOption = answers[currentIndex]
    val isBookmarked = currentQ.id in bookmarkedIds
    val showPracticeFeedback = config.mode == QuizMode.PRACTICE && selectedOption != null
    val letters = listOf("A", "B", "C", "D")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // TOP BAR
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showExitConfirm = true }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit quiz")
                }
                Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    Text(config.subjectId, style = MaterialTheme.typography.labelSmall, color = SecondaryCyan, maxLines = 1)
                    Text(
                        config.chapterTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (totalLimitSec > 0) {
                    val mins = remainingSec / 60
                    val secs = remainingSec % 60
                    val urgent = remainingSec <= 20
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background((if (urgent) extra.error else extra.elevatedSurface).copy(alpha = 0.25f))
                            .border(
                                width = 1.dp,
                                color = if (urgent) extra.error.copy(alpha = 0.65f) else extra.border,
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = "Time left",
                            tint = if (urgent) extra.error else SecondaryCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "%d:%02d".format(mins, secs),
                            style = StatDisplaySmall,
                            color = if (urgent) extra.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(onClick = { onToggleBookmark(currentQ, isBookmarked) }) {
                    Icon(
                        if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark question",
                        tint = if (isBookmarked) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showPalette = !showPalette }) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Question palette", tint = SecondaryCyan)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            AnimatedLinearProgress(
                progress = (currentIndex + 1).toFloat() / questions.size.toFloat(),
                height = 6.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Question ${currentIndex + 1} of ${questions.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${answers.size} answered · ${currentQ.difficulty}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryCyan
                )
            }
        }

        // COLLAPSIBLE QUESTION PALETTE
        AnimatedVisibility(visible = showPalette) {
            StudyArenaCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                containerColor = extra.secondaryBg
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Question Navigator", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        questions.indices.forEach { idx ->
                            val isCurrent = idx == currentIndex
                            val isAnswered = answers.containsKey(idx)
                            val isReview = idx in markedForReview
                            val bg = when {
                                isReview -> WarningAmber
                                isAnswered -> PrimaryViolet
                                else -> extra.elevatedSurface
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .then(
                                        if (isCurrent) Modifier.border(2.dp, SecondaryCyan, RoundedCornerShape(12.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        currentIndex = idx
                                        showPalette = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isReview) Color.Black else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // QUESTION & OPTIONS BODY
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = PrimaryViolet.copy(alpha = 0.16f)) {
                            Text(
                                currentQ.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (currentQ.sourcePage != null) {
                            Surface(shape = RoundedCornerShape(50), color = extra.elevatedSurface) {
                                Text(
                                    "Page ${currentQ.sourcePage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = currentQ.text,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            currentQ.options.forEachIndexed { idx, optText ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == currentQ.correctAnswerIndex
                val borderColor = when {
                    showPracticeFeedback && isCorrect -> CorrectEmerald
                    showPracticeFeedback && isSelected && !isCorrect -> extra.error
                    isSelected -> PrimaryViolet
                    else -> extra.border
                }
                val bgColor = when {
                    showPracticeFeedback && isCorrect -> CorrectEmerald.copy(alpha = 0.14f)
                    showPracticeFeedback && isSelected && !isCorrect -> extra.error.copy(alpha = 0.14f)
                    isSelected -> PrimaryViolet.copy(alpha = 0.18f)
                    else -> extra.cardBg
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { answers[currentIndex] = idx }
                        .testTag("option_$idx"),
                    shape = RoundedCornerShape(18.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected || (showPracticeFeedback && isCorrect)) 2.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        showPracticeFeedback && isCorrect -> CorrectEmerald
                                        showPracticeFeedback && isSelected && !isCorrect -> extra.error
                                        isSelected -> PrimaryViolet
                                        else -> extra.elevatedSurface
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                letters.getOrElse(idx) { "${idx + 1}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            optText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (showPracticeFeedback && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = CorrectEmerald)
                        } else if (showPracticeFeedback && isSelected && !isCorrect) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Incorrect", tint = extra.error)
                        }
                    }
                }
            }

            // Immediate explanation in Practice Mode
            AnimatedVisibility(visible = showPracticeFeedback) {
                StudyArenaCard(
                    containerColor = extra.secondaryBg,
                    borderColor = CorrectEmerald.copy(alpha = 0.45f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (selectedOption == currentQ.correctAnswerIndex) "Correct! Explanation" else "Explanation",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selectedOption == currentQ.correctAnswerIndex) CorrectEmerald else WarningAmber
                        )
                        Text(currentQ.explanation, style = MaterialTheme.typography.bodyMedium)
                        if (currentQ.formula.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryViolet.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "Formula: ${currentQ.formula}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SecondaryCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // BOTTOM NAVIGATION
        Surface(
            color = extra.secondaryBg,
            border = BorderStroke(1.dp, extra.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlineActionButton(
                    text = "Prev",
                    enabled = currentIndex > 0,
                    onClick = { if (currentIndex > 0) currentIndex -= 1 },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (currentIndex in markedForReview) markedForReview.remove(currentIndex)
                        else markedForReview.add(currentIndex)
                    }
                ) {
                    Icon(
                        Icons.Rounded.Flag,
                        contentDescription = "Mark for review",
                        tint = if (currentIndex in markedForReview) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (currentIndex < questions.lastIndex) {
                    GradientButton(
                        text = "Next",
                        onClick = { currentIndex += 1 },
                        modifier = Modifier.weight(1.2f),
                        testTag = "quiz_next_button"
                    )
                } else {
                    GradientButton(
                        text = "Submit",
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier.weight(1.2f),
                        colors = listOf(SuccessGreen, SecondaryCyan),
                        testTag = "quiz_submit_button"
                    )
                }
            }
        }
    }

    if (showSubmitConfirm) {
        val unanswered = questions.size - answers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            containerColor = extra.cardBg,
            title = { Text("Submit Quiz?") },
            text = {
                Text(
                    if (unanswered > 0) "You have $unanswered unanswered question(s). Submit now to calculate your score?"
                    else "All questions answered! Ready to view your results?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSubmitConfirm = false
                    onSubmit(answers.toMap(), elapsedSec)
                }) { Text("Submit", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Keep Going") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = extra.cardBg,
            title = { Text("Leave Quiz?") },
            text = { Text("Your current attempt will not be recorded if you leave now.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    onExit()
                }) { Text("Leave", color = extra.error) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Stay") }
            }
        )
    }
}
