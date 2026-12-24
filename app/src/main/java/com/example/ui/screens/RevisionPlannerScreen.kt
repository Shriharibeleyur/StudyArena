package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RevisionPlan
import com.example.model.RevisionTask
import com.example.model.TopicPerformance
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.RevisionScheduler
import com.example.util.formatShortDate

@Composable
fun RevisionPlannerScreen(
    targetExam: String,
    plan: RevisionPlan?,
    tasks: List<RevisionTask>,
    weakTopics: List<TopicPerformance>,
    dueMistakesCount: Int,
    dueFlashcardsCount: Int,
    onBack: () -> Unit,
    onSavePlan: (RevisionPlan) -> Unit,
    onRebalanceMissed: () -> Unit,
    onToggleTaskDone: (taskId: String, done: Boolean) -> Unit,
    onRescheduleTask: (taskId: String, newDayKey: String) -> Unit,
    onStartTask: (RevisionTask) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current

    var viewMode by remember { mutableStateOf("Daily") } // Daily, Weekly, Monthly
    var showSetupDialog by remember { mutableStateOf(plan == null) }

    val todayKey = remember { RevisionScheduler.todayKey() }
    val tomorrowKey = remember { RevisionScheduler.dayKeyForOffset(1) }
    val daysLeft = remember(plan?.examDateMillis) {
        RevisionScheduler.daysUntilExam(plan?.examDateMillis ?: 0L)
    }

    val filteredTasks = remember(tasks, viewMode, todayKey) {
        when (viewMode) {
            "Daily" -> tasks.filter { it.dayKey == todayKey }
            "Weekly" -> {
                val weekKeys = (0..6).map { RevisionScheduler.dayKeyForOffset(it) }.toSet()
                tasks.filter { it.dayKey in weekKeys }
            }
            else -> tasks
        }.sortedWith(compareBy({ it.dayKey }, { it.startTimeLabel }))
    }

    val overdueCount = tasks.count { !it.completedFlag && it.taskType != "break" && it.dayKey < todayKey }
    val todayDone = tasks.count { it.dayKey == todayKey && it.taskType != "break" && it.completedFlag }
    val todayTotal = tasks.count { it.dayKey == todayKey && it.taskType != "break" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("planner_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Revision Planner", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "$targetExam · Spaced repetition schedule",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showSetupDialog = true }, modifier = Modifier.testTag("planner_settings")) {
                Icon(Icons.Rounded.Tune, contentDescription = "Edit plan preferences", tint = SecondaryCyan)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Countdown + Today Summary Hero
            item {
                StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Exam Countdown", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (daysLeft >= 0) "$daysLeft days left" else "Set exam date",
                                style = StatDisplayMedium,
                                color = SecondaryCyan
                            )
                            Text(
                                if (plan?.examDateMillis ?: 0L > 0L) formatShortDate(plan!!.examDateMillis)
                                else "Tap Tune to configure schedule",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$todayDone / $todayTotal", style = StatDisplayMedium, color = SuccessGreen)
                            Text(
                                "${plan?.dailyMinutes ?: 90}m daily goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonPurple
                            )
                        }
                    }
                }
            }

            // Actions Row
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineActionButton(
                        text = "Rebuild Plan",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { showSetupDialog = true },
                        modifier = Modifier.weight(1f),
                        accentColor = SecondaryCyan
                    )
                    OutlineActionButton(
                        text = if (overdueCount > 0) "Rebalance ($overdueCount)" else "All Caught Up",
                        icon = Icons.Rounded.Refresh,
                        onClick = onRebalanceMissed,
                        modifier = Modifier.weight(1f),
                        accentColor = if (overdueCount > 0) WarningAmber else SuccessGreen
                    )
                }
            }

            // View Mode Tabs
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily", "Weekly", "Monthly").forEach { mode ->
                        FilterChip(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            label = { Text(mode) },
                            modifier = Modifier.height(48.dp).testTag("planner_view_${mode.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryViolet.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White,
                                containerColor = extra.cardBg
                            )
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    StudyArenaCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(40.dp))
                            Text("No blocks scheduled for $viewMode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            GradientButton(
                                text = "Generate 7-Day Plan",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { showSetupDialog = true }
                            )
                        }
                    }
                }
            } else {
                items(filteredTasks, key = { it.id.ifBlank { "${it.dayKey}_${it.startTimeLabel}_${it.chapterTitle}" } }) { task ->
                    val isBreak = task.taskType == "break"
                    StudyArenaCard(
                        containerColor = if (isBreak) extra.secondaryBg else extra.cardBg,
                        borderColor = when {
                            task.completedFlag -> SuccessGreen.copy(alpha = 0.5f)
                            task.priority == "High" -> NeonPurple.copy(alpha = 0.5f)
                            else -> extra.border
                        },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isBreak) {
                                Icon(Icons.Rounded.Coffee, contentDescription = "Break", tint = WarningAmber, modifier = Modifier.size(26.dp).padding(start = 6.dp))
                            } else {
                                Checkbox(
                                    checked = task.completedFlag,
                                    onCheckedChange = { onToggleTaskDone(task.id, it) },
                                    colors = CheckboxDefaults.colors(checkedColor = SuccessGreen)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    task.chapterTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${task.dayKey} · ${task.startTimeLabel} · ${task.durationMinutes} min · ${task.subjectId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (task.notes.isNotBlank()) {
                                    Text(
                                        task.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!isBreak && !task.completedFlag) {
                                Column(horizontalAlignment = Alignment.End) {
                                    IconButton(onClick = { onStartTask(task) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Start task", tint = SecondaryCyan)
                                    }
                                    if (task.dayKey == todayKey) {
                                        TextButton(onClick = { onRescheduleTask(task.id, tomorrowKey) }) {
                                            Text("Move", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetupDialog) {
        var daysAhead by remember { mutableIntStateOf(daysLeft.takeIf { it > 0 } ?: 90) }
        var dailyMins by remember { mutableIntStateOf(plan?.dailyMinutes ?: 90) }
        var breakMins by remember { mutableIntStateOf(plan?.breakMinutes ?: 15) }
        var startHour by remember { mutableIntStateOf(plan?.preferredStartHour ?: 17) }
        var diffSubjects by remember { mutableStateOf(plan?.difficultSubjects?.toSet() ?: setOf("Physics")) }

        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            title = { Text("Plan Preferences ($targetExam)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Days until exam: $daysAhead days", style = MaterialTheme.typography.labelLarge)
                    Slider(value = daysAhead.toFloat(), onValueChange = { daysAhead = it.toInt() }, valueRange = 7f..365f)

                    Text("Daily study time: $dailyMins min", style = MaterialTheme.typography.labelLarge)
                    Slider(value = dailyMins.toFloat(), onValueChange = { dailyMins = (it.toInt() / 15) * 15 }, valueRange = 30f..240f)

                    Text("Break duration: $breakMins min", style = MaterialTheme.typography.labelLarge)
                    Slider(value = breakMins.toFloat(), onValueChange = { breakMins = (it.toInt() / 5) * 5 }, valueRange = 5f..30f)

                    Text("Start hour: $startHour:00", style = MaterialTheme.typography.labelLarge)
                    Slider(value = startHour.toFloat(), onValueChange = { startHour = it.toInt() }, valueRange = 6f..20f)

                    Text("Focus / Difficult Subjects", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                            val sel = s in diffSubjects
                            FilterChip(
                                selected = sel,
                                onClick = { diffSubjects = if (sel) diffSubjects - s else diffSubjects + s },
                                label = { Text(s.take(5)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val examMillis = System.currentTimeMillis() + daysAhead * 24L * 60L * 60L * 1000L
                        onSavePlan(
                            RevisionPlan(
                                targetExam = targetExam,
                                examDateMillis = examMillis,
                                dailyMinutes = dailyMins.coerceAtLeast(30),
                                breakMinutes = breakMins.coerceAtLeast(5),
                                preferredStartHour = startHour.coerceIn(6, 20),
                                difficultSubjects = diffSubjects.toList()
                            )
                        )
                        showSetupDialog = false
                    }
                ) { Text("Generate Plan", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showSetupDialog = false }) { Text("Cancel") }
            }
        )
    }
}
