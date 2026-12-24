package com.example.ui.admin.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.AdminRoute
import com.example.model.BulkImportResult
import com.example.model.DefaultFeatureCatalog
import com.example.model.QuestionType
import com.example.model.StudentAdminSummary
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminConfirmDialog
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminReasonDialog
import com.example.ui.admin.AdminSearchBar
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.admin.MathFormulaText
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.util.AdminFormatters
import com.example.util.BulkQuestionParser

@Composable
fun AdminUsersScreen(
    role: AdminRole,
    students: List<StudentAdminSummary>,
    globalQuery: String,
    onOpenUser: (String) -> Unit,
    onSuspendUser: (String, Boolean, String) -> Unit
) {
    var localSearch by remember { mutableStateOf("") }
    var examFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var suspendTarget by remember { mutableStateOf<StudentAdminSummary?>(null) }
    var restoreTarget by remember { mutableStateOf<StudentAdminSummary?>(null) }

    val q = (localSearch.ifBlank { globalQuery }).trim().lowercase()
    val filtered = remember(students, q, examFilter, statusFilter) {
        students.filter { s ->
            val matchQ = q.isEmpty() || s.username.lowercase().contains(q) || s.userId.lowercase().contains(q) || s.id.lowercase().contains(q)
            val matchExam = examFilter == "ALL" || s.targetExam.equals(examFilter, ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> !s.suspendedFlag
                "SUSPENDED" -> s.suspendedFlag
                else -> true
            }
            matchQ && matchExam && matchStatus
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSearchBar(localSearch, "Search by username or student ID...", { localSearch = it })
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "ACTIVE", "SUSPENDED").forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
                (listOf("ALL") + DefaultFeatureCatalog.examNames.take(4)).forEach { ex ->
                    FilterChip(selected = examFilter == ex, onClick = { examFilter = ex }, label = { Text(if (ex == "ALL") "All Exams" else ex) })
                }
            }
        }
        item {
            Text("Showing ${filtered.size} of ${students.size} students (private AI chats, PDFs & passwords excluded)", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
        }
        if (filtered.isEmpty()) {
            item {
                AdminEmptyState("No matching students", "Adjust filters or wait for student accounts to register.", Icons.Rounded.Group)
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.userId } }) { student ->
                val uid = student.userId.ifBlank { student.id }
                AdminCard(modifier = Modifier.fillMaxWidth().clickable { onOpenUser(uid) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.username.ifBlank { "Unnamed Student" }, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                                Text("ID: ${uid.take(16)} · ${student.targetExam} · ${student.academicLevel}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                            }
                            AdminStatusBadge(
                                if (student.suspendedFlag) "Suspended" else "Active",
                                if (student.suspendedFlag) ErrorRed else CorrectEmerald
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("XP: ${student.xp} · Quizzes: ${student.totalQuizzes} · Wins: ${student.wins} · Streak: ${student.streakDays}d", style = MaterialTheme.typography.bodySmall, color = SecondaryCyan)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onOpenUser(uid) }, border = BorderStroke(1.dp, BorderColor)) {
                                Text("Details", color = TextPrimaryDark)
                            }
                            if (role.canModerate) {
                                if (student.suspendedFlag) {
                                    OutlinedButton(onClick = { restoreTarget = student }, border = BorderStroke(1.dp, CorrectEmerald)) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = CorrectEmerald, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Restore", color = CorrectEmerald)
                                    }
                                } else {
                                    OutlinedButton(onClick = { suspendTarget = student }, border = BorderStroke(1.dp, ErrorRed)) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Suspend", color = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspendTarget?.let { target ->
        AdminReasonDialog(
            title = "Suspend ${target.username}?",
            message = "This flags the account as suspended and records an immutable audit log entry.",
            confirmLabel = "Suspend Account",
            onConfirm = { reason ->
                onSuspendUser(target.userId.ifBlank { target.id }, true, reason)
                suspendTarget = null
            },
            onDismiss = { suspendTarget = null }
        )
    }

    restoreTarget?.let { target ->
        AdminConfirmDialog(
            title = "Restore ${target.username}?",
            message = "Restores standard student access and records the action in audit logs.",
            confirmLabel = "Restore",
            onConfirm = {
                onSuspendUser(target.userId.ifBlank { target.id }, false, "Restored by moderator")
                restoreTarget = null
            },
            onDismiss = { restoreTarget = null }
        )
    }
}

@Composable
fun AdminUserDetailScreen(
    role: AdminRole,
    student: StudentAdminSummary?,
    userId: String,
    onBack: () -> Unit,
    onSuspend: (Boolean, String) -> Unit,
    onModerateUsername: (String, String) -> Unit,
    onSendNotification: (String, String) -> Unit
) {
    var showSuspend by remember { mutableStateOf(false) }
    var showNotify by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var newName by remember(student) { mutableStateOf(student?.username.orEmpty()) }
    var renameReason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, BorderColor)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Back to Students")
            }
        }
        if (student == null) {
            item {
                AdminEmptyState("Student not loaded", "No profile matched ID $userId in the current bounded snapshot.", Icons.Rounded.Group)
            }
        } else {
            item {
                AdminCard(borderColor = PrimaryViolet.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(student.username, style = MaterialTheme.typography.headlineSmall, color = TextPrimaryDark)
                                Text("Student ID: $userId", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                            }
                            AdminStatusBadge(if (student.suspendedFlag) "Suspended" else "Active", if (student.suspendedFlag) ErrorRed else CorrectEmerald)
                        }
                        Text("Exam: ${student.targetExam} · Level: ${student.academicLevel} · Rank: ${student.rank}", style = MaterialTheme.typography.bodyMedium, color = SecondaryCyan)
                        Text("Registered: ${AdminFormatters.formatDate(student.createdAt?.toDate()?.time)} · Last active: ${AdminFormatters.formatDateTime(student.updatedAt?.toDate()?.time)}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        if (student.suspendedFlag && student.suspensionReason.isNotBlank()) {
                            Text("Suspension Reason: ${student.suspensionReason}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                        }
                    }
                }
            }
            item {
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Academic & Battle Summary", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        Text("Total XP: ${student.xp} (Level ${student.level})", color = TextSecondaryDark)
                        Text("Quizzes Completed: ${student.totalQuizzes} · Best Score: ${student.bestScorePct}%", color = TextSecondaryDark)
                        Text("Battles Played: ${student.totalBattles} · Wins: ${student.wins}", color = TextSecondaryDark)
                        Text("Streak: ${student.streakDays} days", color = TextSecondaryDark)
                        Text("Privacy Notice: Private AI conversations, personal PDFs, and passwords are never exposed to admin accounts.", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                    }
                }
            }
            if (role.canModerate) {
                item {
                    AdminCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Moderation Actions (Audited)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Button(onClick = { showNotify = true }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Notify")
                                }
                                OutlinedButton(onClick = { showRename = true }, border = BorderStroke(1.dp, SecondaryCyan)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Moderate Name", color = SecondaryCyan)
                                }
                                OutlinedButton(
                                    onClick = { if (student.suspendedFlag) onSuspend(false, "Restored by moderator") else showSuspend = true },
                                    border = BorderStroke(1.dp, if (student.suspendedFlag) CorrectEmerald else ErrorRed)
                                ) {
                                    Text(if (student.suspendedFlag) "Restore Account" else "Suspend Account", color = if (student.suspendedFlag) CorrectEmerald else ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSuspend) {
        AdminReasonDialog(
            title = "Suspend Account",
            message = "Enter a documented reason for suspending this student.",
            confirmLabel = "Suspend",
            onConfirm = { r -> onSuspend(true, r); showSuspend = false },
            onDismiss = { showSuspend = false }
        )
    }
    if (showNotify) {
        AlertDialog(
            onDismissRequest = { showNotify = false },
            containerColor = ElevatedSurface,
            title = { Text("Send Account Notification", color = TextPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(notifTitle, { notifTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notifBody, { notifBody = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onSendNotification(notifTitle, notifBody); showNotify = false; notifTitle = ""; notifBody = "" }, enabled = notifTitle.isNotBlank() && notifBody.isNotBlank()) {
                    Text("Send")
                }
            },
            dismissButton = { TextButton(onClick = { showNotify = false }) { Text("Cancel") } }
        )
    }
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = ElevatedSurface,
            title = { Text("Moderate Username", color = TextPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("New Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(renameReason, { renameReason = it }, label = { Text("Reason (audit log)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onModerateUsername(newName, renameReason); showRename = false }, enabled = newName.isNotBlank() && renameReason.length >= 3) {
                    Text("Update")
                }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminQuestionBankScreen(
    role: AdminRole,
    questions: List<AdminQuestionRecord>,
    globalQuery: String,
    initialStatusFilter: String = "ALL",
    onNavigate: (AdminRoute) -> Unit,
    onUpdateQuestion: (AdminQuestionRecord) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var examFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }

    val q = (search.ifBlank { globalQuery }).trim().lowercase()
    val filtered = remember(questions, q, examFilter, statusFilter) {
        questions.filter { rec ->
            val matchQ = q.isEmpty() || rec.questionText.lowercase().contains(q) || rec.chapter.lowercase().contains(q) || rec.subject.lowercase().contains(q)
            val matchExam = examFilter == "ALL" || rec.exam.equals(examFilter, ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "PUBLISHED" -> rec.publicationStatus == "PUBLISHED"
                "DRAFT" -> rec.publicationStatus == "DRAFT"
                "PENDING" -> rec.reviewStatus == "PENDING_REVIEW"
                "REPORTED" -> rec.reportedCount > 0
                else -> true
            }
            matchQ && matchExam && matchStatus
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (role.canManageContent) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { onNavigate(AdminRoute.CreateQuestion) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet), modifier = Modifier.testTag("admin_add_question_btn")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Add Question")
                    }
                    Button(
                        onClick = { onNavigate(AdminRoute.UploadPdf) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("admin_upload_pdf_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Upload PDF")
                    }
                    OutlinedButton(onClick = { onNavigate(AdminRoute.ImportQuestions) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("CSV / JSON", color = SecondaryCyan)
                    }
                    OutlinedButton(onClick = { onNavigate(AdminRoute.AiGenerator) }, border = BorderStroke(1.dp, NeonPurple)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Generate with AI", color = NeonPurple)
                    }
                }
            }
        }
        item {
            AdminSearchBar(search, "Search questions, chapters, subjects...", { search = it })
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "PUBLISHED", "DRAFT", "PENDING", "REPORTED").forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
                (listOf("ALL") + DefaultFeatureCatalog.examNames).forEach { ex ->
                    FilterChip(selected = examFilter == ex, onClick = { examFilter = ex }, label = { Text(ex) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                AdminEmptyState(
                    title = "No questions in bank",
                    description = "Add curated questions manually, import CSV/JSON drafts, or generate questions with Gemini AI Logic for review.",
                    icon = Icons.Rounded.Quiz,
                    actionLabel = if (role.canManageContent) "Create Question" else null,
                    onAction = if (role.canManageContent) ({ onNavigate(AdminRoute.CreateQuestion) }) else null
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.questionText.hashCode().toString() } }) { rec ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rec.exam} · ${rec.subject} · ${rec.difficulty}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminStatusBadge(rec.reviewStatus, if (rec.reviewStatus == "APPROVED") CorrectEmerald else WarningAmber)
                                AdminStatusBadge(rec.publicationStatus, if (rec.publicationStatus == "PUBLISHED") PrimaryViolet else TextSecondaryDark)
                            }
                        }
                        MathFormulaText(rec.questionText)
                        Text("Chapter: ${rec.chapter} · Type: ${rec.questionType}${if (rec.aiGeneratedFlag) " · AI Draft" else ""}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        if (role.canManageContent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (rec.reviewStatus != "APPROVED") {
                                    OutlinedButton(onClick = { onUpdateQuestion(rec.copy(reviewStatus = "APPROVED")) }, border = BorderStroke(1.dp, CorrectEmerald)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectEmerald, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Approve", color = CorrectEmerald)
                                    }
                                }
                                if (rec.reviewStatus == "APPROVED" && rec.publicationStatus != "PUBLISHED") {
                                    Button(onClick = { onUpdateQuestion(rec.copy(publicationStatus = "PUBLISHED", publishedFlag = true)) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)) {
                                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Publish")
                                    }
                                }
                                if (rec.publicationStatus == "PUBLISHED") {
                                    OutlinedButton(onClick = { onUpdateQuestion(rec.copy(publicationStatus = "ARCHIVED", publishedFlag = false)) }, border = BorderStroke(1.dp, WarningAmber)) {
                                        Text("Archive", color = WarningAmber)
                                    }
                                }
                                if (rec.id.isNotBlank()) {
                                    OutlinedButton(onClick = { onNavigate(AdminRoute.EditQuestion(rec.id)) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                                        Text("Edit", color = SecondaryCyan)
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
fun AdminCreateQuestionScreen(
    adminUid: String,
    existingQuestion: AdminQuestionRecord? = null,
    onBack: () -> Unit,
    onSave: (AdminQuestionRecord, Boolean) -> Unit
) {
    var exam by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.exam ?: "KCET") }
    var classLevel by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.classLevel ?: "Class 12") }
    var subject by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.subject ?: "Physics") }
    var chapter by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.chapter.orEmpty()) }
    var topic by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.topic.orEmpty()) }
    var difficulty by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.difficulty ?: "MEDIUM") }
    var questionType by remember(existingQuestion?.id) {
        mutableStateOf(
            QuestionType.entries.firstOrNull { it.code == existingQuestion?.questionType } ?: QuestionType.SINGLE_MCQ
        )
    }
    var questionText by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.questionText.orEmpty()) }
    var optA by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.options?.getOrNull(0).orEmpty()) }
    var optB by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.options?.getOrNull(1).orEmpty()) }
    var optC by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.options?.getOrNull(2).orEmpty()) }
    var optD by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.options?.getOrNull(3).orEmpty()) }
    var correctAnswer by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.correctAnswer ?: "A") }
    var explanation by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.explanation.orEmpty()) }
    var formula by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.formula.orEmpty()) }
    var source by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.source.orEmpty()) }
    var showPreview by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, BorderColor)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Back to Question Bank")
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Question Metadata", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultFeatureCatalog.examNames.forEach { e ->
                            FilterChip(selected = exam == e, onClick = { exam = e }, label = { Text(e) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultFeatureCatalog.subjectsList.forEach { s ->
                            FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EASY", "MEDIUM", "HARD").forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuestionType.entries.forEach { t ->
                            FilterChip(selected = questionType == t, onClick = { questionType = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(classLevel, { classLevel = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Question Content (supports LaTeX / Unicode math)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    OutlinedTextField(questionText, { questionText = it }, label = { Text("Question Statement *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    if (questionType in listOf(QuestionType.SINGLE_MCQ, QuestionType.MULTI_MCQ, QuestionType.ASSERTION_REASON)) {
                        OutlinedTextField(optA, { optA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optB, { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optC, { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optD, { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(correctAnswer, { correctAnswer = it }, label = { Text("Correct Answer *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(formula, { formula = it }, label = { Text("Formula (e.g. F = kq_1q_2/r^2)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(explanation, { explanation = it }, label = { Text("Step-by-step Explanation") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(source, { source = it }, label = { Text("Source / NCERT Reference") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (showPreview) {
            item {
                AdminCard(borderColor = SecondaryCyan) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LIVE STUDENT PREVIEW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryCyan)
                        MathFormulaText(questionText.ifBlank { "Question statement will appear here..." })
                        listOf("A" to optA, "B" to optB, "C" to optC, "D" to optD).filter { it.second.isNotBlank() }.forEach { (k, v) ->
                            Surface(shape = RoundedCornerShape(10.dp), color = ElevatedSurface, modifier = Modifier.fillMaxWidth()) {
                                MathFormulaText("$k. $v", modifier = Modifier.padding(10.dp))
                            }
                        }
                        if (formula.isNotBlank()) {
                            Text("Formula: ${AdminFormatters.prettifyMath(formula)}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                OutlinedButton(onClick = { showPreview = !showPreview }, border = BorderStroke(1.dp, SecondaryCyan)) {
                    Text(if (showPreview) "Hide Preview" else "Preview as Student", color = SecondaryCyan)
                }
                OutlinedButton(
                    onClick = {
                        onSave(
                            AdminQuestionRecord(
                                id = existingQuestion?.id.orEmpty(),
                                exam = exam, classLevel = classLevel, subject = subject, chapter = chapter,
                                topic = topic, difficulty = difficulty, questionType = questionType.code,
                                questionText = questionText, options = listOf(optA, optB, optC, optD),
                                correctAnswer = correctAnswer, explanation = explanation, formula = formula,
                                source = source,
                                reviewStatus = existingQuestion?.reviewStatus ?: "DRAFT",
                                publicationStatus = existingQuestion?.publicationStatus ?: "DRAFT",
                                publishedFlag = existingQuestion?.publishedFlag ?: false,
                                createdByUid = existingQuestion?.createdByUid?.ifBlank { adminUid } ?: adminUid,
                                updatedByUid = adminUid
                            ),
                            false
                        )
                    },
                    enabled = questionText.trim().length >= 5,
                    border = BorderStroke(1.dp, BorderColor)
                ) { Text(if (existingQuestion != null) "Save Changes" else "Save Draft") }
                Button(
                    onClick = {
                        onSave(
                            AdminQuestionRecord(
                                id = existingQuestion?.id.orEmpty(),
                                exam = exam, classLevel = classLevel, subject = subject, chapter = chapter,
                                topic = topic, difficulty = difficulty, questionType = questionType.code,
                                questionText = questionText, options = listOf(optA, optB, optC, optD),
                                correctAnswer = correctAnswer, explanation = explanation, formula = formula,
                                source = source, reviewStatus = "PENDING_REVIEW",
                                publicationStatus = existingQuestion?.publicationStatus ?: "DRAFT",
                                publishedFlag = existingQuestion?.publishedFlag ?: false,
                                createdByUid = existingQuestion?.createdByUid?.ifBlank { adminUid } ?: adminUid,
                                updatedByUid = adminUid
                            ),
                            true
                        )
                    },
                    enabled = questionText.trim().length >= 5 && correctAnswer.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                ) { Text("Submit for Review") }
            }
        }
    }
}

@Composable
fun AdminImportQuestionsScreen(
    preview: BulkImportResult?,
    onBack: () -> Unit,
    onParseContent: (String, String) -> Unit,
    onConfirmImport: () -> Unit,
    onClearPreview: () -> Unit
) {
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val name = uri.lastPathSegment ?: "import.csv"
            if (content.isNotBlank()) onParseContent(name, content)
        }
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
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
                Text("Back to Question Bank")
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bulk Question Import (CSV / JSON)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    Text(
                        "All valid rows are saved as DRAFT / PENDING_REVIEW — bulk imports never auto-publish. For .xlsx files, export as CSV UTF-8 before importing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Button(onClick = { filePicker.launch(arrayOf("text/csv", "text/plain", "application/json")) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Select CSV / JSON")
                        }
                        OutlinedButton(onClick = { shareText("StudyArena CSV Template", BulkQuestionParser.csvTemplate()) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("CSV Template", color = SecondaryCyan)
                        }
                        OutlinedButton(onClick = { shareText("StudyArena JSON Template", BulkQuestionParser.jsonTemplate()) }, border = BorderStroke(1.dp, NeonPurple)) {
                            Text("JSON Template", color = NeonPurple)
                        }
                    }
                }
            }
        }
        if (preview != null) {
            item {
                AdminCard(borderColor = PrimaryViolet) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Import Summary: ${preview.fileName} (${preview.format})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        Text(
                            "Total: ${preview.rows.size} · Valid: ${preview.validRows.size} · Duplicates: ${preview.duplicateRows.size} · Invalid: ${preview.invalidRows.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCyan
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onConfirmImport, enabled = preview.validRows.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = CorrectEmerald)) {
                                Text("Save ${preview.validRows.size} Drafts", color = Color.Black)
                            }
                            if (preview.invalidRows.isNotEmpty() || preview.duplicateRows.isNotEmpty()) {
                                OutlinedButton(onClick = { shareText("Rejected Import Rows", BulkQuestionParser.buildRejectedReportCsv(preview)) }, border = BorderStroke(1.dp, WarningAmber)) {
                                    Text("Export Rejected", color = WarningAmber)
                                }
                            }
                            OutlinedButton(onClick = onClearPreview) { Text("Clear") }
                        }
                    }
                }
            }
            items(preview.rows.take(50)) { row ->
                val color = when {
                    row.errors.isNotEmpty() -> ErrorRed
                    row.isDuplicate -> WarningAmber
                    else -> CorrectEmerald
                }
                AdminCard(borderColor = color.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Row ${row.rowNumber} · ${row.record.exam} · ${row.record.subject}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                            AdminStatusBadge(if (row.isValid) "Valid" else if (row.isDuplicate) "Duplicate" else "Invalid", color)
                        }
                        MathFormulaText(row.record.questionText.ifBlank { "(empty question)" })
                        if (row.errors.isNotEmpty()) {
                            Text(row.errors.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}
