package com.example.ui.admin.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PdfDocumentProcessor
import com.example.model.ExtractedQuestionRecord
import com.example.model.PdfAnswerSource
import com.example.model.PdfDuplicateStatus
import com.example.model.PdfImportJobRecord
import com.example.model.PdfImportLogic
import com.example.model.PdfPublishTarget
import com.example.model.PdfQuestionType
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminEmptyState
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
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPdfReviewScreen(
    importJob: PdfImportJobRecord?,
    questions: List<ExtractedQuestionRecord>,
    selectedIds: Set<String>,
    isWorking: Boolean,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: (List<String>) -> Unit,
    onClearSelection: () -> Unit,
    onSaveQuestion: (ExtractedQuestionRecord) -> Unit,
    onApprove: (ExtractedQuestionRecord) -> Unit,
    onReject: (ExtractedQuestionRecord) -> Unit,
    onDelete: (String) -> Unit,
    onRegenerateExplanation: (ExtractedQuestionRecord, (String, String) -> Unit) -> Unit,
    onSuggestAnswer: (ExtractedQuestionRecord, (Int?, String, String) -> Unit) -> Unit,
    onCropDiagram: (ExtractedQuestionRecord, String, Int, Float, Float, Float, Float, (String) -> Unit) -> Unit,
    onReplaceDiagram: (ExtractedQuestionRecord, Uri, (String) -> Unit) -> Unit,
    onBulkUpdate: (List<ExtractedQuestionRecord>, String?, String?, String?, String?, Boolean?, String?, Double?) -> Unit,
    onPublishSelected: (List<ExtractedQuestionRecord>, PdfPublishTarget, String, Int, String) -> Unit
) {
    var activeIndex by remember(questions.size) { mutableIntStateOf(0) }
    var filterMode by remember { mutableStateOf("ALL") }
    var mobileTab by remember { mutableIntStateOf(0) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }

    var viewerPage by remember { mutableIntStateOf(1) }
    var viewerZoom by remember { mutableFloatStateOf(1f) }
    var renderedPage by remember { mutableStateOf<Bitmap?>(null) }
    var totalPdfPages by remember { mutableIntStateOf(importJob?.totalPages ?: 0) }

    val localPdfPath = importJob?.localPdfPath.orEmpty()

    LaunchedEffect(localPdfPath) {
        if (localPdfPath.isNotBlank()) {
            val cnt = PdfDocumentProcessor.getPageCount(localPdfPath)
            if (cnt > 0) totalPdfPages = cnt
        }
    }

    LaunchedEffect(localPdfPath, viewerPage) {
        if (localPdfPath.isBlank() || importJob?.sourceRemovedFlag == true) {
            renderedPage?.recycle()
            renderedPage = null
            return@LaunchedEffect
        }
        PdfDocumentProcessor.renderPageBitmap(localPdfPath, viewerPage, maxWidthPx = 1280)
            .onSuccess { bmp ->
                renderedPage?.recycle()
                renderedPage = bmp
            }
    }

    val totalCount = questions.size
    val approvedCount = questions.count { it.reviewStatus == "approved" }
    val rejectedCount = questions.count { it.reviewStatus == "rejected" }
    val missingAnsCount = questions.count { it.answerSource == PdfAnswerSource.MISSING.code }
    val dupCount = questions.count { it.duplicateStatus != PdfDuplicateStatus.UNIQUE.code }
    val needsReviewCount = questions.count {
        it.reviewStatus == "pending" && (it.uncertainFlag || it.diagramRequired ||
            it.answerSource in listOf(PdfAnswerSource.MISSING.code, PdfAnswerSource.CONFLICTING.code, PdfAnswerSource.AI_SUGGESTED.code))
    }

    val filtered = remember(questions, filterMode) {
        when (filterMode) {
            "APPROVED" -> questions.filter { it.reviewStatus == "approved" }
            "REVIEW" -> questions.filter {
                it.uncertainFlag || it.diagramRequired ||
                    it.answerSource in listOf(PdfAnswerSource.MISSING.code, PdfAnswerSource.CONFLICTING.code, PdfAnswerSource.AI_SUGGESTED.code)
            }
            "MISSING" -> questions.filter { it.answerSource == PdfAnswerSource.MISSING.code }
            "DUP" -> questions.filter { it.duplicateStatus != PdfDuplicateStatus.UNIQUE.code }
            "REJECTED" -> questions.filter { it.reviewStatus == "rejected" }
            else -> questions
        }
    }

    val safeIndex = activeIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
    val activeQuestion = filtered.getOrNull(safeIndex)

    // Jump PDF viewer to active question's source page when switching questions
    LaunchedEffect(activeQuestion?.id) {
        val srcPage = activeQuestion?.sourcePages?.firstOrNull()
        if (srcPage != null && srcPage >= 1 && (totalPdfPages == 0 || srcPage <= totalPdfPages)) {
            viewerPage = srcPage
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && activeQuestion != null) {
                    when {
                        event.isCtrlPressed && event.key == Key.DirectionRight -> {
                            if (safeIndex < filtered.lastIndex) activeIndex = safeIndex + 1
                            true
                        }
                        event.isCtrlPressed && event.key == Key.DirectionLeft -> {
                            if (safeIndex > 0) activeIndex = safeIndex - 1
                            true
                        }
                        event.isCtrlPressed && event.key == Key.S -> {
                            onSaveQuestion(activeQuestion)
                            true
                        }
                        event.isCtrlPressed && event.key == Key.Enter -> {
                            onApprove(activeQuestion)
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        if (isWorking) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeonPurple)
        }

        // Top Bar & 6 KPI Summary Cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, BorderColor)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Back")
                }
                Text(
                    importJob?.paperTitle?.ifBlank { importJob.fileName } ?: "Review Import",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryDark,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                )
                Button(
                    onClick = { showPublishDialog = true },
                    enabled = questions.any { it.reviewStatus == "approved" },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                    modifier = Modifier.testTag("pdf_open_publish_modal_btn")
                ) {
                    Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Publish")
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReviewKpiChip("Extracted", totalCount, SecondaryCyan, filterMode == "ALL") { filterMode = "ALL"; activeIndex = 0 }
                ReviewKpiChip("Approved", approvedCount, CorrectEmerald, filterMode == "APPROVED") { filterMode = "APPROVED"; activeIndex = 0 }
                ReviewKpiChip("Needs Review", needsReviewCount, WarningAmber, filterMode == "REVIEW") { filterMode = "REVIEW"; activeIndex = 0 }
                ReviewKpiChip("Missing Ans", missingAnsCount, ErrorRed, filterMode == "MISSING") { filterMode = "MISSING"; activeIndex = 0 }
                ReviewKpiChip("Duplicates", dupCount, NeonPurple, filterMode == "DUP") { filterMode = "DUP"; activeIndex = 0 }
                ReviewKpiChip("Rejected", rejectedCount, TextSecondaryDark, filterMode == "REJECTED") { filterMode = "REJECTED"; activeIndex = 0 }
            }

            // Bulk Action Bar
            if (filtered.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (selectedIds.size == filtered.size) onClearSelection()
                            else onSelectAll(filtered.map { it.id })
                        }
                    ) {
                        Text(if (selectedIds.size == filtered.size) "Clear (${selectedIds.size})" else "Select All (${filtered.size})")
                    }
                    if (selectedIds.isNotEmpty()) {
                        OutlinedButton(onClick = { showBulkDialog = true }, border = BorderStroke(1.dp, SecondaryCyan)) {
                            Text("Bulk Edit (${selectedIds.size})", color = SecondaryCyan)
                        }
                        Button(
                            onClick = {
                                val targets = questions.filter { it.id in selectedIds }
                                onBulkUpdate(targets, null, null, null, "approved", null, null, null)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CorrectEmerald)
                        ) {
                            Text("Approve Selected")
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                AdminEmptyState(
                    title = "No extracted questions match this filter",
                    description = "Try switching back to Extracted or upload another question paper PDF.",
                    icon = Icons.Rounded.PictureAsPdf
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 840.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Source PDF Viewer
                        Surface(
                            modifier = Modifier.weight(0.45f).fillMaxHeight(),
                            color = ElevatedSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            PdfViewerPane(
                                renderedBitmap = renderedPage,
                                sourceRemoved = importJob?.sourceRemovedFlag == true,
                                page = viewerPage,
                                totalPages = totalPdfPages,
                                zoom = viewerZoom,
                                onPageChange = { viewerPage = it },
                                onZoomChange = { viewerZoom = it },
                                onOpenCrop = { showCropDialog = true }
                            )
                        }
                        // Right: Editable Question Panel + Navigator
                        Column(modifier = Modifier.weight(0.55f).fillMaxHeight()) {
                            QuestionStripNavigator(
                                items = filtered,
                                activeIndex = safeIndex,
                                selectedIds = selectedIds,
                                onSelectIndex = { activeIndex = it },
                                onToggleSelect = onToggleSelect
                            )
                            Spacer(Modifier.height(6.dp))
                            activeQuestion?.let { q ->
                                QuestionEditorPane(
                                    question = q,
                                    index = safeIndex,
                                    total = filtered.size,
                                    onPrev = { if (safeIndex > 0) activeIndex = safeIndex - 1 },
                                    onNext = { if (safeIndex < filtered.lastIndex) activeIndex = safeIndex + 1 },
                                    onSave = onSaveQuestion,
                                    onApprove = onApprove,
                                    onReject = onReject,
                                    onDelete = { onDelete(q.id) },
                                    onRegenerateExplanation = onRegenerateExplanation,
                                    onSuggestAnswer = onSuggestAnswer,
                                    onOpenCrop = { showCropDialog = true },
                                    onReplaceDiagram = onReplaceDiagram
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TabRow(selectedTabIndex = mobileTab, containerColor = ElevatedSurface) {
                            Tab(selected = mobileTab == 0, onClick = { mobileTab = 0 }, text = { Text("Question Editor") })
                            Tab(selected = mobileTab == 1, onClick = { mobileTab = 1 }, text = { Text("Source PDF (p$viewerPage)") })
                        }
                        if (mobileTab == 0) {
                            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
                                QuestionStripNavigator(
                                    items = filtered,
                                    activeIndex = safeIndex,
                                    selectedIds = selectedIds,
                                    onSelectIndex = { activeIndex = it },
                                    onToggleSelect = onToggleSelect
                                )
                                Spacer(Modifier.height(6.dp))
                                activeQuestion?.let { q ->
                                    QuestionEditorPane(
                                        question = q,
                                        index = safeIndex,
                                        total = filtered.size,
                                        onPrev = { if (safeIndex > 0) activeIndex = safeIndex - 1 },
                                        onNext = { if (safeIndex < filtered.lastIndex) activeIndex = safeIndex + 1 },
                                        onSave = onSaveQuestion,
                                        onApprove = onApprove,
                                        onReject = onReject,
                                        onDelete = { onDelete(q.id) },
                                        onRegenerateExplanation = onRegenerateExplanation,
                                        onSuggestAnswer = onSuggestAnswer,
                                        onOpenCrop = { showCropDialog = true },
                                        onReplaceDiagram = onReplaceDiagram
                                    )
                                }
                            }
                        } else {
                            PdfViewerPane(
                                renderedBitmap = renderedPage,
                                sourceRemoved = importJob?.sourceRemovedFlag == true,
                                page = viewerPage,
                                totalPages = totalPdfPages,
                                zoom = viewerZoom,
                                onPageChange = { viewerPage = it },
                                onZoomChange = { viewerZoom = it },
                                onOpenCrop = { showCropDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBulkDialog) {
        BulkEditDialog(
            count = selectedIds.size,
            onDismiss = { showBulkDialog = false },
            onApply = { sub, chap, diff, rev, prem, ex, mrks ->
                val targets = questions.filter { it.id in selectedIds }
                onBulkUpdate(targets, sub, chap, diff, rev, prem, ex, mrks)
                showBulkDialog = false
            }
        )
    }

    if (showPublishDialog) {
        val approvedCandidates = questions.filter { it.reviewStatus == "approved" }
        val pool = if (selectedIds.isNotEmpty()) {
            questions.filter { it.id in selectedIds }
        } else {
            approvedCandidates
        }
        PublishOptionsDialog(
            candidates = pool,
            defaultTitle = "${importJob?.exam ?: "KCET"} ${importJob?.examYear ?: 2025} Mock Test",
            onDismiss = { showPublishDialog = false },
            onPublish = { target, mockTitle, duration, instr ->
                onPublishSelected(pool, target, mockTitle, duration, instr)
                showPublishDialog = false
            }
        )
    }

    if (showCropDialog && activeQuestion != null && renderedPage != null && localPdfPath.isNotBlank()) {
        DiagramCropDialog(
            pageBitmap = renderedPage!!,
            pageNumber = viewerPage,
            onDismiss = { showCropDialog = false },
            onSaveCrop = { l, t, r, b ->
                onCropDiagram(activeQuestion, localPdfPath, viewerPage, l, t, r, b) {
                    showCropDialog = false
                }
            }
        )
    }
}

@Composable
private fun ReviewKpiChip(
    label: String,
    count: Int,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, if (selected) color else BorderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = if (selected) color.copy(alpha = 0.2f) else ElevatedSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
        }
    }
}

@Composable
private fun QuestionStripNavigator(
    items: List<ExtractedQuestionRecord>,
    activeIndex: Int,
    selectedIds: Set<String>,
    onSelectIndex: (Int) -> Unit,
    onToggleSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, q ->
            val isSelected = idx == activeIndex
            val badgeColor = when {
                q.reviewStatus == "approved" -> CorrectEmerald
                q.reviewStatus == "rejected" -> ErrorRed
                q.uncertainFlag || q.answerSource == PdfAnswerSource.CONFLICTING.code -> WarningAmber
                else -> PrimaryViolet
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) NeonPurple else badgeColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectIndex(idx) },
                color = if (isSelected) badgeColor.copy(alpha = 0.22f) else ElevatedSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = q.id in selectedIds,
                        onCheckedChange = { onToggleSelect(q.id) },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Q${q.questionNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimaryDark,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfViewerPane(
    renderedBitmap: Bitmap?,
    sourceRemoved: Boolean,
    page: Int,
    totalPages: Int,
    zoom: Float,
    onPageChange: (Int) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOpenCrop: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (page > 1) onPageChange(page - 1) }, enabled = page > 1) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                }
                Text("Page $page / ${totalPages.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark)
                IconButton(onClick = { if (page < totalPages) onPageChange(page + 1) }, enabled = page < totalPages) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onZoomChange((zoom - 0.25f).coerceAtLeast(0.75f)) }) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                }
                IconButton(onClick = { onZoomChange((zoom + 0.25f).coerceAtMost(2.5f)) }) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                }
                OutlinedButton(
                    onClick = onOpenCrop,
                    enabled = renderedBitmap != null,
                    border = BorderStroke(1.dp, SecondaryCyan),
                    modifier = Modifier.testTag("pdf_crop_diagram_btn")
                ) {
                    Icon(Icons.Rounded.Crop, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Crop", color = SecondaryCyan)
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0E1117))
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                sourceRemoved -> Text(
                    "Temporary source PDF was removed.",
                    color = TextSecondaryDark,
                    modifier = Modifier.padding(24.dp)
                )
                renderedBitmap != null -> {
                    val baseWidth = 360.dp * zoom
                    Image(
                        bitmap = renderedBitmap.asImageBitmap(),
                        contentDescription = "PDF Page $page",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.width(baseWidth).padding(6.dp)
                    )
                }
                else -> CircularProgressIndicator(color = NeonPurple, modifier = Modifier.padding(32.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionEditorPane(
    question: ExtractedQuestionRecord,
    index: Int,
    total: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSave: (ExtractedQuestionRecord) -> Unit,
    onApprove: (ExtractedQuestionRecord) -> Unit,
    onReject: (ExtractedQuestionRecord) -> Unit,
    onDelete: () -> Unit,
    onRegenerateExplanation: (ExtractedQuestionRecord, (String, String) -> Unit) -> Unit,
    onSuggestAnswer: (ExtractedQuestionRecord, (Int?, String, String) -> Unit) -> Unit,
    onOpenCrop: () -> Unit,
    onReplaceDiagram: (ExtractedQuestionRecord, Uri, (String) -> Unit) -> Unit
) {
    var stem by remember(question.id, question.questionText) { mutableStateOf(question.questionText) }
    var options by remember(question.id, question.options) {
        mutableStateOf(
            if (question.options.size >= 4) question.options
            else question.options + List(4 - question.options.size) { "" }
        )
    }
    var answerIdx by remember(question.id, question.correctAnswerIndex) { mutableStateOf(question.correctAnswerIndex) }
    var answerText by remember(question.id, question.correctAnswerText) { mutableStateOf(question.correctAnswerText) }
    var answerSource by remember(question.id, question.answerSource) { mutableStateOf(question.answerSource) }
    var exam by remember(question.id, question.exam) { mutableStateOf(question.exam) }
    var section by remember(question.id, question.section) { mutableStateOf(question.section) }
    var marksText by remember(question.id, question.marks) { mutableStateOf(question.marks.toString()) }
    var negMarksText by remember(question.id, question.negativeMarks) { mutableStateOf(question.negativeMarks.toString()) }
    var subject by remember(question.id, question.subject) { mutableStateOf(question.subject) }
    var chapter by remember(question.id, question.chapter) { mutableStateOf(question.chapter) }
    var topic by remember(question.id, question.topic) { mutableStateOf(question.topic) }
    var difficulty by remember(question.id, question.difficulty) { mutableStateOf(question.difficulty) }
    var explanation by remember(question.id, question.explanation) { mutableStateOf(question.explanation) }
    var formula by remember(question.id, question.formula) { mutableStateOf(question.formula) }
    var previewMode by remember { mutableStateOf(false) }

    val diagramPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onReplaceDiagram(question, uri) { /* Firestore listener updates preview */ }
        }
    }

    val qType = PdfQuestionType.fromCode(question.questionType)
    val srcBadge = PdfAnswerSource.fromCode(answerSource)
    val srcColor = when (srcBadge) {
        PdfAnswerSource.EXTRACTED -> CorrectEmerald
        PdfAnswerSource.MANUAL_VERIFIED -> SecondaryCyan
        PdfAnswerSource.AI_SUGGESTED -> WarningAmber
        PdfAnswerSource.CONFLICTING, PdfAnswerSource.MISSING -> ErrorRed
    }

    val diagramBitmap = remember(question.diagramLocalPath) {
        if (question.diagramLocalPath.isNotBlank() && File(question.diagramLocalPath).exists()) {
            BitmapFactory.decodeFile(question.diagramLocalPath)
        } else null
    }

    fun buildEdited(): ExtractedQuestionRecord = question.copy(
        exam = exam.trim().ifBlank { question.exam },
        section = section.trim().ifBlank { question.section },
        marks = marksText.toDoubleOrNull()?.takeIf { it > 0 } ?: question.marks,
        negativeMarks = negMarksText.toDoubleOrNull()?.takeIf { it >= 0 } ?: question.negativeMarks,
        questionText = stem.trim(),
        options = if (qType.requiresOptions) options.map { it.trim() } else emptyList(),
        correctAnswerIndex = if (qType.requiresOptions) answerIdx else null,
        correctAnswerText = if (qType.requiresOptions) "" else answerText.trim(),
        answerSource = answerSource,
        subject = subject.trim(),
        chapter = chapter.trim(),
        topic = topic.trim(),
        difficulty = difficulty,
        explanation = explanation.trim(),
        formula = formula.trim()
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Q${question.questionNumber} · Sec ${question.section} (${index + 1}/$total)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminStatusBadge("Ans: ${srcBadge.label}", srcColor)
                        AdminStatusBadge(question.reviewStatus.uppercase(), if (question.reviewStatus == "approved") CorrectEmerald else WarningAmber)
                    }
                }

                if (question.duplicateStatus != PdfDuplicateStatus.UNIQUE.code) {
                    Surface(
                        color = NeonPurple.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                                Text(
                                    "${question.duplicateStatus.replace('_', ' ')} detected (match: ${question.duplicateMatchId.ifBlank { "existing" }}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonPurple
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onReject(buildEdited().copy(reviewStatus = "rejected")) },
                                    border = BorderStroke(1.dp, ErrorRed)
                                ) { Text("Skip Duplicate", color = ErrorRed) }
                                OutlinedButton(
                                    onClick = { onSave(buildEdited().copy(duplicateStatus = PdfDuplicateStatus.UNIQUE.code)) },
                                    border = BorderStroke(1.dp, CorrectEmerald)
                                ) { Text("Keep Both", color = CorrectEmerald) }
                                if (question.duplicateMatchId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            onSave(
                                                buildEdited().copy(
                                                    publishedQuestionId = question.duplicateMatchId,
                                                    duplicateStatus = PdfDuplicateStatus.UNIQUE.code,
                                                    reviewStatus = "approved"
                                                )
                                            )
                                        },
                                        border = BorderStroke(1.dp, SecondaryCyan)
                                    ) { Text("Link Existing", color = SecondaryCyan) }
                                }
                            }
                        }
                    }
                }
                if (question.uncertainFlag || question.uncertaintyNote.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                        Text(
                            question.uncertaintyNote.ifBlank { "Flagged for careful manual review." },
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { previewMode = !previewMode }, border = BorderStroke(1.dp, SecondaryCyan)) {
                        Icon(if (previewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (previewMode) "Edit" else "Student Preview", color = SecondaryCyan)
                    }
                    OutlinedButton(onClick = onPrev, enabled = index > 0) { Text("Prev") }
                    OutlinedButton(onClick = onNext, enabled = index < total - 1) { Text("Next") }
                }

                if (previewMode) {
                    Surface(
                        color = BgMain,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PrimaryViolet.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${subject} · ${chapter} · $difficulty", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            MathFormulaText(stem)
                            diagramBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Question diagram",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                            if (qType.requiresOptions) {
                                options.forEachIndexed { idx, opt ->
                                    if (opt.isNotBlank()) {
                                        val letter = listOf("A", "B", "C", "D").getOrElse(idx) { "${idx + 1}" }
                                        val isCorrect = answerIdx == idx
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCorrect) CorrectEmerald.copy(alpha = 0.16f) else ElevatedSurface,
                                            border = BorderStroke(1.dp, if (isCorrect) CorrectEmerald else BorderColor),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("$letter)", fontWeight = FontWeight.Bold, color = if (isCorrect) CorrectEmerald else TextSecondaryDark)
                                                MathFormulaText(opt)
                                            }
                                        }
                                    }
                                }
                            }
                            if (explanation.isNotBlank()) {
                                Text("Explanation:", style = MaterialTheme.typography.labelMedium, color = CorrectEmerald)
                                MathFormulaText(explanation)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = stem,
                        onValueChange = { stem = it },
                        label = { Text("Question Statement") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (diagramBitmap != null) {
                        Image(
                            bitmap = diagramBitmap.asImageBitmap(),
                            contentDescription = "Cropped diagram",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (diagramBitmap != null || question.diagramRequired) {
                            OutlinedButton(onClick = onOpenCrop, border = BorderStroke(1.dp, WarningAmber)) {
                                Icon(Icons.Rounded.Crop, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (diagramBitmap != null) "Re-crop from PDF"
                                    else "Crop Diagram (${question.diagramRegionHint.ifBlank { "select region" }})",
                                    color = WarningAmber
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                diagramPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, SecondaryCyan)
                        ) {
                            Text(if (diagramBitmap != null) "Replace Diagram" else "Upload Diagram", color = SecondaryCyan)
                        }
                    }

                    if (qType.requiresOptions) {
                        options.take(4).forEachIndexed { idx, opt ->
                            val letter = listOf("A", "B", "C", "D")[idx]
                            OutlinedTextField(
                                value = opt,
                                onValueChange = { newVal ->
                                    val copy = options.toMutableList()
                                    copy[idx] = newVal
                                    options = copy
                                },
                                label = { Text("Option $letter") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text("Correct Answer (selecting marks Verified):", style = MaterialTheme.typography.labelMedium, color = SecondaryCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                                FilterChip(
                                    selected = answerIdx == idx,
                                    onClick = {
                                        answerIdx = idx
                                        answerSource = PdfAnswerSource.MANUAL_VERIFIED.code
                                    },
                                    label = { Text("Option $letter") }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = {
                                answerText = it
                                if (it.isNotBlank()) answerSource = PdfAnswerSource.MANUAL_VERIFIED.code
                            },
                            label = { Text("Correct Answer / Key Value") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(exam, { exam = it }, label = { Text("Exam") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(section, { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        OutlinedTextField(marksText, { marksText = it }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        OutlinedTextField(negMarksText, { negMarksText = it }, label = { Text("Neg") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(formula, { formula = it }, label = { Text("Formula") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Easy", "Medium", "Hard").forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                        }
                    }
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("Explanation / Solution") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // AI Assist Actions
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onRegenerateExplanation(buildEdited()) { newExp, newFormula ->
                                explanation = newExp
                                if (newFormula.isNotBlank()) formula = newFormula
                            }
                        },
                        border = BorderStroke(1.dp, NeonPurple)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Regenerate Explanation", color = NeonPurple)
                    }
                    OutlinedButton(
                        onClick = {
                            onSuggestAnswer(buildEdited()) { idx, txt, exp ->
                                answerIdx = idx
                                if (idx == null) answerText = txt
                                answerSource = PdfAnswerSource.AI_SUGGESTED.code
                                if (explanation.isBlank()) explanation = exp
                            }
                        },
                        border = BorderStroke(1.dp, WarningAmber)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Suggest Answer (AI)", color = WarningAmber)
                    }
                }

                // Primary Review Decisions
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onSave(buildEdited()) }, border = BorderStroke(1.dp, SecondaryCyan)) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", color = SecondaryCyan)
                    }
                    Button(
                        onClick = { onApprove(buildEdited()) },
                        colors = ButtonDefaults.buttonColors(containerColor = CorrectEmerald),
                        modifier = Modifier.testTag("pdf_approve_question_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                    OutlinedButton(
                        onClick = { onReject(buildEdited()) },
                        border = BorderStroke(1.dp, ErrorRed)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", color = ErrorRed)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete extracted draft", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagramCropDialog(
    pageBitmap: Bitmap,
    pageNumber: Int,
    onDismiss: () -> Unit,
    onSaveCrop: (Float, Float, Float, Float) -> Unit
) {
    var left by remember { mutableFloatStateOf(0.1f) }
    var top by remember { mutableFloatStateOf(0.15f) }
    var right by remember { mutableFloatStateOf(0.9f) }
    var bottom by remember { mutableFloatStateOf(0.55f) }
    val aspect = pageBitmap.width.toFloat() / pageBitmap.height.coerceAtLeast(1).toFloat()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crop Diagram (Page $pageNumber)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect.coerceIn(0.6f, 1.5f))
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                ) {
                    Image(
                        bitmap = pageBitmap.asImageBitmap(),
                        contentDescription = "Crop preview",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val l = left.coerceIn(0f, 0.9f) * size.width
                        val t = top.coerceIn(0f, 0.9f) * size.height
                        val r = right.coerceIn(left + 0.05f, 1f) * size.width
                        val b = bottom.coerceIn(top + 0.05f, 1f) * size.height
                        drawRect(
                            color = Color.Cyan.copy(alpha = 0.2f),
                            topLeft = Offset(l, t),
                            size = Size(r - l, b - t)
                        )
                        drawRect(
                            color = Color.Cyan,
                            topLeft = Offset(l, t),
                            size = Size(r - l, b - t),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
                Text("Left (${(left * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(value = left, onValueChange = { left = it.coerceAtMost(right - 0.1f) })
                Text("Top (${(top * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(value = top, onValueChange = { top = it.coerceAtMost(bottom - 0.1f) })
                Text("Right (${(right * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(value = right, onValueChange = { right = it.coerceAtLeast(left + 0.1f) })
                Text("Bottom (${(bottom * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                Slider(value = bottom, onValueChange = { bottom = it.coerceAtLeast(top + 0.1f) })
            }
        },
        confirmButton = {
            Button(onClick = { onSaveCrop(left, top, right, bottom) }) { Text("Save Crop") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkEditDialog(
    count: Int,
    onDismiss: () -> Unit,
    onApply: (String?, String?, String?, String?, Boolean?, String?, Double?) -> Unit
) {
    var exam by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var marksText by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf<String?>(null) }
    var review by remember { mutableStateOf<String?>(null) }
    var premium by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulk Edit ($count selected)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(exam, { exam = it }, label = { Text("Assign Exam (optional)") }, singleLine = true)
                OutlinedTextField(subject, { subject = it }, label = { Text("Assign Subject (optional)") }, singleLine = true)
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Assign Chapter (optional)") }, singleLine = true)
                OutlinedTextField(marksText, { marksText = it }, label = { Text("Set Marks (optional)") }, singleLine = true)
                Text("Difficulty", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = if (difficulty == d) null else d }, label = { Text(d) })
                    }
                }
                Text("Review Status", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("approved", "pending", "rejected").forEach { r ->
                        FilterChip(selected = review == r, onClick = { review = if (review == r) null else r }, label = { Text(r) })
                    }
                }
                Text("Access Tier", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = premium == false, onClick = { premium = false }, label = { Text("Free") })
                    FilterChip(selected = premium == true, onClick = { premium = true }, label = { Text("Premium") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        subject.ifBlank { null },
                        chapter.ifBlank { null },
                        difficulty,
                        review,
                        premium,
                        exam.ifBlank { null },
                        marksText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    )
                }
            ) {
                Text("Apply")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PublishOptionsDialog(
    candidates: List<ExtractedQuestionRecord>,
    defaultTitle: String,
    onDismiss: () -> Unit,
    onPublish: (PdfPublishTarget, String, Int, String) -> Unit
) {
    var target by remember { mutableStateOf(PdfPublishTarget.CHAPTER_PRACTICE) }
    var mockTitle by remember { mutableStateOf(defaultTitle) }
    var duration by remember { mutableStateOf("60") }
    var instructions by remember { mutableStateOf("Attempt all questions carefully.") }

    val blocking = remember(candidates) {
        candidates.mapNotNull { q ->
            val v = PdfImportLogic.validateForPublish(q)
            if (!v.isValid) "Q${q.questionNumber}: ${v.blockingReasons.first()}" else null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Approved Questions (${candidates.size})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (candidates.isEmpty()) {
                    Text("Approve at least one question before publishing.", color = WarningAmber)
                } else if (blocking.isNotEmpty()) {
                    Text(
                        "Cannot publish yet (${blocking.size} issue(s)):\n${blocking.take(5).joinToString("\n")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }
                PdfPublishTarget.entries.forEach { opt ->
                    val selected = target == opt
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, if (selected) NeonPurple else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { target = opt },
                        color = if (selected) NeonPurple.copy(alpha = 0.16f) else ElevatedSurface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(opt.label, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark, fontWeight = FontWeight.SemiBold)
                            Text(opt.description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }
                    }
                }
                if (target == PdfPublishTarget.MOCK_TEST) {
                    OutlinedTextField(mockTitle, { mockTitle = it }, label = { Text("Mock Test Title") }, singleLine = true)
                    OutlinedTextField(duration, { duration = it.filter { c -> c.isDigit() } }, label = { Text("Duration (mins)") }, singleLine = true)
                    OutlinedTextField(instructions, { instructions = it }, label = { Text("Instructions") }, minLines = 2)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = candidates.isNotEmpty() && blocking.isEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet),
                onClick = { onPublish(target, mockTitle, duration.toIntOrNull() ?: 60, instructions) }
            ) {
                Text("Confirm Publish")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
