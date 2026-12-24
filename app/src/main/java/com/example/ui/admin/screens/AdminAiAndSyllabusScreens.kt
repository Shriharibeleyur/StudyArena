package com.example.ui.admin.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminQuestionRecord
import com.example.model.AdminRole
import com.example.model.DefaultFeatureCatalog
import com.example.model.ExamConfiguration
import com.example.model.QuestionType
import com.example.model.SyllabusChapter
import com.example.model.SyllabusSubject
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.admin.MathFormulaText
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAiGeneratorScreen(
    role: AdminRole,
    drafts: List<AdminQuestionRecord>,
    isGenerating: Boolean,
    errorMessage: String?,
    onGenerate: (
        exam: String, classLevel: String, subject: String, chapter: String, topic: String,
        pageHint: String, count: Int, difficulty: String, questionType: String, language: String,
        explanations: Boolean, formulas: Boolean, sourceText: String, pdfBytes: ByteArray?
    ) -> Unit,
    onApproveDraft: (Int) -> Unit,
    onRejectDraft: (Int) -> Unit,
    onApproveAll: () -> Unit
) {
    val context = LocalContext.current
    var exam by remember { mutableStateOf("KCET") }
    var classLevel by remember { mutableStateOf("Class 12") }
    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var pageHint by remember { mutableStateOf("") }
    var count by remember { mutableFloatStateOf(5f) }
    var difficulty by remember { mutableStateOf("MEDIUM") }
    var qType by remember { mutableStateOf(QuestionType.SINGLE_MCQ) }
    var language by remember { mutableStateOf("English") }
    var explanations by remember { mutableStateOf(true) }
    var formulas by remember { mutableStateOf(true) }
    var sourceText by remember { mutableStateOf("") }
    var pdfName by remember { mutableStateOf<String?>(null) }
    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null && bytes.size <= 15 * 1024 * 1024) {
                pdfBytes = bytes
                pdfName = uri.lastPathSegment ?: "material.pdf"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminCard(borderColor = NeonPurple.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurple)
                        Text("AI Question Generator (Pending Review Only)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    }
                    Text(
                        "Uses Firebase AI Logic (Gemini) securely with App Check. Generated questions are NEVER published automatically — authorized review is required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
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
                    OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pageHint, { pageHint = it }, label = { Text("Page range (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sourceText, { sourceText = it }, label = { Text("Reference notes / syllabus text") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(pdfName ?: "Attach Authorized PDF", color = SecondaryCyan)
                        }
                        if (pdfBytes != null) {
                            OutlinedButton(onClick = { pdfBytes = null; pdfName = null }) { Text("Clear PDF") }
                        }
                    }

                    Text("Questions to generate: ${count.toInt()}", style = MaterialTheme.typography.bodySmall, color = TextPrimaryDark)
                    Slider(value = count, onValueChange = { count = it }, valueRange = 1f..10f, steps = 8)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Include detailed explanations", color = TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = explanations, onCheckedChange = { explanations = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Include formulas", color = TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                        Switch(checked = formulas, onCheckedChange = { formulas = it })
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(errorMessage, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            onGenerate(
                                exam, classLevel, subject, chapter, topic, pageHint, count.toInt(),
                                difficulty, qType.code, language, explanations, formulas, sourceText, pdfBytes
                            )
                        },
                        enabled = role.canManageContent && !isGenerating && (sourceText.isNotBlank() || pdfBytes != null || chapter.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text("Generating structured questions...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Generate Draft Questions")
                        }
                    }
                }
            }
        }

        if (drafts.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pending Review (${drafts.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    Button(onClick = onApproveAll, colors = ButtonDefaults.buttonColors(containerColor = CorrectEmerald)) {
                        Text("Approve All as Drafts", color = Color.Black)
                    }
                }
            }
            itemsIndexed(drafts) { idx, q ->
                AdminCard(borderColor = WarningAmber.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${q.exam} · ${q.subject} · ${q.difficulty}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            AdminStatusBadge("PENDING REVIEW", WarningAmber)
                        }
                        MathFormulaText(q.questionText)
                        q.options.forEachIndexed { oIdx, opt ->
                            if (opt.isNotBlank()) Text("${('A' + oIdx)}. $opt", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }
                        Text("Answer: ${q.correctAnswer}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = CorrectEmerald)
                        if (q.explanation.isNotBlank()) Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onApproveDraft(idx) }, colors = ButtonDefaults.buttonColors(containerColor = CorrectEmerald)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Approve Draft", color = Color.Black)
                            }
                            OutlinedButton(onClick = { onRejectDraft(idx) }, border = BorderStroke(1.dp, ErrorRed)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Reject", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminExamsScreen(
    role: AdminRole,
    exams: List<ExamConfiguration>,
    questions: List<AdminQuestionRecord>,
    onSaveExam: (ExamConfiguration) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("180") }
    var posMarks by remember { mutableStateOf("4") }
    var negMarks by remember { mutableStateOf("1") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (role.canManageContent) {
            item {
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add / Update Examination", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(code, { code = it }, label = { Text("Code (e.g. KCET)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(name, { name = it }, label = { Text("Exam Name") }, singleLine = true, modifier = Modifier.weight(1.4f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(posMarks, { posMarks = it }, label = { Text("+Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(negMarks, { negMarks = it }, label = { Text("-Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                onSaveExam(
                                    ExamConfiguration(
                                        code = code.uppercase().trim(),
                                        name = name.trim(),
                                        durationMinutes = duration.toIntOrNull() ?: 180,
                                        positiveMarks = posMarks.toDoubleOrNull() ?: 1.0,
                                        negativeMarks = negMarks.toDoubleOrNull() ?: 0.0,
                                        subjects = DefaultFeatureCatalog.subjectsList.map { s ->
                                            SyllabusSubject(subjectId = s.lowercase(), name = s)
                                        }
                                    )
                                )
                                code = ""; name = ""
                            },
                            enabled = code.isNotBlank() && name.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Save Exam")
                        }
                    }
                }
            }
        }
        if (exams.isEmpty()) {
            item { AdminEmptyState("No custom exams configured", "Create exams above to manage marking schemes, years, and syllabus hierarchy.", Icons.Rounded.School) }
        } else {
            items(exams, key = { it.id.ifBlank { it.code } }) { exam ->
                val qCount = questions.count { it.exam.equals(exam.code, true) || it.exam.equals(exam.name, true) }
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${exam.name} (${exam.code})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            AdminStatusBadge(if (exam.archivedFlag) "Archived" else "Active", if (exam.archivedFlag) WarningAmber else CorrectEmerald)
                        }
                        Text("Duration: ${exam.durationMinutes} min · +${exam.positiveMarks} / -${exam.negativeMarks} · Questions: $qCount · v${exam.version}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        if (role.canManageContent) {
                            OutlinedButton(onClick = { onSaveExam(exam.copy(archivedFlag = !exam.archivedFlag, version = exam.version + 1)) }, border = BorderStroke(1.dp, BorderColor)) {
                                Text(if (exam.archivedFlag) "Restore Exam" else "Archive Exam")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSubjectsScreen(
    role: AdminRole,
    exams: List<ExamConfiguration>,
    questions: List<AdminQuestionRecord>,
    onSaveExam: (ExamConfiguration) -> Unit
) {
    var newSubjectName by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exams.isEmpty()) {
            item { AdminEmptyState("Create an examination first", "Subjects attach to Examinations in the syllabus hierarchy.", Icons.Rounded.Book) }
        } else {
            items(exams, key = { it.id }) { exam ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${exam.name} — Subjects (${exam.subjects.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        exam.subjects.forEach { subj ->
                            val cnt = questions.count { it.exam.equals(exam.code, true) && it.subject.equals(subj.name, true) }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${subj.name} (${subj.classLevel})", style = MaterialTheme.typography.bodyMedium, color = TextPrimaryDark)
                                Text("$cnt questions · ${subj.chapters.size} chapters", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            }
                        }
                        if (role.canManageContent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(newSubjectName, { newSubjectName = it }, label = { Text("Add Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        val sName = newSubjectName.trim()
                                        if (sName.isNotBlank()) {
                                            val updated = exam.subjects + SyllabusSubject(subjectId = sName.lowercase(), name = sName)
                                            onSaveExam(exam.copy(subjects = updated, version = exam.version + 1))
                                            newSubjectName = ""
                                        }
                                    },
                                    enabled = newSubjectName.isNotBlank()
                                ) { Text("Add") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminChaptersScreen(
    role: AdminRole,
    exams: List<ExamConfiguration>,
    questions: List<AdminQuestionRecord>,
    onSaveExam: (ExamConfiguration) -> Unit
) {
    var chapterTitle by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exams.isEmpty()) {
            item { AdminEmptyState("No syllabus chapters yet", "Create an examination and subjects first to organize chapters and topics.", Icons.Rounded.Layers) }
        } else {
            items(exams, key = { it.id }) { exam ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${exam.name} — Chapters & Topics", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        exam.subjects.forEach { subj ->
                            Text(subj.name, style = MaterialTheme.typography.titleSmall, color = SecondaryCyan)
                            if (subj.chapters.isEmpty()) {
                                Text("No chapters yet.", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                            } else {
                                subj.chapters.sortedBy { it.orderIndex }.forEach { ch ->
                                    val cnt = questions.count { it.chapter.equals(ch.title, true) }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${ch.orderIndex + 1}. ${ch.title}", style = MaterialTheme.typography.bodySmall, color = TextPrimaryDark)
                                        Text("$cnt Qs", style = MaterialTheme.typography.labelSmall, color = CorrectEmerald)
                                    }
                                }
                            }
                            if (role.canManageContent) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(chapterTitle, { chapterTitle = it }, label = { Text("New chapter for ${subj.name}") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            val title = chapterTitle.trim()
                                            if (title.isNotBlank()) {
                                                val newCh = SyllabusChapter(
                                                    chapterId = title.lowercase().replace(Regex("[^a-z0-9]"), "_"),
                                                    title = title,
                                                    orderIndex = subj.chapters.size
                                                )
                                                val nextSubjects = exam.subjects.map {
                                                    if (it.subjectId == subj.subjectId) it.copy(chapters = it.chapters + newCh) else it
                                                }
                                                onSaveExam(exam.copy(subjects = nextSubjects, version = exam.version + 1))
                                                chapterTitle = ""
                                            }
                                        },
                                        enabled = chapterTitle.isNotBlank()
                                    ) { Text("Add") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
