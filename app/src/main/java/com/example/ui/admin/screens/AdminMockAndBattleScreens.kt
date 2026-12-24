package com.example.ui.admin.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AdminRoute
import com.example.model.BattleRoom
import com.example.model.DefaultFeatureCatalog
import com.example.model.MockTestConfiguration
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminReasonDialog
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.util.AdminFormatters

@Composable
fun AdminMockTestsScreen(
    role: AdminRole,
    mockTests: List<MockTestConfiguration>,
    onNavigate: (AdminRoute) -> Unit,
    onUpdateTest: (MockTestConfiguration) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (role.canManageContent) {
            item {
                Button(onClick = { onNavigate(AdminRoute.CreateMockTest) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Create Mock Test")
                }
            }
        }
        if (mockTests.isEmpty()) {
            item { AdminEmptyState("No mock tests created yet", "Design full-length or subject mock tests with marking rules and analytics.", Icons.Rounded.Assignment) }
        } else {
            items(mockTests, key = { it.id.ifBlank { it.title } }) { test ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(test.title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                                Text("${test.exam} · ${test.questionCount} Qs · ${test.durationMinutes}m · ${test.accessTier} · v${test.version}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            }
                            AdminStatusBadge(
                                test.status,
                                when (test.status) {
                                    "PUBLISHED" -> CorrectEmerald
                                    "ARCHIVED" -> WarningAmber
                                    else -> PrimaryViolet
                                }
                            )
                        }
                        Text(
                            "Participants: ${test.participantsCount} · Avg: ${"%.1f".format(test.avgScore)} / ${test.maxMarks} · High: ${"%.1f".format(test.highestScore)} · Neg: -${test.negativeMarking}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        if (role.canManageContent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (test.status != "PUBLISHED") {
                                    Button(onClick = { onUpdateTest(test.copy(status = "PUBLISHED")) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)) {
                                        Text("Publish")
                                    }
                                }
                                if (test.status != "ARCHIVED") {
                                    OutlinedButton(onClick = { onUpdateTest(test.copy(status = "ARCHIVED")) }, border = BorderStroke(1.dp, WarningAmber)) {
                                        Text("Archive", color = WarningAmber)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCreateMockTestScreen(
    questions: List<AdminQuestionRecord>,
    onBack: () -> Unit,
    onSave: (MockTestConfiguration) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var exam by remember { mutableStateOf("KCET") }
    var questionCount by remember { mutableStateOf("30") }
    var duration by remember { mutableStateOf("60") }
    var maxMarks by remember { mutableStateOf("60") }
    var negative by remember { mutableStateOf("0") }
    var accessTier by remember { mutableStateOf("FREE") }
    var attempts by remember { mutableStateOf("3") }
    var instructions by remember { mutableStateOf("Read every question carefully before answering.") }

    val approvedIds = remember(questions, exam) {
        questions.filter { it.exam.equals(exam, true) && it.reviewStatus == "APPROVED" }.map { it.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, BorderColor)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Back to Mock Tests")
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mock Test Configuration", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    OutlinedTextField(title, { title = it }, label = { Text("Test Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultFeatureCatalog.examNames.forEach { e ->
                            FilterChip(selected = exam == e, onClick = { exam = e }, label = { Text(e) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(questionCount, { questionCount = it.filter(Char::isDigit) }, label = { Text("Questions") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Minutes") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(maxMarks, { maxMarks = it }, label = { Text("Max Marks") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(negative, { negative = it }, label = { Text("Negative") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(attempts, { attempts = it.filter(Char::isDigit) }, label = { Text("Attempts") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("FREE", "PRO").forEach { tier ->
                            FilterChip(selected = accessTier == tier, onClick = { accessTier = tier }, label = { Text(tier) })
                        }
                    }
                    OutlinedTextField(instructions, { instructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Text("Approved $exam questions available for auto-selection: ${approvedIds.size}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSave(
                                    MockTestConfiguration(
                                        title = title, description = description, exam = exam,
                                        questionCount = questionCount.toIntOrNull() ?: 30,
                                        durationMinutes = duration.toIntOrNull() ?: 60,
                                        maxMarks = maxMarks.toDoubleOrNull() ?: 60.0,
                                        negativeMarking = negative.toDoubleOrNull() ?: 0.0,
                                        instructions = instructions, accessTier = accessTier,
                                        allowedAttempts = attempts.toIntOrNull() ?: 3,
                                        status = "DRAFT",
                                        questionIds = approvedIds.shuffled().take(questionCount.toIntOrNull() ?: 30)
                                    )
                                )
                            },
                            enabled = title.trim().length >= 3
                        ) { Text("Save Draft") }
                        Button(
                            onClick = {
                                onSave(
                                    MockTestConfiguration(
                                        title = title, description = description, exam = exam,
                                        questionCount = questionCount.toIntOrNull() ?: 30,
                                        durationMinutes = duration.toIntOrNull() ?: 60,
                                        maxMarks = maxMarks.toDoubleOrNull() ?: 60.0,
                                        negativeMarking = negative.toDoubleOrNull() ?: 0.0,
                                        instructions = instructions, accessTier = accessTier,
                                        allowedAttempts = attempts.toIntOrNull() ?: 3,
                                        status = "SCHEDULED",
                                        questionIds = approvedIds.shuffled().take(questionCount.toIntOrNull() ?: 30)
                                    )
                                )
                            },
                            enabled = title.trim().length >= 3,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                        ) { Text("Schedule Mock") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBattlesScreen(
    role: AdminRole,
    battles: List<BattleRoom>,
    onCloseBattle: (String, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var closeTarget by remember { mutableStateOf<BattleRoom?>(null) }

    val filtered = remember(battles, statusFilter) {
        if (statusFilter == "ALL") battles else battles.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminCard {
                Text(
                    "Active: ${battles.count { it.status == "IN_PROGRESS" }} · Waiting: ${battles.count { it.status == "WAITING" }} · Completed: ${battles.count { it.status == "FINISHED" }} · Cancelled: ${battles.count { it.status == "CANCELLED" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryCyan
                )
                Spacer(Modifier.size(4.dp))
                Text("Private invitation tokens are redacted. Moderators cannot alter battle scores.", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
            }
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "IN_PROGRESS", "WAITING", "FINISHED", "CANCELLED").forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { AdminEmptyState("No battles in this state", "Live 1v1 quiz battle rooms appear here automatically.", Icons.Rounded.Bolt) }
        } else {
            items(filtered, key = { it.id.ifBlank { it.roomCode } }) { room ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Room ${room.roomCode} · ${room.subjectId}", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            AdminStatusBadge(
                                room.status,
                                when (room.status) {
                                    "IN_PROGRESS" -> CorrectEmerald
                                    "WAITING" -> WarningAmber
                                    "CANCELLED" -> ErrorRed
                                    else -> SecondaryCyan
                                }
                            )
                        }
                        Text("${room.hostName} (${room.hostScore}) vs ${room.guestName.ifBlank { "Waiting..." }} (${room.guestScore})", style = MaterialTheme.typography.bodySmall, color = TextPrimaryDark)
                        Text("Questions: ${room.questionCount} · Created: ${AdminFormatters.formatDateTime(room.createdAt?.toDate()?.time)}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        if (role.canModerate && (room.status == "WAITING" || room.status == "IN_PROGRESS")) {
                            OutlinedButton(onClick = { closeTarget = room }, border = BorderStroke(1.dp, ErrorRed)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Close Abandoned Room", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    closeTarget?.let { target ->
        AdminReasonDialog(
            title = "Close Room ${target.roomCode}?",
            message = "Marks this room CANCELLED without modifying scores and records an audit entry.",
            confirmLabel = "Close Room",
            onConfirm = { reason ->
                onCloseBattle(target.id, reason)
                closeTarget = null
            },
            onDismiss = { closeTarget = null }
        )
    }
}
