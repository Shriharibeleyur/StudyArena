package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.QuizQuestion
import com.example.model.QuizSessionResult
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.util.Gamification

@Composable
fun QuizResultsScreen(
    result: QuizSessionResult,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (QuizQuestion, Boolean) -> Unit,
    onRetryIncorrect: (List<QuizQuestion>) -> Unit,
    onPracticeAgain: () -> Unit,
    onChallengeFriend: () -> Unit,
    onReportQuestion: (String, String) -> Unit,
    onReturnHome: () -> Unit
) {
    val context = LocalContext.current
    val extra = StudyArenaColors.current
    var showReview by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<QuizQuestion?>(null) }
    var reportNote by remember { mutableStateOf("") }

    val incorrectQuestions = remember(result) {
        result.config.questions.filterIndexed { idx, q ->
            val sel = result.answers[idx]
            sel == null || sel != q.correctAnswerIndex
        }
    }
    val avgTime = if (result.correctCount + result.incorrectCount > 0) {
        result.totalTimeSeconds / (result.correctCount + result.incorrectCount)
    } else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudyArenaCard(
                borderColor = SecondaryCyan.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (result.personalBest) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WarningAmber.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("NEW PERSONAL BEST", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = WarningAmber)
                            }
                        }
                    }
                    Text(result.config.title, style = MaterialTheme.typography.headlineSmall)
                    CircularProgressRing(
                        progress = result.accuracyPct / 100f,
                        label = "${result.accuracyPct}%",
                        sublabel = "Accuracy",
                        size = 140.dp,
                        strokeWidth = 12.dp,
                        accentStart = if (result.accuracyPct >= 70) SuccessGreen else PrimaryViolet,
                        accentEnd = SecondaryCyan
                    )
                    AnimatedCounterText(
                        targetValue = result.xpEarned,
                        prefix = "+",
                        suffix = " XP Earned",
                        style = StatDisplayMedium,
                        color = XpGold
                    )
                }
            }
        }

        if (result.newlyUnlockedAchievements.isNotEmpty()) {
            item {
                StudyArenaCard(borderColor = WarningAmber.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Achievement Unlocked!", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = WarningAmber)
                            val names = result.newlyUnlockedAchievements.mapNotNull { id ->
                                Gamification.achievements.firstOrNull { it.id == id }?.title
                            }
                            Text(names.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatResultBox("Correct", "${result.correctCount}", CorrectEmerald, Modifier.weight(1f))
                StatResultBox("Incorrect", "${result.incorrectCount}", extra.error, Modifier.weight(1f))
                StatResultBox("Skipped", "${result.skippedCount}", WarningAmber, Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatResultBox("Total Time", "${result.totalTimeSeconds}s", SecondaryCyan, Modifier.weight(1f))
                StatResultBox("Avg / Question", "${avgTime}s", PrimaryViolet, Modifier.weight(1f))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                    text = if (showReview) "Hide Answer Review" else "Review Answers (${result.config.questions.size})",
                    onClick = { showReview = !showReview },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "review_answers_button"
                )
                if (incorrectQuestions.isNotEmpty()) {
                    OutlineActionButton(
                        text = "Retry Incorrect (${incorrectQuestions.size})",
                        icon = Icons.Rounded.Replay,
                        accentColor = WarningAmber,
                        onClick = { onRetryIncorrect(incorrectQuestions) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineActionButton(
                        text = "Practice Again",
                        onClick = onPracticeAgain,
                        modifier = Modifier.weight(1f)
                    )
                    OutlineActionButton(
                        text = "Challenge",
                        icon = Icons.Rounded.Shield,
                        accentColor = SecondaryCyan,
                        onClick = onChallengeFriend,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineActionButton(
                        text = "Share Result",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val shareText = "I scored ${result.accuracyPct}% (${result.correctCount}/${result.config.questions.size}) on ${result.config.title} in StudyArena! Can you beat my score? Study. Battle. Conquer."
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share StudyArena Result"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlineActionButton(
                        text = "Home",
                        icon = Icons.Rounded.Home,
                        onClick = onReturnHome,
                        modifier = Modifier.weight(1f),
                        testTag = "results_home_button"
                    )
                }
            }
        }

        if (showReview) {
            itemsIndexed(result.config.questions) { idx, q ->
                val userChoice = result.answers[idx]
                val isCorrect = userChoice == q.correctAnswerIndex
                val saved = q.id in bookmarkedIds
                StudyArenaCard(
                    borderColor = if (isCorrect) CorrectEmerald.copy(0.45f) else extra.error.copy(0.45f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Q${idx + 1} · ${q.topic}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCorrect) CorrectEmerald else extra.error,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onToggleBookmark(q, saved) }) {
                                Icon(
                                    if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark",
                                    tint = if (saved) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { reportTarget = q }) {
                                Icon(
                                    Icons.Rounded.Flag,
                                    contentDescription = "Report question",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(q.text, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Your answer: ${userChoice?.let { q.options.getOrNull(it) } ?: "Skipped"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) SuccessGreen else extra.error
                        )
                        Text(
                            "Correct answer: ${q.options.getOrNull(q.correctAnswerIndex).orEmpty()}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = SuccessGreen
                        )
                        if (q.explanation.isNotBlank()) {
                            Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (q.formula.isNotBlank()) {
                            Text("Formula: ${q.formula}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                        }
                    }
                }
            }
        }
    }

    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            containerColor = extra.cardBg,
            title = { Text("Report Question") },
            text = {
                OutlinedTextField(
                    value = reportNote,
                    onValueChange = { reportNote = it.take(500) },
                    label = { Text("Describe the issue") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val q = reportTarget!!
                    onReportQuestion(q.id, reportNote.ifBlank { "Potential answer or explanation error" })
                    reportTarget = null
                    reportNote = ""
                }) { Text("Submit", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatResultBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    StudyArenaCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = StatDisplayMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
