package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuestionBank
import com.example.model.AppNotification
import com.example.model.LeaderboardEntry
import com.example.model.QuizAttempt
import com.example.model.TopicPerformance
import com.example.model.UserProfile
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AvatarBadge
import com.example.ui.components.FloatingShieldArt
import com.example.ui.components.HexLevelBadge
import com.example.ui.components.LearningProgressBar
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.RankBadge
import com.example.ui.components.StudyArenaCard
import com.example.ui.components.StudyArenaLogoMark
import com.example.ui.components.SubjectIllustrationBox
import com.example.ui.theme.ActiveBorderViolet
import com.example.ui.theme.BattleDeepEnd
import com.example.ui.theme.BattleDeepMid
import com.example.ui.theme.BattleDeepStart
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GamingHeroDisplay
import com.example.ui.theme.InputBg
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDark
import com.example.ui.theme.RankBronze
import com.example.ui.theme.RankGold
import com.example.ui.theme.RankSilver
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Gamification
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    attempts: List<QuizAttempt>,
    topicPerf: List<TopicPerformance>,
    leaderboard: List<LeaderboardEntry>,
    notifications: List<AppNotification>,
    onCreateBattle: () -> Unit,
    onJoinBattle: () -> Unit,
    onOpenAiQuiz: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenChapter: (subjectId: String, chapterId: String) -> Unit,
    onPracticeWeakTopic: (topicName: String, subjectId: String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenProfile: () -> Unit,
    isOnline: Boolean = true,
    pendingMistakesCount: Int = 0,
    dueFlashcardsCount: Int = 0,
    pendingTasksToday: Int = 0,
    onOpenAiTutor: (() -> Unit)? = null,
    onOpenRevisionPlanner: (() -> Unit)? = null,
    onOpenMistakes: (() -> Unit)? = null,
    onOpenFlashcards: (() -> Unit)? = null,
    onOpenMockTests: (() -> Unit)? = null
) {
    val extra = StudyArenaColors.current
    var showNotifications by remember { mutableStateOf(false) }
    val unreadCount = notifications.count { !it.readFlag }

    // Exam & Subject selectors connected to real chapter filtering
    val examOptions = listOf("KCET", "Class 12", "Class 11")
    val subjectOptions = listOf("Physics", "Chemistry", "Mathematics", "Biology")
    var selectedExam by remember { mutableStateOf(examOptions.first()) }
    var selectedSubject by remember(profile.subjects) {
        mutableStateOf(profile.subjects.firstOrNull { it in subjectOptions } ?: "Physics")
    }

    // 7-day accuracy & counts from real saved attempts
    val weeklyStats = remember(attempts) {
        val now = Calendar.getInstance()
        val dayNames = listOf("S", "M", "T", "W", "T", "F", "S")
        val labels = mutableListOf<String>()
        val accs = mutableListOf<Int>()
        for (i in 6 downTo 0) {
            val c = now.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -i)
            labels.add(dayNames[c.get(Calendar.DAY_OF_WEEK) - 1])
            val dayYear = c.get(Calendar.YEAR)
            val dayNum = c.get(Calendar.DAY_OF_YEAR)
            val dayAttempts = attempts.filter { att ->
                val ts = att.createdAt?.toDate() ?: return@filter false
                val ac = Calendar.getInstance().apply { time = ts }
                ac.get(Calendar.YEAR) == dayYear && ac.get(Calendar.DAY_OF_YEAR) == dayNum
            }
            val acc = if (dayAttempts.isNotEmpty()) dayAttempts.map { it.accuracyPct }.average().toInt() else 0
            accs.add(acc)
        }
        labels.zip(accs)
    }

    val filteredChapters = remember(selectedSubject, selectedExam) {
        val subj = QuestionBank.subjectById(selectedSubject)
        when (selectedExam) {
            "Class 11" -> subj.chapters.filter { it.classLevel == 11 }
            "Class 12" -> subj.chapters.filter { it.classLevel == 12 }
            else -> subj.chapters
        }.ifEmpty { subj.chapters }.take(6)
    }

    val weakTopics = remember(topicPerf) {
        topicPerf.filter { it.attemptedCount >= 1 && it.accuracyPct < 70 }
            .sortedBy { it.accuracyPct }
            .take(3)
    }

    val xpInCurrentLevel = profile.xp % Gamification.XP_PER_LEVEL
    val xpTarget = Gamification.XP_PER_LEVEL
    val totalAttemptedAll = attempts.sumOf { it.attemptedCount }
    val totalCorrectAll = attempts.sumOf { it.correctCount }
    val totalStudyMins = (attempts.sumOf { it.totalTimeSeconds } / 60).coerceAtLeast(profile.studyMinutesToday)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val bottomPad = if (isWide) 32.dp else 112.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1440.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A. TOP HEADER
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StudyArenaLogoMark(size = 36.dp, showTitle = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { showNotifications = true },
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(containerColor = NeonPink) {
                                            Text("$unreadCount", color = Color.White, fontSize = 10.sp)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onOpenProfile() }
                                .testTag("header_avatar_button")
                        ) {
                            AvatarBadge(
                                avatarId = profile.avatarId,
                                size = 40.dp,
                                borderColor = ActiveBorderViolet
                            )
                        }
                    }
                }
            }

            if (!isOnline) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = "Offline", tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "Offline Mode — cached data & local quizzes remain available. AI features need internet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber
                            )
                        }
                    }
                }
            }

            if (isWide) {
                // DESKTOP / TABLET 2-COLUMN NEON ARENA DASHBOARD
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // MAIN CONTENT COLUMN (weight 1.45)
                        Column(
                            modifier = Modifier.weight(1.45f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PlayerXpProgressBar(profile.level, xpInCurrentLevel, xpTarget, profile.xp)
                            ExamSubjectSelectorRow(
                                selectedExam = selectedExam,
                                examOptions = examOptions,
                                onSelectExam = { selectedExam = it },
                                selectedSubject = selectedSubject,
                                subjectOptions = subjectOptions,
                                onSelectSubject = { selectedSubject = it }
                            )
                            BattleHeroCard(
                                isWide = true,
                                reducedMotion = profile.reducedMotion,
                                onChallengeFriend = onCreateBattle,
                                onJoinBattle = onJoinBattle
                            )
                            QuickActionRow(onOpenAiQuiz = onOpenAiQuiz, onOpenLearn = onOpenLearn)
                            ContinueLearningSection(
                                chapters = filteredChapters,
                                attempts = attempts,
                                onViewAll = onOpenLearn,
                                onOpenChapter = onOpenChapter
                            )
                            PerformanceOverviewCard(
                                weeklyStats = weeklyStats,
                                totalAttempted = totalAttemptedAll,
                                totalCorrect = totalCorrectAll,
                                totalStudyMins = totalStudyMins,
                                overallAcc = profile.accuracyPct,
                                onOpenPerformance = onOpenPerformance
                            )
                        }

                        // RIGHT-SIDE PANEL (weight 0.85)
                        Column(
                            modifier = Modifier.weight(0.85f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProfileSummaryCompactCard(profile, onOpenProfile)
                            DailyGoalHorizontalCard(profile)
                            WeakTopicsSection(weakTopics, onPracticeWeakTopic)
                            LeaderboardPreviewCard(profile.userId, leaderboard, onOpenLeaderboard)
                        }
                    }
                }
            } else {
                // MOBILE DASHBOARD — EXACT NEON ARENA REFERENCE ORDER
                // B. PLAYER LEVEL AND XP SECTION
                item {
                    PlayerXpProgressBar(profile.level, xpInCurrentLevel, xpTarget, profile.xp)
                }

                // C. EXAM AND SUBJECT SELECTORS
                item {
                    ExamSubjectSelectorRow(
                        selectedExam = selectedExam,
                        examOptions = examOptions,
                        onSelectExam = { selectedExam = it },
                        selectedSubject = selectedSubject,
                        subjectOptions = subjectOptions,
                        onSelectSubject = { selectedSubject = it }
                    )
                }

                // D. MAIN BATTLE HERO CARD
                item {
                    BattleHeroCard(
                        isWide = false,
                        reducedMotion = profile.reducedMotion,
                        onChallengeFriend = onCreateBattle,
                        onJoinBattle = onJoinBattle
                    )
                }

                // E. QUICK ACTION BUTTONS
                item {
                    QuickActionRow(onOpenAiQuiz = onOpenAiQuiz, onOpenLearn = onOpenLearn)
                }

                // F. CONTINUE LEARNING SECTION
                item {
                    ContinueLearningSection(
                        chapters = filteredChapters,
                        attempts = attempts,
                        onViewAll = onOpenLearn,
                        onOpenChapter = onOpenChapter
                    )
                }

                // G. DAILY GOAL CARD
                item {
                    DailyGoalHorizontalCard(profile)
                }

                // H. PERFORMANCE OVERVIEW
                item {
                    PerformanceOverviewCard(
                        weeklyStats = weeklyStats,
                        totalAttempted = totalAttemptedAll,
                        totalCorrect = totalCorrectAll,
                        totalStudyMins = totalStudyMins,
                        overallAcc = profile.accuracyPct,
                        onOpenPerformance = onOpenPerformance
                    )
                }

                // I. WEAK TOPICS
                item {
                    WeakTopicsSection(weakTopics, onPracticeWeakTopic)
                }

                // J. LEADERBOARD PREVIEW
                item {
                    LeaderboardPreviewCard(profile.userId, leaderboard, onOpenLeaderboard)
                }

                // K. V2.0 SMART LEARNING MODULES
                if (onOpenAiTutor != null) {
                    item {
                        V2DashboardModulesCard(
                            targetExam = profile.targetExam,
                            pendingMistakesCount = pendingMistakesCount,
                            dueFlashcardsCount = dueFlashcardsCount,
                            pendingTasksToday = pendingTasksToday,
                            onOpenAiTutor = onOpenAiTutor,
                            onOpenRevisionPlanner = onOpenRevisionPlanner,
                            onOpenMistakes = onOpenMistakes,
                            onOpenFlashcards = onOpenFlashcards,
                            onOpenMockTests = onOpenMockTests
                        )
                    }
                }
            }
        }
    }

    if (showNotifications) {
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
            containerColor = extra.modalBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Notifications", style = MaterialTheme.typography.headlineSmall)
                if (notifications.isEmpty()) {
                    Text(
                        "You're all caught up! Achievement unlocks and battle alerts will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    notifications.take(10).forEach { n ->
                        StudyArenaCard(
                            onClick = { onMarkNotificationRead(n.id) },
                            borderColor = if (!n.readFlag) ActiveBorderViolet else extra.border
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun V2DashboardModulesCard(
    targetExam: String,
    pendingMistakesCount: Int,
    dueFlashcardsCount: Int,
    pendingTasksToday: Int,
    onOpenAiTutor: () -> Unit,
    onOpenRevisionPlanner: (() -> Unit)?,
    onOpenMistakes: (() -> Unit)?,
    onOpenFlashcards: (() -> Unit)?,
    onOpenMockTests: (() -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "StudyArena 2.0 Smart Tools",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
        StudyArenaCard(
            onClick = onOpenAiTutor,
            borderColor = SecondaryCyan.copy(alpha = 0.45f),
            modifier = Modifier.testTag("home_v2_ai_tutor")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SecondaryCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = SecondaryCyan)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ask StudyArena AI", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Solve doubts, upload photos & get EN/KN/HI help",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SecondaryCyan)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            onOpenRevisionPlanner?.let { cb ->
                StudyArenaCard(
                    onClick = cb,
                    borderColor = SuccessGreen.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f).testTag("home_v2_revision")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                        Text("Study Plan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("$pendingTasksToday blocks today", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    }
                }
            }
            onOpenMockTests?.let { cb ->
                StudyArenaCard(
                    onClick = cb,
                    borderColor = NeonPurple.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f).testTag("home_v2_mocks")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Assignment, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(20.dp))
                        Text("Mock Test", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("$targetExam exam mode", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            onOpenMistakes?.let { cb ->
                StudyArenaCard(
                    onClick = cb,
                    borderColor = WarningAmber.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f).testTag("home_v2_mistakes")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                        Text("Mistakes", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("$pendingMistakesCount pending review", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                    }
                }
            }
            onOpenFlashcards?.let { cb ->
                StudyArenaCard(
                    onClick = cb,
                    borderColor = NeonPink.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f).testTag("home_v2_flashcards")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Style, contentDescription = null, tint = NeonPink, modifier = Modifier.size(20.dp))
                        Text("Flashcards", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("$dueFlashcardsCount cards due", style = MaterialTheme.typography.labelSmall, color = NeonPink)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerXpProgressBar(
    level: Int,
    xpInLevel: Int,
    xpTarget: Int,
    totalXp: Int
) {
    val progress = if (xpTarget > 0) xpInLevel.toFloat() / xpTarget.toFloat() else 0f
    var lastXp by remember { mutableIntStateOf(totalXp) }
    var pulsing by remember { mutableStateOf(false) }
    LaunchedEffect(totalXp) {
        if (totalXp > lastXp) {
            pulsing = true
            kotlinx.coroutines.delay(220L)
            pulsing = false
        }
        lastXp = totalXp
    }
    val pulseScale by animateFloatAsState(
        targetValue = if (pulsing) 1.02f else 1f,
        animationSpec = tween(260),
        label = "xp_pulse"
    )
    StudyArenaCard(
        cornerRadius = 16.dp,
        borderColor = PrimaryViolet.copy(alpha = 0.35f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.scale(pulseScale)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HexLevelBadge(level = level, size = 48.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Level $level",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "%,d / %,d XP".format(xpInLevel, xpTarget),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFFD166)
                    )
                }
                AnimatedLinearProgress(
                    progress = progress,
                    height = 8.dp,
                    brush = Brush.horizontalGradient(listOf(PrimaryViolet, NeonPink))
                )
            }
        }
    }
}

@Composable
private fun ExamSubjectSelectorRow(
    selectedExam: String,
    examOptions: List<String>,
    onSelectExam: (String) -> Unit,
    selectedSubject: String,
    subjectOptions: List<String>,
    onSelectSubject: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeonDropdownSelector(
            label = selectedExam,
            options = examOptions,
            onSelect = onSelectExam,
            modifier = Modifier.weight(1f),
            testTag = "selector_exam"
        )
        NeonDropdownSelector(
            label = selectedSubject,
            options = subjectOptions,
            onSelect = onSelectSubject,
            modifier = Modifier.weight(1f),
            testTag = "selector_subject"
        )
    }
}

@Composable
private fun NeonDropdownSelector(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val extra = StudyArenaColors.current

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            color = if (extra.isDark) InputBg else extra.cardBg,
            border = BorderStroke(1.dp, if (expanded) ActiveBorderViolet else PrimaryViolet.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Select $label",
                    tint = NeonPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(extra.modalBg)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            color = if (option == label) NeonPurple else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (option == label) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BattleHeroCard(
    isWide: Boolean,
    reducedMotion: Boolean,
    onChallengeFriend: () -> Unit,
    onJoinBattle: () -> Unit
) {
    val height = if (isWide) 244.dp else 198.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = PrimaryViolet.copy(alpha = 0.28f),
                spotColor = NeonPurple.copy(alpha = 0.22f)
            )
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(NeonPurple.copy(alpha = 0.85f), SecondaryCyan.copy(alpha = 0.4f), NeonPink.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // Stadium backdrop image
        Image(
            painter = painterResource(id = R.drawable.img_neon_battle_stadium),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Atmospheric deep purple gradient scrim for crisp contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            BattleDeepStart.copy(alpha = 0.88f),
                            BattleDeepMid.copy(alpha = 0.58f),
                            BattleDeepEnd.copy(alpha = 0.80f)
                        )
                    )
                )
        )
        // Content row
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "1v1\nBattle",
                    style = GamingHeroDisplay.copy(
                        fontSize = if (isWide) 40.sp else 33.sp,
                        lineHeight = if (isWide) 42.sp else 34.sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onChallengeFriend)
                            .testTag("home_create_battle"),
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Challenge friend",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryVioletDark,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = PrimaryVioletDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (isWide) {
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, Color.White.copy(0.55f), RoundedCornerShape(50))
                                .clickable(onClick = onJoinBattle)
                                .testTag("home_join_battle"),
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.35f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Join Code",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            FloatingShieldArt(
                size = if (isWide) 136.dp else 108.dp,
                reducedMotion = reducedMotion
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    onOpenAiQuiz: () -> Unit,
    onOpenLearn: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionNeonCard(
            title = "PDF to quiz",
            icon = Icons.Rounded.Description,
            accent = NeonPurple,
            onClick = onOpenAiQuiz,
            modifier = Modifier.weight(1f),
            testTag = "qa_ai_quiz"
        )
        QuickActionNeonCard(
            title = "Practice",
            icon = Icons.Rounded.TrackChanges,
            accent = SecondaryCyan,
            onClick = onOpenLearn,
            modifier = Modifier.weight(1f),
            testTag = "qa_practice"
        )
    }
}

@Composable
private fun QuickActionNeonCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val extra = StudyArenaColors.current
    StudyArenaCard(
        modifier = modifier.height(74.dp).testTag(testTag),
        onClick = onClick,
        containerColor = extra.cardBg,
        borderColor = PrimaryViolet.copy(alpha = 0.48f),
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ContinueLearningSection(
    chapters: List<com.example.model.ChapterInfo>,
    attempts: List<QuizAttempt>,
    onViewAll: () -> Unit,
    onOpenChapter: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Continue learning",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            TextButton(onClick = onViewAll) {
                Text("View all →", color = NeonPurple, style = MaterialTheme.typography.labelLarge)
            }
        }

        if (chapters.isEmpty()) {
            StudyArenaCard(onClick = onViewAll) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SubjectIllustrationBox("Physics", size = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Start Learning", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Pick a KCET subject and begin your first chapter quiz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SecondaryCyan)
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                chapters.forEach { chapter ->
                    val chAttempts = attempts.filter { it.chapterId == chapter.id }
                    val bestAcc = chAttempts.maxOfOrNull { it.accuracyPct } ?: 0
                    val progressFrac = if (chAttempts.isNotEmpty()) (bestAcc / 100f).coerceIn(0.08f, 1f) else 0f
                    val qCount = QuestionBank.questionCountForChapter(chapter.id)

                    StudyArenaCard(
                        modifier = Modifier.width(276.dp),
                        cornerRadius = 16.dp,
                        onClick = { onOpenChapter(chapter.subjectId, chapter.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SubjectIllustrationBox(subjectId = chapter.subjectId, size = 52.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    chapter.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "KCET ${chapter.subjectId} · $qCount MCQs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LearningProgressBar(progress = progressFrac, height = 6.dp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (chAttempts.isEmpty()) "New" else "$bestAcc%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SecondaryCyan
                                )
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Open ${chapter.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyGoalHorizontalCard(profile: UserProfile) {
    val goalProgress = if (profile.dailyGoalMinutes > 0) {
        (profile.studyMinutesToday.toFloat() / profile.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val completed = goalProgress >= 1f

    StudyArenaCard(
        cornerRadius = 16.dp,
        borderColor = if (completed) SuccessGreen.copy(0.6f) else PrimaryViolet.copy(0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                if (completed) SuccessGreen.copy(0.3f) else NeonPurple.copy(0.32f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Daily goal",
                    tint = if (completed) SuccessGreen else NeonPink,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Daily goal",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "${profile.studyMinutesToday} / ${profile.dailyGoalMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(
                modifier = Modifier.width(104.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedLinearProgress(
                    progress = goalProgress,
                    height = 8.dp,
                    brush = if (completed) Brush.horizontalGradient(listOf(SuccessGreen, SecondaryCyan))
                    else Brush.horizontalGradient(listOf(PrimaryViolet, NeonPurple))
                )
                Text(
                    if (completed) "Done! +50 XP" else "${(goalProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (completed) SuccessGreen else NeonPurple
                )
            }
        }
    }
}

@Composable
private fun PerformanceOverviewCard(
    weeklyStats: List<Pair<String, Int>>,
    totalAttempted: Int,
    totalCorrect: Int,
    totalStudyMins: Int,
    overallAcc: Int,
    onOpenPerformance: () -> Unit
) {
    val extra = StudyArenaColors.current
    StudyArenaCard(onClick = onOpenPerformance) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Performance overview", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "7-day accuracy trend",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SecondaryCyan.copy(alpha = 0.14f)
                ) {
                    Text(
                        "$overallAcc% Acc.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SecondaryCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Cyan & purple smooth line chart with subtle gradient fill
            val gridColor = extra.border.copy(alpha = 0.5f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                val count = weeklyStats.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1)
                val padY = 12f
                val chartH = size.height - padY * 2

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = padY + chartH * frac
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                }

                val points = weeklyStats.mapIndexed { idx, (_, acc) ->
                    val x = idx * stepX
                    val y = padY + chartH * (1f - (acc.coerceIn(0, 100) / 100f))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, size.height)
                    lineTo(points.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(SecondaryCyan.copy(alpha = 0.28f), PrimaryViolet.copy(alpha = 0.04f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(PrimaryViolet, SecondaryCyan)),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
                points.forEachIndexed { idx, pt ->
                    if (weeklyStats[idx].second > 0) {
                        drawCircle(Color(0xFF080A18), radius = 6f, center = pt)
                        drawCircle(SecondaryCyan, radius = 4f, center = pt)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weeklyStats.forEach { (d, _) ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniOverviewMetric("Attempted", "$totalAttempted", PrimaryViolet)
                MiniOverviewMetric("Correct", "$totalCorrect", SuccessGreen)
                MiniOverviewMetric("Study Time", "${totalStudyMins}m", SecondaryCyan)
            }
        }
    }
}

@Composable
private fun MiniOverviewMetric(label: String, value: String, accent: Color) {
    Column {
        Text(value, style = StatDisplaySmall, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeakTopicsSection(
    weakTopics: List<TopicPerformance>,
    onPracticeWeakTopic: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Topics to improve",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
        if (weakTopics.isEmpty()) {
            StudyArenaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Finish a few quizzes to surface chapters that need quick revision.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            weakTopics.forEach { tp ->
                val accent = if (tp.accuracyPct < 50) ErrorRed else WarningAmber
                StudyArenaCard(borderColor = accent.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SubjectIllustrationBox(tp.subjectId, size = 42.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tp.topicName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tp.accuracyPct}% accuracy · ${tp.attemptedCount} Qs", style = MaterialTheme.typography.labelSmall, color = accent)
                            AnimatedLinearProgress(
                                progress = (tp.accuracyPct / 100f).coerceIn(0.05f, 1f),
                                height = 5.dp,
                                brush = Brush.horizontalGradient(listOf(accent, WarningAmber))
                            )
                        }
                        OutlineActionButton(
                            text = "Practice",
                            accentColor = accent,
                            borderColor = accent.copy(0.6f),
                            onClick = { onPracticeWeakTopic(tp.topicName, tp.subjectId) },
                            testTag = "weak_topic_practice"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardPreviewCard(
    currentUserId: String,
    leaderboard: List<LeaderboardEntry>,
    onOpenLeaderboard: () -> Unit
) {
    StudyArenaCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = RankGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leaderboard", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                TextButton(onClick = onOpenLeaderboard) {
                    Text("View all →", color = NeonPurple, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (leaderboard.isEmpty()) {
                Text(
                    "Complete a quiz to appear among the top challengers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                leaderboard.take(3).forEachIndexed { idx, entry ->
                    val medalColor = when (idx) {
                        0 -> RankGold
                        1 -> RankSilver
                        else -> RankBronze
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (entry.userId == currentUserId) PrimaryViolet.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "#${idx + 1}",
                            style = StatDisplaySmall,
                            color = medalColor,
                            modifier = Modifier.width(34.dp)
                        )
                        AvatarBadge(entry.avatarId, size = 34.dp, borderColor = medalColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.username, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${entry.rank} · Lv ${entry.level}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${entry.xp} XP", style = StatDisplaySmall, color = RankGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSummaryCompactCard(profile: UserProfile, onOpenProfile: () -> Unit) {
    StudyArenaCard(onClick = onOpenProfile, borderColor = PrimaryViolet.copy(0.4f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarBadge(profile.avatarId, size = 54.dp, borderColor = ActiveBorderViolet)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(profile.username, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                RankBadge(profile.rank)
                Text(
                    "${profile.wins} wins · ${profile.accuracyPct}% acc.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
