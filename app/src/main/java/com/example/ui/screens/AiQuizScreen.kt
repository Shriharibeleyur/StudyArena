package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeneratedQuizPayload
import com.example.model.AiQuiz
import com.example.model.QuizQuestion
import com.example.model.quizQuestionFromMap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.components.GradientButton
import com.example.ui.components.NeonAiOrb
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.StudyArenaViewModel

@Composable
fun AiQuizGeneratorScreen(
    genStatus: String?,
    aiError: String?,
    savedQuizzes: List<AiQuiz>,
    onDismissError: () -> Unit,
    onGenerate: (
        pdfBytes: ByteArray?,
        fileName: String,
        notesText: String,
        subject: String,
        chapter: String,
        targetExam: String,
        questionCount: Int,
        difficulty: String,
        language: String,
        timePerQ: Int,
        pageRange: String
    ) -> Unit,
    onStartSavedQuiz: (AiQuiz) -> Unit,
    onChallengeSavedQuiz: (AiQuiz) -> Unit,
    onDeleteSavedQuiz: (String) -> Unit
) {
    val context = LocalContext.current
    val extra = StudyArenaColors.current

    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var fileName by remember { mutableStateOf("") }
    var fileSizeLabel by remember { mutableStateOf("") }
    var fileError by remember { mutableStateOf<String?>(null) }
    var notesText by remember { mutableStateOf("") }

    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("") }
    var pageRange by remember { mutableStateOf("") }
    var questionCount by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf("Medium") }
    var language by remember { mutableStateOf("English") }
    var timePerQ by remember { mutableIntStateOf(60) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        fileError = null
        try {
            var resolvedName = "study_notes.pdf"
            var resolvedSize = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) resolvedName = cursor.getString(nameIdx) ?: resolvedName
                    if (sizeIdx >= 0) resolvedSize = cursor.getLong(sizeIdx)
                }
            }
            if (resolvedSize > 10L * 1024L * 1024L) {
                fileError = "This PDF exceeds the 10 MB limit. Choose a smaller file or specify fewer pages."
                return@rememberLauncherForActivityResult
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null || bytes.isEmpty()) {
                fileError = "Could not read the selected PDF."
                return@rememberLauncherForActivityResult
            }
            if (bytes.size > 10 * 1024 * 1024) {
                fileError = "PDF exceeds 10 MB limit."
                return@rememberLauncherForActivityResult
            }
            pdfBytes = bytes
            fileName = resolvedName
            val kb = bytes.size / 1024
            fileSizeLabel = if (kb >= 1024) "%.1f MB".format(kb / 1024f) else "$kb KB"
        } catch (e: Exception) {
            fileError = "Failed to load PDF: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("AI Quiz Generator", style = MaterialTheme.typography.displayMedium)
                Text(
                    "Turn PDFs or lecture notes into KCET MCQs using Gemini",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_quiz_banner),
                    contentDescription = "AI PDF Quiz generation illustration",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xE0080A18), Color(0x55241047))))
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text("Powered by Gemini", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Private generation · Source page references · Structured MCQs", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                    }
                }
            }
        }

        // PDF Upload Area (dashed violet border in NEON ARENA style)
        item {
            val dashColor = if (pdfBytes != null) SuccessGreen else NeonPurple.copy(alpha = 0.72f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(extra.cardBg)
                    .drawBehind {
                        drawRoundRect(
                            color = dashColor,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            ),
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                        )
                    }
                    .then(
                        if (pdfBytes == null) Modifier.clickable { pdfPicker.launch(arrayOf("application/pdf")) }
                        else Modifier
                    )
                    .padding(18.dp)
            ) {
                if (pdfBytes == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(PrimaryViolet.copy(0.28f), NeonPink.copy(0.16f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                            Text("Upload Study PDF", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Text(
                            "Tap to browse PDF files (up to 10 MB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlineActionButton(
                            text = "Browse PDF",
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            accentColor = SecondaryCyan,
                            borderColor = SecondaryCyan.copy(alpha = 0.55f),
                            testTag = "browse_pdf_button"
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SuccessGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = "PDF attached", tint = SuccessGreen)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text("PDF · $fileSizeLabel ready", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
                        IconButton(onClick = {
                            pdfBytes = null
                            fileName = ""
                            fileSizeLabel = ""
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove PDF")
                        }
                    }
                }
            }
        }

        // Or paste notes
        item {
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it.take(15000) },
                label = { Text("Or paste study notes (optional)") },
                placeholder = { Text("Paste chapter paragraphs, definitions, or formulas...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("ai_notes_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryViolet,
                    unfocusedBorderColor = extra.border,
                    focusedContainerColor = extra.cardBg,
                    unfocusedContainerColor = extra.cardBg
                )
            )
        }

        if (fileError != null || aiError != null) {
            item {
                StudyArenaCard(
                    containerColor = extra.error.copy(alpha = 0.14f),
                    borderColor = extra.error.copy(alpha = 0.5f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fileError ?: aiError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.error,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            fileError = null
                            onDismissError()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = extra.error)
                        }
                    }
                }
            }
        }

        // Configuration card
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Quiz Settings", style = MaterialTheme.typography.titleMedium)

                    Text("Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                            val chosen = subject == s
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { subject = s },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text(s, style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = chapter,
                            onValueChange = { chapter = it.take(80) },
                            label = { Text("Chapter (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = pageRange,
                            onValueChange = { pageRange = it.take(20) },
                            label = { Text("Pages (e.g. 1-5)") },
                            singleLine = true,
                            modifier = Modifier.width(125.dp),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 8, 10).forEach { count ->
                            val chosen = questionCount == count
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { questionCount = count },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$count Qs", style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Easy", "Medium", "Hard").forEach { d ->
                            val chosen = difficulty == d
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { difficulty = d },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) SecondaryCyan.copy(alpha = 0.25f) else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d, style = MaterialTheme.typography.labelLarge, color = if (chosen) SecondaryCyan else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("English", "Kannada", "Hindi").forEach { lang ->
                            val chosen = language == lang
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { language = lang },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) PrimaryViolet.copy(alpha = 0.3f) else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) PrimaryViolet else extra.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(lang, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Generation status (Neon AI Orb — real stage messages, no fake %)
        item {
            if (genStatus != null) {
                StudyArenaCard(borderColor = NeonPurple.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        NeonAiOrb(size = 54.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                genStatus,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SecondaryCyan
                            )
                            Text(
                                "Processing your study material with Gemini…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                GradientButton(
                    text = "Generate Quiz",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = pdfBytes != null || notesText.trim().length >= 40,
                    onClick = {
                        onGenerate(
                            pdfBytes, fileName, notesText, subject, chapter,
                            "KCET", questionCount, difficulty, language, timePerQ, pageRange
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_ai_quiz_button"
                )
            }
        }

        // Disclaimer
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "AI-generated questions may occasionally contain errors. Review explanations carefully.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Saved AI Quizzes library
        if (savedQuizzes.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Saved AI Quizzes (${savedQuizzes.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(savedQuizzes, key = { it.id }) { quiz ->
                StudyArenaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quiz.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${quiz.subject} · ${quiz.questionCount} Qs · ${quiz.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteSavedQuiz(quiz.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete AI quiz", tint = extra.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineActionButton(
                                text = "Start",
                                icon = Icons.Rounded.PlayArrow,
                                accentColor = SecondaryCyan,
                                onClick = { onStartSavedQuiz(quiz) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlineActionButton(
                                text = "Battle",
                                icon = Icons.Rounded.Shield,
                                onClick = { onChallengeSavedQuiz(quiz) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiQuizPreviewScreen(
    payload: GeneratedQuizPayload,
    meta: StudyArenaViewModel.AiPreviewMeta,
    onBack: () -> Unit,
    onStartQuiz: (List<QuizQuestion>) -> Unit,
    onSaveQuiz: () -> Unit,
    onRegenerate: () -> Unit,
    onChallengeFriend: (List<QuizQuestion>) -> Unit
) {
    val extra = StudyArenaColors.current
    val easyCount = payload.questions.count { it.difficulty == "Easy" }
    val medCount = payload.questions.count { it.difficulty == "Medium" }
    val hardCount = payload.questions.count { it.difficulty == "Hard" }
    val estMins = ((payload.questions.size * meta.timePerQuestionSec) / 60).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("AI Quiz Preview", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            StudyArenaCard(borderColor = SecondaryCyan.copy(0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(payload.title, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${payload.subject} · ${payload.questions.size} questions · ~$estMins min",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiffChip("Easy: $easyCount", SuccessGreen)
                        DiffChip("Medium: $medCount", WarningAmber)
                        DiffChip("Hard: $hardCount", extra.error)
                    }
                    if (meta.sourceFileName.isNotBlank()) {
                        Text("Source: ${meta.sourceFileName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                    text = "Start Quiz Now",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onStartQuiz(payload.questions) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_preview_start"
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineActionButton(
                        text = "Save Quiz",
                        icon = Icons.Rounded.BookmarkAdd,
                        accentColor = SuccessGreen,
                        onClick = onSaveQuiz,
                        modifier = Modifier.weight(1f)
                    )
                    OutlineActionButton(
                        text = "Challenge",
                        icon = Icons.Rounded.Shield,
                        accentColor = SecondaryCyan,
                        onClick = { onChallengeFriend(payload.questions) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlineActionButton(
                    text = "Generate Another",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRegenerate,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text("Question Preview", style = MaterialTheme.typography.titleMedium)
        }

        items(payload.questions) { q ->
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${q.topic} · ${q.difficulty}" + (if (q.sourcePage != null) " · p.${q.sourcePage}" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryCyan
                    )
                    Text(q.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun DiffChip(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.16f)) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun AiQuiz.toQuizQuestions(): List<QuizQuestion> =
    questions.mapIndexed { idx, map -> quizQuestionFromMap(map, idx) }
