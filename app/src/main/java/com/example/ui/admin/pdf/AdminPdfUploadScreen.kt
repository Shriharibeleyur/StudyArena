package com.example.ui.admin.pdf

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PdfDocumentProcessor
import com.example.model.PdfDocumentMeta
import com.example.model.PdfImportCatalog
import com.example.model.PdfImportConfig
import com.example.model.PdfImportLogic
import com.example.model.PdfImportMode
import com.example.model.PdfLiveProgressState
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminStatusBadge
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPdfUploadScreen(
    config: PdfImportConfig,
    questionPdf: PdfDocumentMeta?,
    answerKeyPdf: PdfDocumentMeta?,
    fileError: String?,
    answerKeyError: String?,
    validatingFile: Boolean,
    progress: PdfLiveProgressState,
    onConfigChange: ((PdfImportConfig) -> PdfImportConfig) -> Unit,
    onSelectQuestionPdf: (Uri) -> Unit,
    onSelectAnswerKeyPdf: (Uri) -> Unit,
    onRemoveQuestionPdf: () -> Unit,
    onRemoveAnswerKeyPdf: () -> Unit,
    onStartProcessing: () -> Unit,
    onCancelProcessing: () -> Unit,
    onOpenReview: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit
) {
    val questionPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelectQuestionPdf(uri)
    }
    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelectAnswerKeyPdf(uri)
    }

    var paperPreview by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(questionPdf?.localPath) {
        paperPreview?.recycle()
        paperPreview = null
        val path = questionPdf?.localPath ?: return@LaunchedEffect
        PdfDocumentProcessor.renderPageBitmap(path, 1, maxWidthPx = 420).onSuccess {
            paperPreview = it
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.testTag("pdf_upload_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Question Bank")
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    border = BorderStroke(1.dp, SecondaryCyan),
                    modifier = Modifier.testTag("pdf_open_history_btn")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import History", color = SecondaryCyan)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Upload Question Paper",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Text(
                    "Import a real PDF paper, extract structured questions with Gemini AI, inspect diagrams & answers, and publish only approved items.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryDark
                )
            }
        }

        // Live processing card (shown whenever running, cancelled, partial, or failed)
        if (progress.isRunning || progress.importId.isNotBlank() || progress.errorMessages.isNotEmpty()) {
            item {
                LiveProgressCard(
                    progress = progress,
                    onCancel = onCancelProcessing,
                    onOpenReview = { if (progress.importId.isNotBlank()) onOpenReview(progress.importId) }
                )
            }
        }

        // Question Paper Upload Zone
        item {
            PdfUploadDropCard(
                title = "Question Paper PDF *",
                subtitle = "PDF only · Max ${PdfImportCatalog.DEFAULT_MAX_FILE_MB} MB · Validated with PdfRenderer",
                accent = NeonPurple,
                meta = questionPdf,
                previewBitmap = paperPreview,
                error = fileError,
                isValidating = validatingFile,
                onPick = { questionPicker.launch(arrayOf("application/pdf")) },
                onRemove = onRemoveQuestionPdf,
                testTag = "pdf_select_question_paper_btn"
            )
        }

        // Optional Separate Answer Key PDF Upload Zone
        item {
            PdfUploadDropCard(
                title = "Separate Answer Key PDF (Optional)",
                subtitle = "Matched strictly by section, subject, paper code & question number",
                accent = SecondaryCyan,
                meta = answerKeyPdf,
                previewBitmap = null,
                error = answerKeyError,
                isValidating = validatingFile,
                onPick = { keyPicker.launch(arrayOf("application/pdf")) },
                onRemove = onRemoveAnswerKeyPdf,
                testTag = "pdf_select_answer_key_btn",
                isAnswerKey = true
            )
        }

        // 4 Import Modes
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                    PdfImportMode.entries.forEach { mode ->
                        val selected = config.mode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) NeonPurple else BorderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onConfigChange { it.copy(mode = mode) } }
                                .testTag("pdf_mode_${mode.code.lowercase()}"),
                            color = if (selected) NeonPurple.copy(alpha = 0.14f) else ElevatedSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = if (selected) NeonPurple else TextSecondaryDark,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark, fontWeight = FontWeight.SemiBold)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Import Configuration Form
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Paper Metadata & Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimaryDark)

                    Text("Examination", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.exams.forEach { ex ->
                            FilterChip(
                                selected = config.exam == ex,
                                onClick = { onConfigChange { it.copy(exam = ex) } },
                                label = { Text(ex) }
                            )
                        }
                    }
                    if (config.exam == "Custom") {
                        OutlinedTextField(
                            value = config.customExamName,
                            onValueChange = { v -> onConfigChange { it.copy(customExamName = v) } },
                            label = { Text("Custom Exam Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Academic Level", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.academicLevels.forEach { lvl ->
                            FilterChip(
                                selected = config.academicLevel == lvl,
                                onClick = { onConfigChange { it.copy(academicLevel = lvl) } },
                                label = { Text(lvl) }
                            )
                        }
                    }

                    Text("Subject", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.subjects.forEach { sub ->
                            FilterChip(
                                selected = config.subject == sub,
                                onClick = { onConfigChange { it.copy(subject = sub) } },
                                label = { Text(sub) }
                            )
                        }
                    }

                    Text("Paper Type", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.paperTypes.forEach { pt ->
                            FilterChip(
                                selected = config.paperType == pt,
                                onClick = { onConfigChange { it.copy(paperType = pt) } },
                                label = { Text(pt) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = config.examYear.toString(),
                            onValueChange = { v ->
                                val parsed = v.filter { it.isDigit() }.take(4).toIntOrNull() ?: config.examYear
                                onConfigChange { it.copy(examYear = parsed) }
                            },
                            label = { Text("Exam Year") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = config.pageRange,
                            onValueChange = { v -> onConfigChange { it.copy(pageRange = v) } },
                            label = { Text("Pages (e.g. 1-5)") },
                            placeholder = { Text("All pages") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    OutlinedTextField(
                        value = config.paperTitle,
                        onValueChange = { v -> onConfigChange { it.copy(paperTitle = v) } },
                        label = { Text("Paper Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = config.chapter,
                            onValueChange = { v -> onConfigChange { it.copy(chapter = v) } },
                            label = { Text("Chapter (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = config.topic,
                            onValueChange = { v -> onConfigChange { it.copy(topic = v) } },
                            label = { Text("Topic (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Language", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.languages.forEach { lang ->
                            FilterChip(
                                selected = config.language == lang,
                                onClick = { onConfigChange { it.copy(language = lang) } },
                                label = { Text(lang) }
                            )
                        }
                    }

                    Text("Difficulty", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfImportCatalog.difficulties.forEach { diff ->
                            FilterChip(
                                selected = config.difficulty == diff,
                                onClick = { onConfigChange { it.copy(difficulty = diff) } },
                                label = { Text(diff) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = config.marksPerQuestion.toString(),
                            onValueChange = { v ->
                                v.toDoubleOrNull()?.let { m -> onConfigChange { it.copy(marksPerQuestion = m.coerceAtLeast(0.0)) } }
                            },
                            label = { Text("Marks / Q") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = config.negativeMarking.toString(),
                            onValueChange = { v ->
                                v.toDoubleOrNull()?.let { m -> onConfigChange { it.copy(negativeMarking = m.coerceAtLeast(0.0)) } }
                            },
                            label = { Text("Negative Marks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (config.mode == PdfImportMode.GENERATE_NEW) {
                        OutlinedTextField(
                            value = config.generateQuestionCount.toString(),
                            onValueChange = { v ->
                                val n = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 20) ?: config.generateQuestionCount
                                onConfigChange { it.copy(generateQuestionCount = n) }
                            },
                            label = { Text("Questions to Generate (per page batch)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (config.mode == PdfImportMode.IMPORT_MOCK_TEST) {
                        OutlinedTextField(
                            value = config.mockDurationMinutes.toString(),
                            onValueChange = { v ->
                                val m = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(5, 360) ?: config.mockDurationMinutes
                                onConfigChange { it.copy(mockDurationMinutes = m) }
                            },
                            label = { Text("Mock Test Duration (minutes)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Premium Access Tier", style = MaterialTheme.typography.bodyMedium, color = TextPrimaryDark)
                            Text("Restrict published questions/tests to Pro students", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }
                        Switch(
                            checked = config.premiumAccess,
                            onCheckedChange = { checked -> onConfigChange { it.copy(premiumAccess = checked) } }
                        )
                    }
                }
            }
        }

        // 9 Extraction Checkboxes
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Extraction & AI Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                    Spacer(Modifier.height(4.dp))
                    ConfigCheckbox("Auto-detect chapters & topics", config.autoDetectChapters) { v -> onConfigChange { it.copy(autoDetectChapters = v) } }
                    ConfigCheckbox("Extract answer options (MCQ)", config.extractAnswerOptions) { v -> onConfigChange { it.copy(extractAnswerOptions = v) } }
                    ConfigCheckbox("Flag & locate diagram regions", config.extractDiagrams) { v -> onConfigChange { it.copy(extractDiagrams = v) } }
                    ConfigCheckbox("Extract embedded answer key", config.extractAnswerKey) { v -> onConfigChange { it.copy(extractAnswerKey = v) } }
                    ConfigCheckbox("Suggest missing answers (marked AI Suggested)", config.generateMissingSolutions) { v -> onConfigChange { it.copy(generateMissingSolutions = v) } }
                    ConfigCheckbox("Generate detailed explanations", config.generateDetailedExplanations) { v -> onConfigChange { it.copy(generateDetailedExplanations = v) } }
                    ConfigCheckbox("Detect duplicate questions in bank", config.detectDuplicates) { v -> onConfigChange { it.copy(detectDuplicates = v) } }
                    ConfigCheckbox("Preserve original question numbering", config.preserveOriginalNumbering) { v -> onConfigChange { it.copy(preserveOriginalNumbering = v) } }
                    ConfigCheckbox("Preserve section info & paper codes", config.preserveSectionInfo) { v -> onConfigChange { it.copy(preserveSectionInfo = v) } }
                }
            }
        }

        // Primary CTA
        item {
            Button(
                onClick = onStartProcessing,
                enabled = questionPdf != null && !progress.isRunning && !validatingFile,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("pdf_start_processing_btn")
            ) {
                if (progress.isRunning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Processing Pages...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analyze & Extract with Gemini AI", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PdfUploadDropCard(
    title: String,
    subtitle: String,
    accent: Color,
    meta: PdfDocumentMeta?,
    previewBitmap: Bitmap?,
    error: String?,
    isValidating: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    testTag: String,
    isAnswerKey: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .testTag(testTag),
        color = ElevatedSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, if (error != null) ErrorRed else accent.copy(alpha = 0.65f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isValidating) { onPick() }
                .padding(18.dp)
        ) {
            // Dashed inner border visual cue
            androidx.compose.foundation.Canvas(
                modifier = Modifier.matchParentSize()
            ) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.35f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (meta == null) {
                    Icon(
                        imageVector = if (isAnswerKey) Icons.Rounded.Key else Icons.Rounded.UploadFile,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                    if (isValidating) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = accent, strokeWidth = 2.dp)
                    } else {
                        OutlinedButton(
                            onClick = onPick,
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isAnswerKey) "Select Answer Key PDF" else "Browse PDF File", color = accent)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "First page preview of ${meta.fileName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 58.dp, height = 78.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = CorrectEmerald, modifier = Modifier.size(40.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(meta.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark, fontWeight = FontWeight.Bold)
                            Text(
                                "${PdfImportLogic.formatFileSize(meta.sizeBytes)} · ${meta.pageCount} page(s) · Valid PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = CorrectEmerald
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPick, border = BorderStroke(1.dp, accent)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Replace", color = accent)
                                }
                                IconButton(onClick = onRemove) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove file", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
                if (!error.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                        Text(error, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = PrimaryViolet)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimaryDark)
    }
}

@Composable
private fun LiveProgressCard(
    progress: PdfLiveProgressState,
    onCancel: () -> Unit,
    onOpenReview: () -> Unit
) {
    val ratio = if (progress.totalPages > 0) {
        (progress.pagesProcessed.toFloat() / progress.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    AdminCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Processing Status", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark, fontWeight = FontWeight.Bold)
                AdminStatusBadge(
                    label = when {
                        progress.isRunning -> "RUNNING"
                        progress.isCancelled -> "CANCELLED"
                        progress.failedPages.isNotEmpty() -> "PARTIAL"
                        else -> "READY"
                    },
                    color = when {
                        progress.isRunning -> SecondaryCyan
                        progress.isCancelled -> WarningAmber
                        progress.failedPages.isNotEmpty() -> ErrorRed
                        else -> CorrectEmerald
                    }
                )
            }
            Text(progress.stage, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryDark)
            LinearProgressIndicator(
                progress = { ratio },
                color = PrimaryViolet,
                trackColor = BorderColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Pages: ${progress.pagesProcessed}/${progress.totalPages}", style = MaterialTheme.typography.labelMedium, color = TextPrimaryDark)
                Text("Extracted: ${progress.questionsExtracted}", style = MaterialTheme.typography.labelMedium, color = CorrectEmerald)
                Text("Review: ${progress.questionsNeedingReview}", style = MaterialTheme.typography.labelMedium, color = WarningAmber)
                if (progress.failedPages.isNotEmpty()) {
                    Text("Failed: ${progress.failedPages.joinToString(",")}", style = MaterialTheme.typography.labelMedium, color = ErrorRed)
                }
            }
            if (progress.errorMessages.isNotEmpty()) {
                Text(
                    progress.errorMessages.takeLast(3).joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (progress.isRunning) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, ErrorRed),
                        modifier = Modifier.testTag("pdf_cancel_processing_btn")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel", color = ErrorRed)
                    }
                }
                if (progress.importId.isNotBlank() && progress.questionsExtracted > 0) {
                    Button(
                        onClick = onOpenReview,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                        modifier = Modifier.testTag("pdf_open_partial_review_btn")
                    ) {
                        Text(if (progress.isRunning) "View Partial Results" else "Open Review Workspace")
                    }
                }
            }
        }
    }
}
