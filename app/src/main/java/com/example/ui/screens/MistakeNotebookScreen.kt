package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MistakeRecord
import com.example.model.QuizQuestion
import com.example.model.toQuizQuestion
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun MistakeNotebookScreen(
    mistakes: List<MistakeRecord>,
    onBack: () -> Unit,
    onRetryQuestions: (List<QuizQuestion>) -> Unit,
    onAskAi: (String) -> Unit,
    onSaveNote: (mistakeId: String, note: String) -> Unit,
    onToggleMastered: (mistakeId: String, mastered: Boolean) -> Unit,
    onAddToRevision: (subjectId: String, title: String) -> Unit,
    onMarkAttempt: (MistakeRecord, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current

    var subjectFilter by remember { mutableStateOf("All") }
    var statusFilter by remember { mutableStateOf("Pending") } // Pending, Mastered, All
    var diffFilter by remember { mutableStateOf("All") }
    var noteDialogTarget by remember { mutableStateOf<MistakeRecord?>(null) }

    val pendingCount = mistakes.count { !it.masteredFlag }
    val masteredCount = mistakes.count { it.masteredFlag }
    val repeatedCount = mistakes.count { it.wrongCount >= 2 && !it.masteredFlag }
    val dueNowCount = mistakes.count { !it.masteredFlag && it.nextReviewAtMillis <= System.currentTimeMillis() }

    val filtered = remember(mistakes, subjectFilter, statusFilter, diffFilter) {
        mistakes.filter { m ->
            val matchSubj = subjectFilter == "All" || m.subjectId.equals(subjectFilter, true)
            val matchStatus = when (statusFilter) {
                "Pending" -> !m.masteredFlag
                "Mastered" -> m.masteredFlag
                else -> true
            }
            val matchDiff = diffFilter == "All" || m.difficulty.equals(diffFilter, true)
            matchSubj && matchStatus && matchDiff
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("mistakes_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Mistake Notebook", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Auto-collected from quizzes, battles & mocks",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (pendingCount > 0) {
                TextButton(
                    onClick = {
                        onRetryQuestions(mistakes.filter { !it.masteredFlag }.take(10).map { it.toQuizQuestion() })
                    }
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                    Text("Retry All", color = SecondaryCyan)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 4 Summary Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MistakeStatCard("Pending", "$pendingCount", WarningAmber, Modifier.weight(1f))
                        MistakeStatCard("Mastered", "$masteredCount", SuccessGreen, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MistakeStatCard("Repeated", "$repeatedCount", ErrorRed, Modifier.weight(1f))
                        MistakeStatCard("Due Now", "$dueNowCount", SecondaryCyan, Modifier.weight(1f))
                    }
                }
            }

            // Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Pending", "Mastered", "All").forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text(st) },
                                modifier = Modifier.height(48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryViolet.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White,
                                    containerColor = extra.cardBg
                                )
                            )
                        }
                        listOf("All", "Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                            FilterChip(
                                selected = subjectFilter == s,
                                onClick = { subjectFilter = s },
                                label = { Text(if (s == "All") "All Subjects" else s) },
                                modifier = Modifier.height(48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SecondaryCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = SecondaryCyan,
                                    containerColor = extra.cardBg
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Easy", "Medium", "Hard").forEach { d ->
                            FilterChip(
                                selected = diffFilter == d,
                                onClick = { diffFilter = d },
                                label = { Text(if (d == "All") "Any Difficulty" else d) },
                                modifier = Modifier.height(40.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonPurple.copy(alpha = 0.24f),
                                    selectedLabelColor = Color.White,
                                    containerColor = extra.cardBg
                                )
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    StudyArenaCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(40.dp))
                            Text(
                                if (mistakes.isEmpty()) "No mistakes logged yet" else "No mistakes match these filters",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Wrong answers from quizzes, AI quizzes, Arena battles, and mock tests are automatically collected here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.questionKey } }) { rec ->
                    MistakeItemCard(
                        record = rec,
                        onRetrySingle = { onRetryQuestions(listOf(rec.toQuizQuestion())) },
                        onAskAi = {
                            onAskAi("Help me understand this ${rec.subjectId} mistake step-by-step:\n${rec.questionText}")
                        },
                        onEditNote = { noteDialogTarget = rec },
                        onToggleMastered = { onToggleMastered(rec.id, !rec.masteredFlag) },
                        onAddToRevision = { onAddToRevision(rec.subjectId, "Mistake: ${rec.topic}") },
                        onInlineAnswer = { correct -> onMarkAttempt(rec, correct) }
                    )
                }
            }
        }
    }

    noteDialogTarget?.let { target ->
        var noteDraft by remember(target.id) { mutableStateOf(target.personalNote) }
        AlertDialog(
            onDismissRequest = { noteDialogTarget = null },
            title = { Text("Personal Note") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Why I missed it / key takeaway") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveNote(target.id, noteDraft.trim())
                        noteDialogTarget = null
                    }
                ) { Text("Save", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MistakeStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    StudyArenaCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = StatDisplaySmall, color = color)
        }
    }
}

@Composable
private fun MistakeItemCard(
    record: MistakeRecord,
    onRetrySingle: () -> Unit,
    onAskAi: () -> Unit,
    onEditNote: () -> Unit,
    onToggleMastered: () -> Unit,
    onAddToRevision: () -> Unit,
    onInlineAnswer: (Boolean) -> Unit
) {
    val extra = StudyArenaColors.current
    var expanded by remember { mutableStateOf(false) }

    StudyArenaCard(
        borderColor = if (record.masteredFlag) SuccessGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.35f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = PrimaryViolet.copy(alpha = 0.2f)) {
                        Text(
                            record.subjectId,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonPurple,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        "${record.difficulty} · Missed ${record.wrongCount}×",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (record.wrongCount >= 2) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (record.masteredFlag) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Mastered", tint = SuccessGreen, modifier = Modifier.size(20.dp))
                }
            }

            Text(
                record.questionText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = if (expanded) 12 else 3,
                overflow = TextOverflow.Ellipsis
            )

            // Quick inline options when expanded
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    record.options.forEachIndexed { idx, opt ->
                        val isCorrect = idx == record.correctAnswerIndex
                        val isStudent = idx == record.studentAnswerIndex
                        val bg = when {
                            isCorrect -> SuccessGreen.copy(alpha = 0.16f)
                            isStudent -> ErrorRed.copy(alpha = 0.14f)
                            else -> extra.elevatedSurface
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isCorrect -> SuccessGreen
                                    isStudent -> ErrorRed
                                    else -> extra.border
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInlineAnswer(isCorrect) }
                        ) {
                            Text(
                                "${('A' + idx)}. $opt",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (record.explanation.isNotBlank()) {
                        Text(
                            "Explanation: ${record.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCyan
                        )
                    }
                    if (record.formula.isNotBlank()) {
                        Text(
                            "Formula: ${record.formula}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonPurple
                        )
                    }
                }
            }

            if (record.personalNote.isNotBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = extra.secondaryBg) {
                    Text(
                        "Note: ${record.personalNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlineActionButton(
                    text = if (expanded) "Hide Answer" else "Reveal",
                    onClick = { expanded = !expanded }
                )
                OutlineActionButton(
                    text = "Retry",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onRetrySingle,
                    accentColor = SecondaryCyan
                )
                OutlineActionButton(
                    text = "Ask AI",
                    icon = Icons.Rounded.Psychology,
                    onClick = onAskAi,
                    accentColor = NeonPurple
                )
                OutlineActionButton(
                    text = "Note",
                    icon = Icons.Rounded.EditNote,
                    onClick = onEditNote
                )
                OutlineActionButton(
                    text = "Plan",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = onAddToRevision
                )
                OutlineActionButton(
                    text = if (record.masteredFlag) "Unmark" else "Mastered",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = onToggleMastered,
                    accentColor = SuccessGreen
                )
            }
        }
    }
}
