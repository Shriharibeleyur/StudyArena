package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.ExtractedImageQuestion
import com.example.ui.components.GradientButton
import com.example.ui.components.NeonAiOrb
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTutorScreen(
    targetExam: String,
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    streamingReply: String?,
    isLoading: Boolean,
    errorMessage: String?,
    extractedImage: ExtractedImageQuestion?,
    isExtractingImage: Boolean,
    initialPrompt: String?,
    doubtsUsedToday: Int,
    doubtsDailyLimit: Int,
    onConsumeInitialPrompt: () -> Unit,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearAllConversations: () -> Unit,
    onExtractImage: (Bitmap) -> Unit,
    onClearExtractedImage: () -> Unit,
    onClearError: () -> Unit,
    onSendDoubt: (
        text: String,
        subject: String,
        targetExam: String,
        language: String,
        pdfBytes: ByteArray?,
        imageBitmap: Bitmap?,
        attachmentLabel: String,
        actionHint: String?
    ) -> Unit,
    onAddToRevision: (subjectId: String, title: String) -> Unit,
    onReportResponse: (refId: String, snippet: String) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extra = StudyArenaColors.current
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("Physics") }
    var selectedLanguage by remember { mutableStateOf("English") }
    var showHistory by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingAttachmentLabel by remember { mutableStateOf("") }
    var extractedEditable by remember(extractedImage) {
        mutableStateOf(extractedImage?.extractedQuestion.orEmpty())
    }

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            input = initialPrompt
            onConsumeInitialPrompt()
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + (if (streamingReply != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { bmp ->
                pendingBitmap = scaleBitmapDown(bmp, 1280)
                pendingPdfBytes = null
                pendingAttachmentLabel = "Question Image"
                onClearExtractedImage()
            } ?: onToast("Could not read selected image.")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            pendingBitmap = scaleBitmapDown(bmp, 1280)
            pendingPdfBytes = null
            pendingAttachmentLabel = "Camera Photo"
            onClearExtractedImage()
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.size <= 10 * 1024 * 1024) {
                    val name = queryDisplayName(context, uri) ?: "document.pdf"
                    pendingPdfBytes = bytes
                    pendingBitmap = null
                    pendingAttachmentLabel = name
                    onClearExtractedImage()
                } else {
                    onToast("PDF must be under 10 MB.")
                }
            }.onFailure { onToast("Unable to open PDF file.") }
        }
    }

    val quickActions = listOf(
        "Solve Doubt" to "Explain this step-by-step: ",
        "Explain Simply" to "Explain in very simple terms with a real-life example: ",
        "Formula Help" to "Give the key formula, variables, and a quick solved example for: ",
        "Step-by-Step" to "Solve with numbered steps and highlight common mistakes: ",
        "Practice 3 Qs" to "Give me 3 practice MCQs with answers on: ",
        "Revision Notes" to "Summarize crisp revision bullet notes on: "
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Surface(color = extra.sidebarBg, tonalElevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tutor_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                NeonAiOrb(size = 34.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "StudyArena AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        "$targetExam · $doubtsUsedToday/$doubtsDailyLimit today",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryCyan
                    )
                }
                IconButton(onClick = onNewChat, modifier = Modifier.testTag("tutor_new_chat")) {
                    Icon(Icons.Rounded.Add, contentDescription = "New chat", tint = NeonPurple)
                }
                IconButton(onClick = { showHistory = true }, modifier = Modifier.testTag("tutor_history")) {
                    Icon(Icons.Rounded.History, contentDescription = "Conversation history")
                }
            }
        }

        // Language & Subject selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Translate, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(18.dp))
            listOf("English", "Kannada", "Hindi").forEach { lang ->
                FilterChip(
                    selected = selectedLanguage == lang,
                    onClick = { selectedLanguage = lang },
                    label = { Text(lang, maxLines = 1) },
                    modifier = Modifier.height(40.dp).testTag("tutor_lang_${lang.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryViolet.copy(alpha = 0.25f),
                        selectedLabelColor = Color.White,
                        containerColor = extra.cardBg
                    )
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { subj ->
                FilterChip(
                    selected = selectedSubject == subj,
                    onClick = { selectedSubject = subj },
                    label = { Text(subj.take(4), maxLines = 1) },
                    modifier = Modifier.height(40.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SecondaryCyan.copy(alpha = 0.2f),
                        selectedLabelColor = SecondaryCyan,
                        containerColor = extra.cardBg
                    )
                )
            }
        }

        // Error banner
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = ErrorRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearError) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = ErrorRed)
                    }
                }
            }
        }

        // Chat stream or welcome state
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty() && streamingReply == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.4f)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeonAiOrb(size = 64.dp)
                                Text(
                                    "Ask any doubt, snap a question, or attach a PDF",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "Uses clean Unicode math & chemistry (x², ∫, √, H₂SO₄) in English, Kannada, or Hindi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        Text("Quick Actions", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            quickActions.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { (label, starter) ->
                                        Surface(
                                            onClick = { input = starter },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            color = extra.cardBg,
                                            border = BorderStroke(1.dp, extra.border)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id.ifBlank { "${it.role}_${it.content.hashCode()}" } }) { msg ->
                        TutorMessageBubble(
                            message = msg,
                            onSimplify = {
                                onSendDoubt(
                                    "Simplify your previous answer with an easier analogy.",
                                    selectedSubject, targetExam, selectedLanguage, null, null, "", "simplify"
                                )
                            },
                            onAnotherMethod = {
                                onSendDoubt(
                                    "Solve this using a different method or shortcut.",
                                    selectedSubject, targetExam, selectedLanguage, null, null, "", "another_method"
                                )
                            },
                            onTranslate = { lang ->
                                selectedLanguage = lang
                                onSendDoubt(
                                    "Explain your previous answer clearly in $lang.",
                                    selectedSubject, targetExam, lang, null, null, "", "translate"
                                )
                            },
                            onSimilarQuestion = {
                                onSendDoubt(
                                    "Give me 1 similar practice MCQ with options and solution.",
                                    selectedSubject, targetExam, selectedLanguage, null, null, "", "similar_q"
                                )
                            },
                            onCopy = {
                                copyToClipboard(context, msg.content)
                                onToast("Copied answer to clipboard.")
                            },
                            onAddToRevision = {
                                onAddToRevision(selectedSubject, msg.content.take(40))
                            },
                            onReport = {
                                onReportResponse(msg.id, msg.content.take(120))
                            }
                        )
                    }
                    if (streamingReply != null) {
                        item(key = "streaming_reply") {
                            StudyArenaCard(
                                containerColor = extra.elevatedSurface,
                                borderColor = SecondaryCyan.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SecondaryCyan
                                    )
                                    Text(
                                        streamingReply.ifBlank { "Thinking step-by-step..." },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pending image / PDF attachment preview + image extraction confirmation
        if (pendingBitmap != null || pendingPdfBytes != null) {
            Surface(
                color = extra.secondaryBg,
                border = BorderStroke(1.dp, PrimaryViolet.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pendingBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected question image",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } ?: Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryViolet.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = SecondaryCyan)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pendingAttachmentLabel.ifBlank { "Attachment ready" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (pendingBitmap != null) "Tap Rotate or Extract to verify text first" else "PDF attached for grounded Q&A",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (pendingBitmap != null) {
                            IconButton(
                                onClick = {
                                    pendingBitmap = rotateBitmap90(pendingBitmap!!)
                                }
                            ) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", tint = SecondaryCyan)
                            }
                        }
                        IconButton(
                            onClick = {
                                pendingBitmap = null
                                pendingPdfBytes = null
                                pendingAttachmentLabel = ""
                                onClearExtractedImage()
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment")
                        }
                    }

                    if (pendingBitmap != null && extractedImage == null) {
                        OutlineActionButton(
                            text = if (isExtractingImage) "Extracting Question..." else "Extract & Confirm Question",
                            enabled = !isExtractingImage,
                            onClick = { onExtractImage(pendingBitmap!!) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "tutor_extract_image"
                        )
                    }

                    if (extractedImage != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (extractedImage.unclear) {
                                Text(
                                    "Note: ${extractedImage.clarityNote.ifBlank { "Image looks slightly unclear — please review and edit below." }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            } else {
                                Text(
                                    "Detected: ${extractedImage.subject} · ${extractedImage.topic}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SuccessGreen
                                )
                            }
                            OutlinedTextField(
                                value = extractedEditable,
                                onValueChange = { extractedEditable = it },
                                label = { Text("Confirm extracted question") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            GradientButton(
                                text = "Confirm & Solve",
                                enabled = !isLoading,
                                onClick = {
                                    val prompt = extractedEditable.ifBlank { input }
                                    onSendDoubt(
                                        prompt,
                                        extractedImage.subject.ifBlank { selectedSubject },
                                        targetExam,
                                        selectedLanguage,
                                        null,
                                        pendingBitmap,
                                        "Question Image",
                                        "image_solve"
                                    )
                                    pendingBitmap = null
                                    pendingAttachmentLabel = ""
                                    onClearExtractedImage()
                                    input = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "tutor_confirm_solve"
                            )
                        }
                    }
                }
            }
        }

        // Bottom composer
        Surface(color = extra.sidebarBg, border = BorderStroke(1.dp, extra.border)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.testTag("tutor_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture question photo", tint = SecondaryCyan)
                    }
                    IconButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("tutor_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick question image", tint = NeonPurple)
                    }
                    IconButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.testTag("tutor_pdf_button")
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Attach PDF notes", tint = NeonPink)
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask a doubt...", maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("tutor_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryViolet,
                            unfocusedBorderColor = extra.border,
                            focusedContainerColor = extra.inputBg,
                            unfocusedContainerColor = extra.inputBg
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        onClick = {
                            if (!isLoading && (input.isNotBlank() || pendingBitmap != null || pendingPdfBytes != null)) {
                                onSendDoubt(
                                    input,
                                    selectedSubject,
                                    targetExam,
                                    selectedLanguage,
                                    pendingPdfBytes,
                                    pendingBitmap,
                                    pendingAttachmentLabel,
                                    null
                                )
                                input = ""
                                pendingBitmap = null
                                pendingPdfBytes = null
                                pendingAttachmentLabel = ""
                                onClearExtractedImage()
                            }
                        },
                        shape = CircleShape,
                        color = if (isLoading) extra.elevatedSurface else PrimaryViolet,
                        modifier = Modifier.size(48.dp).testTag("tutor_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = SecondaryCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send doubt", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            containerColor = extra.modalBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversation History", style = MaterialTheme.typography.headlineSmall)
                    if (conversations.isNotEmpty()) {
                        TextButton(onClick = { showClearConfirm = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All", color = ErrorRed)
                        }
                    }
                }
                if (conversations.isEmpty()) {
                    Text(
                        "No saved chats yet. Your StudyArena AI conversations stay private to your account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    conversations.take(20).forEach { conv ->
                        val active = conv.id == activeConversationId
                        StudyArenaCard(
                            onClick = {
                                onOpenConversation(conv.id)
                                showHistory = false
                            },
                            borderColor = if (active) SecondaryCyan else extra.border,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        conv.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${conv.subject} · ${conv.language} · ${conv.messageCount} msgs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete chat", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all AI history?") },
            text = { Text("All saved StudyArena AI conversations and messages will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllConversations()
                        showClearConfirm = false
                        showHistory = false
                    }
                ) { Text("Delete All", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TutorMessageBubble(
    message: AiMessage,
    onSimplify: () -> Unit,
    onAnotherMethod: () -> Unit,
    onTranslate: (String) -> Unit,
    onSimilarQuestion: () -> Unit,
    onCopy: () -> Unit,
    onAddToRevision: () -> Unit,
    onReport: () -> Unit
) {
    val extra = StudyArenaColors.current
    val isUser = message.role == "user"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) PrimaryViolet.copy(alpha = 0.28f) else extra.cardBg,
            border = BorderStroke(
                1.dp,
                if (isUser) PrimaryViolet.copy(alpha = 0.65f) else extra.border
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (message.hasAttachment && message.attachmentLabel.isNotBlank()) {
                    Text(
                        "Attached: ${message.attachmentLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SecondaryCyan
                    )
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (!isUser) {
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TutorActionChip("Simplify", onSimplify)
                TutorActionChip("Another Method", onAnotherMethod)
                TutorActionChip("Kannada") { onTranslate("Kannada") }
                TutorActionChip("Hindi") { onTranslate("Hindi") }
                TutorActionChip("Similar Q", onSimilarQuestion)
                TutorIconChip(Icons.Rounded.ContentCopy, "Copy", onCopy)
                TutorIconChip(Icons.Rounded.CalendarMonth, "Add to revision", onAddToRevision)
                TutorIconChip(Icons.Rounded.ReportProblem, "Report", onReport)
            }
        }
    }
}

@Composable
private fun TutorActionChip(label: String, onClick: () -> Unit) {
    val extra = StudyArenaColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = extra.elevatedSurface,
        border = BorderStroke(1.dp, extra.border),
        modifier = Modifier.height(36.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
        }
    }
}

@Composable
private fun TutorIconChip(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    val extra = StudyArenaColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = extra.elevatedSurface,
        border = BorderStroke(1.dp, extra.border),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

private fun scaleBitmapDown(src: Bitmap, maxDim: Int): Bitmap {
    val maxCurrent = maxOf(src.width, src.height)
    if (maxCurrent <= maxDim) return src
    val scale = maxDim.toFloat() / maxCurrent.toFloat()
    return Bitmap.createScaledBitmap(
        src,
        (src.width * scale).toInt().coerceAtLeast(1),
        (src.height * scale).toInt().coerceAtLeast(1),
        true
    )
}

private fun rotateBitmap90(src: Bitmap): Bitmap {
    val m = Matrix().apply { postRotate(90f) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("StudyArena AI Answer", text))
}
