package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Flashcard
import com.example.model.FlashcardDeck
import com.example.model.MistakeRecord
import com.example.model.SavedQuestion
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDeep
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.SpacedRepetitionEngine

@Composable
fun FlashcardsLibraryScreen(
    decks: List<FlashcardDeck>,
    mistakes: List<MistakeRecord>,
    savedQuestions: List<SavedQuestion>,
    targetExam: String,
    isGenerating: Boolean,
    onBack: () -> Unit,
    onOpenDeck: (FlashcardDeck) -> Unit,
    onCreateManualDeck: (title: String, subject: String) -> Unit,
    onGenerateAiDeck: (title: String, subject: String, targetExam: String, sourceText: String, count: Int, pdfBytes: ByteArray?) -> Unit,
    onRenameDeck: (deckId: String, newTitle: String) -> Unit,
    onDeleteDeck: (deckId: String) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current

    var search by remember { mutableStateOf("") }
    var showCreateManual by remember { mutableStateOf(false) }
    var showGenerateAi by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FlashcardDeck?>(null) }

    val filtered = remember(decks, search) {
        if (search.isBlank()) decks
        else decks.filter {
            it.title.contains(search, true) || it.subjectId.contains(search, true)
        }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("flashcards_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Flashcards", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Active recall with 3D flip & spaced repetition",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { showCreateManual = true }, modifier = Modifier.testTag("flashcards_add_deck")) {
                Icon(Icons.Rounded.Add, contentDescription = "New deck", tint = SecondaryCyan)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton(
                        text = if (isGenerating) "Generating..." else "AI Generate",
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = !isGenerating,
                        onClick = { showGenerateAi = true },
                        modifier = Modifier.weight(1f),
                        testTag = "flashcards_ai_generate"
                    )
                    OutlineActionButton(
                        text = "New Deck",
                        icon = Icons.Rounded.Add,
                        onClick = { showCreateManual = true },
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }

            if (isGenerating) {
                item {
                    StudyArenaCard(borderColor = NeonPurple.copy(alpha = 0.55f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = SecondaryCyan, strokeWidth = 2.dp)
                            Text("StudyArena AI is crafting your flashcards...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search decks...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                item {
                    StudyArenaCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = NeonPink, modifier = Modifier.size(40.dp))
                            Text("No flashcard decks yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Paste notes, attach a PDF, or convert your Mistake Notebook into smart flip-card decks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { deck ->
                    val progress = if (deck.totalCards > 0) deck.masteredCards.toFloat() / deck.totalCards else 0f
                    StudyArenaCard(
                        onClick = { onOpenDeck(deck) },
                        borderColor = NeonPink.copy(alpha = 0.35f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        deck.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${deck.subjectId} · ${deck.totalCards} cards · ${deck.sourceType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { renameTarget = deck }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename deck", tint = SecondaryCyan)
                                    }
                                    IconButton(onClick = { onDeleteDeck(deck.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete deck", tint = ErrorRed)
                                    }
                                }
                            }
                            AnimatedLinearProgress(
                                progress = progress,
                                height = 6.dp,
                                brush = Brush.horizontalGradient(listOf(PrimaryViolet, SecondaryCyan))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${deck.masteredCards}/${deck.totalCards} mastered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen
                                )
                                Text(
                                    "${deck.dueCards} due · Tap to study →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NeonPurple
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateManual) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Physics") }
        AlertDialog(
            onDismissRequest = { showCreateManual = false },
            title = { Text("Create Flashcard Deck") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Deck title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                            FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.take(5)) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.trim().length >= 2,
                    onClick = {
                        onCreateManualDeck(title.trim(), subject)
                        showCreateManual = false
                    }
                ) { Text("Create", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateManual = false }) { Text("Cancel") }
            }
        )
    }

    if (showGenerateAi) {
        AiFlashcardGeneratorDialog(
            targetExam = targetExam,
            mistakes = mistakes,
            savedQuestions = savedQuestions,
            onDismiss = { showGenerateAi = false },
            onGenerate = { title, subj, text, count, pdfBytes ->
                onGenerateAiDeck(title, subj, targetExam, text, count, pdfBytes)
                showGenerateAi = false
            },
            onToast = onToast
        )
    }

    renameTarget?.let { deck ->
        var draft by remember(deck.id) { mutableStateOf(deck.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Deck") },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(
                    enabled = draft.trim().length >= 2,
                    onClick = {
                        onRenameDeck(deck.id, draft.trim())
                        renameTarget = null
                    }
                ) { Text("Save", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AiFlashcardGeneratorDialog(
    targetExam: String,
    mistakes: List<MistakeRecord>,
    savedQuestions: List<SavedQuestion>,
    onDismiss: () -> Unit,
    onGenerate: (title: String, subject: String, sourceText: String, count: Int, pdfBytes: ByteArray?) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("$targetExam Revision Deck") }
    var subject by remember { mutableStateOf("Physics") }
    var notes by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(6) }
    var pdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pdfName by remember { mutableStateOf("") }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.size <= 10 * 1024 * 1024) {
                    pdfBytes = bytes
                    pdfName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    } ?: "notes.pdf"
                } else {
                    onToast("PDF must be under 10 MB.")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate AI Flashcards") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Deck Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s.take(5)) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 8, 12).forEach { c ->
                        FilterChip(selected = count == c, onClick = { count = c }, label = { Text("$c cards") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    if (mistakes.isNotEmpty()) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                notes = mistakes.take(8).joinToString("\n") {
                                    "Q: ${it.questionText}\nA: ${it.options.getOrNull(it.correctAnswerIndex).orEmpty()} (${it.explanation})"
                                }
                                title = "Mistake Notebook Cards"
                            },
                            label = { Text("From Mistakes") }
                        )
                    }
                    if (savedQuestions.isNotEmpty()) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                notes = savedQuestions.take(8).joinToString("\n") {
                                    "Q: ${it.questionText}\nA: ${it.options.getOrNull(it.correctAnswerIndex).orEmpty()} (${it.explanation})"
                                }
                                title = "Saved Qs Deck"
                            },
                            label = { Text("From Saved") }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Paste notes, formulas or concepts") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlineActionButton(
                    text = if (pdfName.isNotBlank()) "PDF: $pdfName" else "Attach PDF Notes",
                    icon = Icons.Rounded.AttachFile,
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onGenerate(title.trim().ifBlank { "AI Deck" }, subject, notes, count, pdfBytes) }
            ) { Text("Generate", color = SecondaryCyan) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FlashcardStudyScreen(
    deck: FlashcardDeck,
    cards: List<Flashcard>,
    onBack: () -> Unit,
    onReviewCard: (card: Flashcard, rating: SpacedRepetitionEngine.Rating) -> Unit,
    onAddManualCard: (front: String, back: String, formula: String, cardType: String) -> Unit,
    onDeleteCard: (cardId: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current

    var currentIndex by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var showAddCard by remember { mutableStateOf(false) }

    val safeIndex = if (cards.isEmpty()) 0 else currentIndex.coerceIn(0, cards.lastIndex)
    val activeCard = cards.getOrNull(safeIndex)

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "card_flip"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("flashcard_study_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(deck.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (cards.isEmpty()) "0 cards" else "Card ${safeIndex + 1} of ${cards.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryCyan
                )
            }
            IconButton(onClick = { showAddCard = true }, modifier = Modifier.testTag("flashcard_add_card")) {
                Icon(Icons.Rounded.Add, contentDescription = "Add card", tint = NeonPurple)
            }
        }

        if (activeCard == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                StudyArenaCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Style, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(44.dp))
                        Text("This deck is empty", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        GradientButton(text = "Add First Card", icon = Icons.Rounded.Add, onClick = { showAddCard = true })
                    }
                }
            }
        } else {
            // 3D Flip Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .clickable { flipped = !flipped }
                    .testTag("flashcard_flip_surface"),
                contentAlignment = Alignment.Center
            ) {
                val showingBack = rotation > 90f
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(26.dp),
                    color = if (showingBack) extra.elevatedSurface else extra.cardBg,
                    border = BorderStroke(1.5.dp, if (showingBack) SecondaryCyan.copy(alpha = 0.65f) else PrimaryViolet.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .graphicsLayer {
                                if (showingBack) rotationY = 180f
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (showingBack) SecondaryCyan else NeonPurple).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    if (showingBack) "ANSWER" else activeCard.cardType.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (showingBack) SecondaryCyan else NeonPurple,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = if (showingBack) activeCard.backText else activeCard.frontText,
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (showingBack && activeCard.formula.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PrimaryVioletDeep.copy(alpha = 0.3f)
                                ) {
                                    Text(
                                        activeCard.formula,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SecondaryCyan,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Text(
                                if (showingBack) "Rate how well you remembered below" else "Tap card to reveal answer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // SM-2-lite Rating Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SpacedRepetitionEngine.Rating.AGAIN to ErrorRed,
                    SpacedRepetitionEngine.Rating.HARD to WarningAmber,
                    SpacedRepetitionEngine.Rating.GOOD to SecondaryCyan,
                    SpacedRepetitionEngine.Rating.EASY to SuccessGreen
                ).forEach { (rating, accent) ->
                    Surface(
                        onClick = {
                            onReviewCard(activeCard, rating)
                            flipped = false
                            currentIndex = (safeIndex + 1) % cards.size
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("srs_${rating.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                rating.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Interval: ${activeCard.intervalDays}d · Reps: ${activeCard.repetitions}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = {
                        onDeleteCard(activeCard.id)
                        flipped = false
                        currentIndex = 0
                    }
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete card", color = ErrorRed)
                }
            }
        }
    }

    if (showAddCard) {
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        var formula by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCard = false },
            title = { Text("Add Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Front (Question / Concept)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Back (Answer / Explanation)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = formula, onValueChange = { formula = it }, label = { Text("Formula (Optional, Unicode)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = front.isNotBlank() && back.isNotBlank(),
                    onClick = {
                        onAddManualCard(front.trim(), back.trim(), formula.trim(), "concept")
                        showAddCard = false
                    }
                ) { Text("Add", color = SecondaryCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCard = false }) { Text("Cancel") }
            }
        )
    }
}
