package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuestionBank
import com.example.model.AiQuiz
import com.example.model.BattleRoom
import com.example.model.QuizQuestion
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.quizQuestionFromMap
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.FloatingShieldArt
import com.example.ui.components.GradientButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.RankBadge
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.BattleDeepEnd
import com.example.ui.theme.BattleDeepMid
import com.example.ui.theme.BattleDeepStart
import com.example.ui.theme.BattleScoreDisplay
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.GamingHeroDisplay
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDark
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayLarge
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.ui.viewmodel.StudyArenaViewModel
import com.example.util.Gamification
import kotlinx.coroutines.delay

@Composable
fun ArenaHomeScreen(
    profile: UserProfile,
    history: List<BattleRoom>,
    onCreateBattle: () -> Unit,
    onJoinBattle: () -> Unit,
    onOpenRoom: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Battle Arena", style = MaterialTheme.typography.displayMedium)
                Text(
                    "Real-time private 1v1 KCET quiz duels",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(NeonPurple.copy(0.85f), SecondaryCyan.copy(0.45f), NeonPink.copy(0.5f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_neon_battle_stadium),
                    contentDescription = "Futuristic Neon Battle Stadium",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    BattleDeepStart.copy(alpha = 0.72f),
                                    BattleDeepMid.copy(alpha = 0.62f),
                                    BattleDeepEnd.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FloatingShieldArt(size = 112.dp, reducedMotion = profile.reducedMotion)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarBadge(profile.avatarId, size = 44.dp, borderColor = NeonPurple)
                        Column {
                            Text(profile.username, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            RankBadge(profile.rank)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ArenaHeroStat("Battles", "${profile.totalBattles}")
                        ArenaHeroStat("Victories", "${profile.wins}")
                        ArenaHeroStat("Win Rate", "${profile.winRatePct}%")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton(
                            text = "Create Battle",
                            icon = Icons.Rounded.Add,
                            onClick = onCreateBattle,
                            modifier = Modifier.weight(1f),
                            testTag = "arena_create_button"
                        )
                        OutlineActionButton(
                            text = "Join Battle",
                            icon = Icons.Rounded.Login,
                            accentColor = SecondaryCyan,
                            borderColor = SecondaryCyan.copy(alpha = 0.7f),
                            onClick = onJoinBattle,
                            modifier = Modifier.weight(1f),
                            testTag = "arena_join_button"
                        )
                    }
                }
            }
        }

        item { Text("Battle History", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }

        if (history.isEmpty()) {
            item {
                StudyArenaCard {
                    Text(
                        "No battles yet. Create a room and share the WhatsApp invite link with a friend to duel!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(history, key = { it.id }) { room ->
                val isHost = room.hostId == profile.userId
                val myScore = if (isHost) room.hostScore else room.guestScore
                val oppScore = if (isHost) room.guestScore else room.hostScore
                val oppName = if (isHost) room.guestName.ifBlank { "Waiting..." } else room.hostName
                val oppAvatar = if (isHost) room.guestAvatar.ifBlank { "avatar-02" } else room.hostAvatar
                val outcomeLabel = when {
                    room.status == "WAITING" -> "Open · ${room.roomCode}"
                    room.status == "IN_PROGRESS" || room.status == "COUNTDOWN" -> "Live!"
                    room.status == "CANCELLED" -> "Cancelled"
                    room.winnerId == profile.userId -> "Victory"
                    room.winnerId.isBlank() -> "Draw"
                    else -> "Defeat"
                }
                val outcomeColor = when (outcomeLabel) {
                    "Victory" -> CorrectEmerald
                    "Defeat" -> StudyArenaColors.current.error
                    "Live!" -> SecondaryCyan
                    else -> WarningAmber
                }

                StudyArenaCard(
                    onClick = { onOpenRoom(room.id) },
                    borderColor = outcomeColor.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarBadge(oppAvatar, size = 42.dp, borderColor = outcomeColor.copy(0.75f))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("vs $oppName", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("${room.subjectId} · ${room.questionCount} Qs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(outcomeLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = outcomeColor)
                            Text("$myScore - $oppScore", style = StatDisplaySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaHeroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = StatDisplayMedium, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun CreateBattleScreen(
    aiQuizzes: List<AiQuiz>,
    errorMessage: String?,
    preselectedQuestions: List<QuizQuestion>? = null,
    onBack: () -> Unit,
    onCreate: (subjectId: String, chapterId: String, chapterTitle: String, difficulty: String, count: Int, timeSec: Int, customQs: List<QuizQuestion>?) -> Unit
) {
    val extra = StudyArenaColors.current
    var subject by remember { mutableStateOf("Physics") }
    var selectedAiQuiz by remember { mutableStateOf<AiQuiz?>(null) }
    var questionCount by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf("Mixed") }
    var timePerQ by remember { mutableIntStateOf(30) }
    var creating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Create Private Battle", style = MaterialTheme.typography.headlineSmall)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        if (preselectedQuestions != null) {
            StudyArenaCard(borderColor = SecondaryCyan) {
                Text(
                    "Using ${preselectedQuestions.size} selected custom/AI questions for this battle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryCyan
                )
            }
        }

        StudyArenaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Subject", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Physics", "Chemistry", "Mathematics", "Biology").forEach { s ->
                        val chosen = selectedAiQuiz == null && subject == s
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedAiQuiz = null
                                    subject = s
                                },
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

                if (aiQuizzes.isNotEmpty() && preselectedQuestions == null) {
                    Text("Or Use Your AI Quiz", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        aiQuizzes.forEach { aq ->
                            val chosen = selectedAiQuiz?.id == aq.id
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedAiQuiz = if (chosen) null else aq },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) SecondaryCyan.copy(alpha = 0.2f) else extra.elevatedSurface,
                                border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(aq.title.take(18), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                Text("Questions", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 8, 10).forEach { c ->
                        val chosen = questionCount == c
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).clickable { questionCount = c },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                            border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$c Qs", style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Text("Difficulty", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Easy", "Medium", "Hard", "Mixed").forEach { d ->
                        val chosen = difficulty == d
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).clickable { difficulty = d },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                            border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(d, style = MaterialTheme.typography.labelMedium, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Text("Time per Question", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60).forEach { sec ->
                        val chosen = timePerQ == sec
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).clickable { timePerQ = sec },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chosen) PrimaryViolet else extra.elevatedSurface,
                            border = BorderStroke(1.dp, if (chosen) SecondaryCyan else extra.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${sec}s", style = MaterialTheme.typography.labelLarge, color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(errorMessage, color = extra.error, style = MaterialTheme.typography.bodySmall)
        }
        }

        GradientButton(
            text = if (creating) "Creating Room..." else "Create Battle Room",
            enabled = !creating,
            onClick = {
                creating = true
                val customQs = preselectedQuestions ?: selectedAiQuiz?.toQuizQuestions()
                val title = selectedAiQuiz?.title ?: "$subject Mixed Duel"
                onCreate(subject, "", title, difficulty, questionCount, timePerQ, customQs)
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "confirm_create_battle"
        )
    }
}

@Composable
fun JoinBattleScreen(
    initialCode: String,
    errorMessage: String?,
    onBack: () -> Unit,
    onJoin: (String) -> Unit
) {
    val extra = StudyArenaColors.current
    var code by remember(initialCode) { mutableStateOf(initialCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Join Battle Room", style = MaterialTheme.typography.headlineSmall)
        }

        StudyArenaCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Enter 6-character Room Code or paste a StudyArena invite link", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Room Code or Invite Link") },
                    placeholder = { Text("e.g. AB12CD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_room_code_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryViolet,
                        unfocusedBorderColor = extra.border,
                        focusedContainerColor = extra.elevatedSurface,
                        unfocusedContainerColor = extra.elevatedSurface
                    )
                )
                if (errorMessage != null) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = extra.error)
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        GradientButton(
            text = "Join Battle",
            icon = Icons.Rounded.Login,
            enabled = code.trim().length >= 4,
            onClick = { onJoin(code) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "confirm_join_battle"
        )
    }
}

@Composable
fun BattleRoomScreen(
    roomId: String,
    currentUserId: String,
    viewModel: StudyArenaViewModel,
    onLeave: () -> Unit,
    onCopyToast: (String) -> Unit
) {
    val roomState by viewModel.observeRoom(roomId).collectAsState(initial = UiState.Loading)
    val context = LocalContext.current
    val extra = StudyArenaColors.current

    var recordedOutcomeForRoom by remember { mutableStateOf(false) }

    when (val state = roomState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SecondaryCyan)
            }
        }
        is UiState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(state.message, color = extra.error, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(12.dp))
                OutlineActionButton(text = "Back to Arena", onClick = onLeave)
            }
        }
        is UiState.Success -> {
            val room = state.data
            if (room == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Battle room not found or expired.", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlineActionButton(text = "Back to Arena", onClick = onLeave)
                }
                return
            }

            LaunchedEffect(room.status) {
                if (room.status == "FINISHED" && !recordedOutcomeForRoom) {
                    recordedOutcomeForRoom = true
                    viewModel.recordBattleOutcome(room)
                }
            }

            when (room.status) {
                "WAITING", "COUNTDOWN" -> BattleLobbyContent(
                    room = room,
                    currentUserId = currentUserId,
                    context = context,
                    onCopyToast = onCopyToast,
                    onToggleReady = {
                        val isHost = room.hostId == currentUserId
                        val newHostReady = if (isHost) !room.hostReady else room.hostReady
                        val newGuestReady = if (!isHost) !room.guestReady else room.guestReady
                        val updates = mutableMapOf<String, Any>(
                            if (isHost) "hostReady" to newHostReady else "guestReady" to newGuestReady
                        )
                        if (newHostReady && newGuestReady && room.guestId.isNotBlank()) {
                            updates["status"] = "COUNTDOWN"
                        }
                        viewModel.updateBattleRoom(room.id, updates)
                    },
                    onStartMatch = {
                        viewModel.updateBattleRoom(room.id, mapOf("status" to "IN_PROGRESS", "currentQuestionIndex" to 0))
                    },
                    onLeave = {
                        if (room.status == "WAITING") {
                            viewModel.updateBattleRoom(room.id, mapOf("status" to "CANCELLED"))
                        }
                        onLeave()
                    }
                )
                "IN_PROGRESS" -> LiveBattleContent(
                    room = room,
                    currentUserId = currentUserId,
                    onAnswer = { selectedIdx, remainingSec, elapsedMs ->
                        if (room.questions.isNotEmpty()) {
                            val isHost = room.hostId == currentUserId
                            val safeIdx = room.currentQuestionIndex.coerceIn(0, room.questions.lastIndex)
                            val q = quizQuestionFromMap(room.questions[safeIdx], safeIdx)
                            val isCorrect = selectedIdx == q.correctAnswerIndex
                            val points = if (isCorrect) 100 + Gamification.battleSpeedBonus(remainingSec, room.timePerQuestionSec, true) else 0
                            val updates = if (isHost) {
                                mapOf(
                                    "hostScore" to (room.hostScore + points),
                                    "hostCorrect" to (room.hostCorrect + if (isCorrect) 1 else 0),
                                    "hostAnsweredIndex" to room.currentQuestionIndex,
                                    "hostTotalTimeMs" to (room.hostTotalTimeMs + elapsedMs)
                                )
                            } else {
                                mapOf(
                                    "guestScore" to (room.guestScore + points),
                                    "guestCorrect" to (room.guestCorrect + if (isCorrect) 1 else 0),
                                    "guestAnsweredIndex" to room.currentQuestionIndex,
                                    "guestTotalTimeMs" to (room.guestTotalTimeMs + elapsedMs)
                                )
                            }
                            viewModel.updateBattleRoom(room.id, updates)
                        }
                    },
                    onAdvance = {
                        val nextIdx = room.currentQuestionIndex + 1
                        if (nextIdx >= room.questions.size) {
                            val winner = when {
                                room.hostScore > room.guestScore -> room.hostId
                                room.guestScore > room.hostScore -> room.guestId
                                else -> ""
                            }
                            viewModel.updateBattleRoom(room.id, mapOf("status" to "FINISHED", "winnerId" to winner))
                        } else {
                            viewModel.updateBattleRoom(room.id, mapOf("currentQuestionIndex" to nextIdx))
                        }
                    },
                    onLeave = onLeave
                )
                else -> BattleResultsContent(
                    room = room,
                    currentUserId = currentUserId,
                    onReturnArena = onLeave
                )
            }
        }
    }
}

@Composable
private fun BattleLobbyContent(
    room: BattleRoom,
    currentUserId: String,
    context: Context,
    onCopyToast: (String) -> Unit,
    onToggleReady: () -> Unit,
    onStartMatch: () -> Unit,
    onLeave: () -> Unit
) {
    val isHost = room.hostId == currentUserId
    val myReady = if (isHost) room.hostReady else room.guestReady
    val inviteLink = "https://studyarena.app/challenge/${room.inviteToken}"
    val shareMsg = "I challenge you on StudyArena!\n\nSubject: ${room.subjectId}\nChapter: ${room.chapterTitle}\nQuestions: ${room.questionCount}\nRoom Code: ${room.roomCode}\n\nJoin here: $inviteLink"

    var countdown by remember { mutableIntStateOf(3) }
    LaunchedEffect(room.status) {
        if (room.status == "COUNTDOWN") {
            for (c in 3 downTo 1) {
                countdown = c
                delay(900L)
            }
            if (isHost) onStartMatch()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onLeave) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave room")
            }
            Text("Waiting Lobby", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Text("Code: ${room.roomCode}", style = StatDisplaySmall, color = SecondaryCyan)
        }

        if (room.status == "COUNTDOWN") {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(PrimaryViolet, SecondaryCyan.copy(0.2f)))),
                contentAlignment = Alignment.Center
            ) {
                Text("$countdown", fontSize = 68.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Text("Battle starting...", style = MaterialTheme.typography.headlineMedium, color = SecondaryCyan)
        }

        StudyArenaCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = NeonPurple.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LobbyPlayerColumn(room.hostName, room.hostAvatar, room.hostReady, "Host", PrimaryViolet)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("VS", style = GamingHeroDisplay.copy(fontSize = 34.sp), color = NeonPink)
                    Text("1v1", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryCyan)
                }
                if (room.guestId.isBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(2.dp, SecondaryCyan.copy(0.55f), CircleShape)
                                .background(SecondaryCyan.copy(0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(30.dp), color = SecondaryCyan, strokeWidth = 2.5.dp)
                        }
                        Text("Scanning…", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                    }
                } else {
                    LobbyPlayerColumn(room.guestName, room.guestAvatar, room.guestReady, "Challenger", SecondaryCyan)
                }
            }
        }

        StudyArenaCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${room.subjectId} · ${room.chapterTitle}", style = MaterialTheme.typography.titleMedium)
                Text("${room.questionCount} questions · ${room.timePerQuestionSec}s each · ${room.difficulty}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Room Code: ${room.roomCode}", style = StatDisplayMedium, color = SecondaryCyan)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineActionButton(
                text = "Copy Link",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("StudyArena Invite", inviteLink))
                    onCopyToast("Invite link copied!")
                },
                modifier = Modifier.weight(1f)
            )
            OutlineActionButton(
                text = "WhatsApp",
                icon = Icons.Rounded.Share,
                accentColor = SuccessGreen,
                onClick = {
                    val waIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        setPackage("com.whatsapp")
                        putExtra(Intent.EXTRA_TEXT, shareMsg)
                    }
                    try {
                        context.startActivity(waIntent)
                    } catch (_: Exception) {
                        val fallback = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareMsg)
                        }
                        context.startActivity(Intent.createChooser(fallback, "Invite Friend to StudyArena"))
                    }
                },
                modifier = Modifier.weight(1f),
                testTag = "share_whatsapp_button"
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        GradientButton(
            text = if (myReady) "Waiting for Opponent..." else "I'm Ready!",
            icon = Icons.Rounded.CheckCircle,
            enabled = room.guestId.isNotBlank() && room.status == "WAITING",
            onClick = onToggleReady,
            modifier = Modifier.fillMaxWidth(),
            testTag = "battle_ready_button"
        )
        OutlineActionButton(text = "Leave Room", onClick = onLeave, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LobbyPlayerColumn(name: String, avatarId: String, ready: Boolean, role: String, accentColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AvatarBadge(avatarId, size = 60.dp, borderColor = accentColor)
        Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        Surface(
            shape = RoundedCornerShape(50),
            color = (if (ready) CorrectEmerald else accentColor).copy(alpha = 0.16f),
            border = BorderStroke(1.dp, (if (ready) CorrectEmerald else accentColor).copy(alpha = 0.5f))
        ) {
            Text(
                if (ready) "READY" else role.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (ready) CorrectEmerald else accentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun LiveBattleContent(
    room: BattleRoom,
    currentUserId: String,
    onAnswer: (selectedIdx: Int, remainingSec: Int, elapsedMs: Long) -> Unit,
    onAdvance: () -> Unit,
    onLeave: () -> Unit
) {
    val extra = StudyArenaColors.current
    if (room.questions.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This battle room has no questions available.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            OutlineActionButton(text = "Back to Arena", onClick = onLeave)
        }
        return
    }
    val isHost = room.hostId == currentUserId
    val qIdx = room.currentQuestionIndex.coerceIn(0, room.questions.lastIndex)
    val q = remember(qIdx, room.questions) { quizQuestionFromMap(room.questions[qIdx], qIdx) }

    val myAnswered = (if (isHost) room.hostAnsweredIndex else room.guestAnsweredIndex) == qIdx
    val oppAnswered = (if (isHost) room.guestAnsweredIndex else room.hostAnsweredIndex) == qIdx
    var remainingSec by remember(qIdx) { mutableIntStateOf(room.timePerQuestionSec) }
    var selectedLocal by remember(qIdx) { mutableIntStateOf(-1) }
    val startMs = remember(qIdx) { System.currentTimeMillis() }

    LaunchedEffect(qIdx) {
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (isHost) onAdvance()
    }

    LaunchedEffect(myAnswered, oppAnswered, qIdx) {
        if (myAnswered && oppAnswered && isHost) {
            delay(1000L)
            onAdvance()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live scoreboard header with animated circular countdown ring
        StudyArenaCard(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            borderColor = NeonPurple.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScorePlayerTile(room.hostName, room.hostAvatar, room.hostScore, room.hostAnsweredIndex == qIdx, NeonPurple)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressRing(
                        progress = remainingSec.toFloat() / room.timePerQuestionSec.coerceAtLeast(1).toFloat(),
                        label = "${remainingSec}s",
                        sublabel = "Q${qIdx + 1}/${room.questions.size}",
                        size = 76.dp,
                        strokeWidth = 6.dp,
                        accentStart = if (remainingSec <= 5) extra.error else PrimaryViolet,
                        accentEnd = if (remainingSec <= 5) WarningAmber else SecondaryCyan
                    )
                }
                ScorePlayerTile(room.guestName.ifBlank { "Opp" }, room.guestAvatar.ifBlank { "avatar-02" }, room.guestScore, room.guestAnsweredIndex == qIdx, SecondaryCyan)
            }
        }

        AnimatedLinearProgress(progress = remainingSec.toFloat() / room.timePerQuestionSec.coerceAtLeast(1).toFloat(), height = 6.dp)

        StudyArenaCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(q.topic, style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                Text(q.text, style = MaterialTheme.typography.headlineSmall)
            }
        }

        q.options.forEachIndexed { idx, text ->
            val picked = selectedLocal == idx
            val isCorrect = idx == q.correctAnswerIndex
            val border = when {
                myAnswered && picked && isCorrect -> CorrectEmerald
                myAnswered && picked && !isCorrect -> extra.error
                picked -> PrimaryViolet
                else -> extra.border
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !myAnswered) {
                        selectedLocal = idx
                        onAnswer(idx, remainingSec, (System.currentTimeMillis() - startMs).coerceAtLeast(0L))
                    },
                shape = RoundedCornerShape(16.dp),
                color = if (picked) PrimaryViolet.copy(0.2f) else extra.cardBg,
                border = BorderStroke(if (picked) 2.dp else 1.dp, border)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("A", "B", "C", "D").getOrElse(idx) { "" }, style = MaterialTheme.typography.labelLarge, color = SecondaryCyan, modifier = Modifier.width(24.dp))
                    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
        }

        if (myAnswered && !oppAnswered) {
            Text(
                "Answer locked! Waiting for opponent...",
                style = MaterialTheme.typography.labelMedium,
                color = WarningAmber,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else if (oppAnswered && !myAnswered) {
            Text(
                "Opponent has answered!",
                style = MaterialTheme.typography.labelMedium,
                color = SecondaryCyan,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun ScorePlayerTile(name: String, avatarId: String, score: Int, answered: Boolean, accentColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AvatarBadge(avatarId, size = 38.dp, showBorder = true, borderColor = if (answered) CorrectEmerald else accentColor)
        Text(name.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$score", style = StatDisplayMedium, color = accentColor)
    }
}

@Composable
private fun BattleResultsContent(
    room: BattleRoom,
    currentUserId: String,
    onReturnArena: () -> Unit
) {
    val context = LocalContext.current
    val won = room.winnerId == currentUserId
    val draw = room.winnerId.isBlank()
    val bannerTitle = when {
        room.status == "CANCELLED" -> "Battle Cancelled"
        draw -> "It's a Draw!"
        won -> "Victory!"
        else -> "Defeat"
    }
    val bannerColor = when {
        won -> SuccessGreen
        draw -> WarningAmber
        else -> StudyArenaColors.current.error
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = bannerColor, modifier = Modifier.size(72.dp))
        Text(bannerTitle, style = MaterialTheme.typography.displayMedium, color = bannerColor)
        Text("${room.subjectId} · ${room.chapterTitle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        StudyArenaCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarBadge(room.hostAvatar, size = 50.dp)
                    Text(room.hostName, style = MaterialTheme.typography.titleSmall)
                    Text("${room.hostScore}", style = StatDisplayLarge, color = SecondaryCyan)
                    Text("${room.hostCorrect}/${room.questions.size} correct", style = MaterialTheme.typography.labelSmall)
                }
                Text("VS", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarBadge(room.guestAvatar.ifBlank { "avatar-02" }, size = 50.dp)
                    Text(room.guestName.ifBlank { "Opponent" }, style = MaterialTheme.typography.titleSmall)
                    Text("${room.guestScore}", style = StatDisplayLarge, color = PrimaryViolet)
                    Text("${room.guestCorrect}/${room.questions.size} correct", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (room.status == "FINISHED") {
            Text(
                "+${if (won) Gamification.XP_WIN_BATTLE else 25} XP Earned",
                style = StatDisplayMedium,
                color = SecondaryCyan
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlineActionButton(
            text = "Share Result",
            icon = Icons.Rounded.Share,
            onClick = {
                val msg = "I just finished a 1v1 ${room.subjectId} battle on StudyArena (${room.hostScore} vs ${room.guestScore})! Result: $bannerTitle."
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }
                context.startActivity(Intent.createChooser(i, "Share Battle Result"))
            },
            modifier = Modifier.fillMaxWidth()
        )
        GradientButton(text = "Return to Arena", onClick = onReturnArena, modifier = Modifier.fillMaxWidth())
    }
}
