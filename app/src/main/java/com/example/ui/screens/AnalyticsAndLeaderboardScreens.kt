package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuestionBank
import com.example.model.LeaderboardEntry
import com.example.model.QuizAttempt
import com.example.model.QuizQuestion
import com.example.model.SavedQuestion
import com.example.model.TopicPerformance
import com.example.model.UserProfile
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GradientButton
import com.example.ui.components.RankBadge
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDark
import com.example.ui.theme.RankBronze
import com.example.ui.theme.RankGold
import com.example.ui.theme.RankSilver
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Gamification
import java.util.Calendar
import java.util.concurrent.TimeUnit

// ---------------- PERFORMANCE ANALYTICS ----------------

@Composable
fun PerformanceScreen(
    profile: UserProfile,
    attempts: List<QuizAttempt>,
    topicPerf: List<TopicPerformance>,
    onBack: () -> Unit,
    onPracticeTopic: (topicName: String, subjectId: String) -> Unit,
    aiInsights: List<String> = emptyList(),
    aiInsightsLoading: Boolean = false,
    aiInsightsError: String? = null,
    onRefreshAiInsights: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val extra = StudyArenaColors.current
    val timeFilters = listOf("Today", "7d", "30d", "All Time")
    var selectedFilter by remember { mutableStateOf("7d") }

    val filteredAttempts = remember(attempts, selectedFilter) {
        val now = System.currentTimeMillis()
        when (selectedFilter) {
            "Today" -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                attempts.filter { (it.createdAt?.toDate()?.time ?: 0L) >= cal.timeInMillis }
            }
            "7d" -> {
                val cutoff = now - TimeUnit.DAYS.toMillis(7)
                attempts.filter { (it.createdAt?.toDate()?.time ?: 0L) >= cutoff }
            }
            "30d" -> {
                val cutoff = now - TimeUnit.DAYS.toMillis(30)
                attempts.filter { (it.createdAt?.toDate()?.time ?: 0L) >= cutoff }
            }
            else -> attempts
        }
    }

    val totalQ = filteredAttempts.sumOf { it.attemptedCount }
    val totalCorrect = filteredAttempts.sumOf { it.correctCount }
    val totalIncorrect = filteredAttempts.sumOf { it.incorrectCount }
    val totalSkipped = filteredAttempts.sumOf { it.skippedCount }
    val totalSeconds = filteredAttempts.sumOf { it.totalTimeSeconds }
    val accuracyPct = if (totalQ > 0) (totalCorrect * 100) / totalQ else 0
    val bestScorePct = filteredAttempts.maxOfOrNull { it.accuracyPct } ?: 0
    val studyMinutes = (totalSeconds / 60).coerceAtLeast(if (totalSeconds > 0) 1 else 0)

    val trendData = remember(attempts) {
        val cal = Calendar.getInstance()
        val labels = mutableListOf<String>()
        val values = mutableListOf<Int>()
        for (daysAgo in 6 downTo 0) {
            val dayStart = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)
            val dayAttempts = attempts.filter {
                val ts = it.createdAt?.toDate()?.time ?: 0L
                ts in dayStart until dayEnd
            }
            val dayLabel = when ((cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "M"
                Calendar.TUESDAY -> "T"
                Calendar.WEDNESDAY -> "W"
                Calendar.THURSDAY -> "T"
                Calendar.FRIDAY -> "F"
                Calendar.SATURDAY -> "S"
                else -> "S"
            }
            val dayAcc = if (dayAttempts.isNotEmpty()) {
                dayAttempts.map { it.accuracyPct }.average().toInt()
            } else 0
            labels.add(dayLabel)
            values.add(dayAcc)
        }
        labels.zip(values)
    }

    val subjectBreakdown = remember(filteredAttempts) {
        QuestionBank.subjects.map { subject ->
            val subAttempts = filteredAttempts.filter {
                it.subjectId.equals(subject.id, ignoreCase = true) ||
                    it.subjectId.equals(subject.name, ignoreCase = true)
            }
            val attempted = subAttempts.sumOf { it.attemptedCount }
            val correct = subAttempts.sumOf { it.correctCount }
            val pct = if (attempted > 0) (correct * 100) / attempted else 0
            Triple(subject.name, attempted, pct)
        }
    }

    val chapterStats = remember(filteredAttempts) {
        filteredAttempts
            .filter { it.chapterTitle.isNotBlank() }
            .groupBy { it.chapterTitle }
            .map { (title, list) ->
                val attempted = list.sumOf { it.attemptedCount }
                val correct = list.sumOf { it.correctCount }
                val pct = if (attempted > 0) (correct * 100) / attempted else 0
                Triple(title, list.first().subjectId, pct)
            }
            .sortedByDescending { it.third }
            .take(6)
    }

    val weakTopics = remember(topicPerf) {
        topicPerf.sortedWith(
            compareBy<TopicPerformance> { if (it.attemptedCount >= 10) 0 else 1 }
                .thenBy { it.accuracyPct }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("performance_back")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Performance Analytics", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Track mastery across KCET chapters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = SecondaryCyan,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Time Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(timeFilters) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                filter,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryViolet.copy(alpha = 0.24f),
                            selectedLabelColor = SecondaryCyan,
                            containerColor = extra.cardBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extra.border,
                            selectedBorderColor = PrimaryViolet
                        ),
                        modifier = Modifier.height(48.dp).testTag("perf_filter_${filter.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // KPI Grid (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Overall Accuracy",
                        value = "$accuracyPct%",
                        accent = SecondaryCyan,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Quizzes Done",
                        value = "${filteredAttempts.size}",
                        accent = PrimaryViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Questions Attempted",
                        value = "$totalQ",
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Study Time",
                        value = "${studyMinutes}m",
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Battles Won",
                        value = "${profile.wins}/${profile.totalBattles}",
                        accent = RankGold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Best Score",
                        value = "$bestScorePct%",
                        accent = SecondaryCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Level Progress Banner
        item {
            StudyArenaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Level ${profile.level} · ${profile.xp} XP",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AnimatedLinearProgress(progress = Gamification.levelProgress(profile.xp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${Gamification.xpToNextLevel(profile.xp)} XP to Level ${profile.level + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    RankBadge(profile.rank)
                }
            }
        }

        // 7-Day Accuracy Trend Chart (Canvas)
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("7-Day Accuracy Trend", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Daily average quiz accuracy (%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = SuccessGreen)
                    }

                    val trackBg = extra.elevatedSurface
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .padding(top = 6.dp)
                    ) {
                        val barCount = trendData.size.coerceAtLeast(1)
                        val gap = size.width * 0.04f
                        val barWidth = (size.width - gap * (barCount + 1)) / barCount
                        val maxHeight = size.height - 16f

                        // Subtle horizontal grid lines
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                            val y = maxHeight * (1f - frac)
                            drawLine(
                                color = trackBg,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 2f
                            )
                        }

                        trendData.forEachIndexed { idx, (_, pct) ->
                            val x = gap + idx * (barWidth + gap)
                            val clamped = pct.coerceIn(0, 100) / 100f
                            val h = (maxHeight * clamped).coerceAtLeast(if (pct > 0) 14f else 6f)
                            drawRoundRect(
                                color = trackBg,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, maxHeight),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    if (pct >= 70) listOf(SecondaryCyan, SuccessGreen)
                                    else if (pct > 0) listOf(PrimaryViolet, SecondaryCyan)
                                    else listOf(trackBg, trackBg)
                                ),
                                topLeft = Offset(x, maxHeight - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        trendData.forEach { (label, pct) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (pct > 0) "$pct%" else "–",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pct > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Correct vs Incorrect Donut Ring
        item {
            StudyArenaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    val totalAll = (totalCorrect + totalIncorrect + totalSkipped).coerceAtLeast(1)
                    val correctSweep = (totalCorrect.toFloat() / totalAll) * 360f
                    val incorrectSweep = (totalIncorrect.toFloat() / totalAll) * 360f
                    val skippedSweep = (totalSkipped.toFloat() / totalAll) * 360f
                    val ringTrack = extra.elevatedSurface

                    Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Butt)
                            if (totalCorrect + totalIncorrect + totalSkipped == 0) {
                                drawArc(ringTrack, 0f, 360f, false, style = stroke)
                            } else {
                                var start = -90f
                                if (correctSweep > 0f) {
                                    drawArc(SuccessGreen, start, correctSweep, false, style = stroke)
                                    start += correctSweep
                                }
                                if (incorrectSweep > 0f) {
                                    drawArc(ErrorRed, start, incorrectSweep, false, style = stroke)
                                    start += incorrectSweep
                                }
                                if (skippedSweep > 0f) {
                                    drawArc(WarningAmber, start, skippedSweep, false, style = stroke)
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$accuracyPct%", style = StatDisplaySmall)
                            Text("Acc.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Answer Breakdown", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        LegendRow("Correct", totalCorrect, SuccessGreen)
                        LegendRow("Incorrect", totalIncorrect, ErrorRed)
                        LegendRow("Skipped", totalSkipped, WarningAmber)
                    }
                }
            }
        }

        // Subject-wise Accuracy
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Subject-Wise Accuracy", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    subjectBreakdown.forEach { (name, attempted, pct) ->
                        val color = Gamification.subjectColor(name)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    if (attempted > 0) "$pct% ($attempted Q)" else "Not attempted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (attempted > 0) color else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedLinearProgress(
                                progress = if (attempted > 0) pct / 100f else 0f,
                                brush = Brush.horizontalGradient(listOf(color, SecondaryCyan))
                            )
                        }
                    }
                }
            }
        }

        // Subject Radar Chart (Canvas)
        item {
            StudyArenaCard(borderColor = PrimaryViolet.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Subject Mastery Radar",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.align(Alignment.Start)
                    )
                    val gridC = extra.border
                    Canvas(modifier = Modifier.size(180.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxR = minOf(cx, cy) * 0.82f
                        val n = subjectBreakdown.size.coerceAtLeast(3)

                        listOf(0.33f, 0.66f, 1f).forEach { scale ->
                            val ring = Path().apply {
                                for (i in 0 until n) {
                                    val ang = (2 * PI * i / n) - PI / 2
                                    val x = cx + (maxR * scale * cos(ang)).toFloat()
                                    val y = cy + (maxR * scale * sin(ang)).toFloat()
                                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                                }
                                close()
                            }
                            drawPath(ring, color = gridC, style = Stroke(width = 1.5f))
                        }
                        for (i in 0 until n) {
                            val ang = (2 * PI * i / n) - PI / 2
                            drawLine(
                                gridC,
                                Offset(cx, cy),
                                Offset(cx + (maxR * cos(ang)).toFloat(), cy + (maxR * sin(ang)).toFloat()),
                                strokeWidth = 1.2f
                            )
                        }
                        val dataPath = Path().apply {
                            subjectBreakdown.forEachIndexed { idx, (_, _, pct) ->
                                val ang = (2 * PI * idx / n) - PI / 2
                                val r = maxR * (pct.coerceIn(5, 100) / 100f)
                                val x = cx + (r * cos(ang)).toFloat()
                                val y = cy + (r * sin(ang)).toFloat()
                                if (idx == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(dataPath, color = SecondaryCyan.copy(alpha = 0.28f))
                        drawPath(dataPath, color = SecondaryCyan, style = Stroke(width = 3f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        subjectBreakdown.forEach { (name, _, pct) ->
                            Text(
                                "${name.take(4)} $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gamification.subjectColor(name)
                            )
                        }
                    }
                }
            }
        }

        // Grounded AI Performance Insights
        if (onRefreshAiInsights != null) {
            item {
                StudyArenaCard(borderColor = SecondaryCyan.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SecondaryCyan)
                                Text("AI Performance Insights", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            if (aiInsightsLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SecondaryCyan, strokeWidth = 2.dp)
                            }
                        }
                        if (!aiInsightsError.isNullOrBlank()) {
                            Text(aiInsightsError, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                        }
                        if (aiInsights.isEmpty() && !aiInsightsLoading) {
                            Text(
                                "Generate personalized coaching grounded in your real accuracy & mistake history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            aiInsights.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        GradientButton(
                            text = if (aiInsightsLoading) "Analyzing..." else if (aiInsights.isEmpty()) "Generate Insights" else "Refresh Insights",
                            enabled = !aiInsightsLoading,
                            onClick = onRefreshAiInsights,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "perf_generate_ai_insights"
                        )
                    }
                }
            }
        }

        // Chapter Mastery Bars
        if (chapterStats.isNotEmpty()) {
            item {
                StudyArenaCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Chapter Progress", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        chapterStats.forEach { (title, subjectId, pct) ->
                            val color = Gamification.subjectColor(subjectId)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "$pct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = color
                                    )
                                }
                                AnimatedLinearProgress(
                                    progress = pct / 100f,
                                    height = 6.dp,
                                    brush = Brush.horizontalGradient(listOf(color, PrimaryViolet))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weak-Topic Detection Radar
        item {
            Text(
                "Topic Mastery Radar",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (weakTopics.isEmpty()) {
            item {
                StudyArenaCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = SecondaryCyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No topic data yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Complete a practice quiz to unlock weak-topic detection and personalized revision recommendations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(weakTopics, key = { it.id.ifBlank { "${it.subjectId}_${it.topicName}" } }) { topic ->
                val (statusLabel, statusColor) = Gamification.classifyTopic(topic.attemptedCount, topic.accuracyPct)
                StudyArenaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (statusLabel == "Needs Revision") Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                                contentDescription = statusLabel,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                topic.topicName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${topic.subjectId} · ${topic.attemptedCount} attempts · ${topic.accuracyPct}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPracticeTopic(topic.topicName, topic.subjectId) }
                                .testTag("practice_topic_${topic.topicName.lowercase().replace(" ", "_")}"),
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryViolet.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, PrimaryViolet.copy(alpha = 0.5f))
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Practice",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SecondaryCyan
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
private fun KpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    StudyArenaCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                style = StatDisplayMedium,
                color = accent
            )
        }
    }
}

@Composable
private fun LegendRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("$count", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

// ---------------- LEADERBOARD ----------------

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    profile: UserProfile,
    entries: List<LeaderboardEntry>,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler(onBack = onBack)

    val extra = StudyArenaColors.current
    val tabs = listOf("All Time", "Weekly", "My Rank")
    var selectedTab by remember { mutableStateOf("All Time") }

    val displayedEntries = remember(entries, selectedTab, currentUserId) {
        val sorted = entries.sortedByDescending { it.xp }
        when (selectedTab) {
            "Weekly" -> {
                val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
                sorted.filter { (it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoff }
            }
            "My Rank" -> {
                val idx = sorted.indexOfFirst { it.userId == currentUserId }
                if (idx == -1) emptyList()
                else {
                    val start = (idx - 2).coerceAtLeast(0)
                    val end = (idx + 3).coerceAtMost(sorted.size)
                    sorted.subList(start, end)
                }
            }
            else -> sorted
        }
    }

    val topThree = displayedEntries.take(3)
    val rest = if (displayedEntries.size > 3 && selectedTab != "My Rank") displayedEntries.drop(3) else displayedEntries

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboard_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Leaderboard", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Public rankings by total XP · Zero PII",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = RankGold, modifier = Modifier.size(26.dp))
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        label = {
                            Text(
                                tab,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryViolet.copy(alpha = 0.24f),
                            selectedLabelColor = SecondaryCyan,
                            containerColor = extra.cardBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extra.border,
                            selectedBorderColor = PrimaryViolet
                        ),
                        modifier = Modifier.height(48.dp).testTag("lb_tab_${tab.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        if (!profile.publicLeaderboard) {
            item {
                StudyArenaCard(borderColor = WarningAmber.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = WarningAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("You are hidden", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Enable Public Leaderboard in Settings to appear on global rankings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSettings),
                            color = PrimaryViolet.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Settings", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SecondaryCyan)
                            }
                        }
                    }
                }
            }
        }

        if (displayedEntries.isEmpty()) {
            item {
                StudyArenaCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = RankGold, modifier = Modifier.size(40.dp))
                        Text("No rankings yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Complete quizzes or win Arena battles to climb the leaderboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Top 3 Podium
            if (selectedTab != "My Rank" && topThree.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val second = topThree.getOrNull(1)
                        val first = topThree.getOrNull(0)
                        val third = topThree.getOrNull(2)

                        Box(modifier = Modifier.weight(1f)) {
                            if (second != null) PodiumSpot(second, 2, RankSilver, second.userId == currentUserId, heightDp = 112)
                        }
                        Box(modifier = Modifier.weight(1.1f)) {
                            if (first != null) PodiumSpot(first, 1, RankGold, first.userId == currentUserId, heightDp = 142)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (third != null) PodiumSpot(third, 3, RankBronze, third.userId == currentUserId, heightDp = 96)
                        }
                    }
                }
            }

            // Ranked List
            items(rest, key = { it.userId.ifBlank { it.username } }) { entry ->
                val globalIndex = entries.sortedByDescending { it.xp }.indexOfFirst { it.userId == entry.userId }
                val rankPos = if (globalIndex >= 0) globalIndex + 1 else 1
                val isCurrentUser = entry.userId == currentUserId

                StudyArenaCard(
                    containerColor = if (isCurrentUser) PrimaryViolet.copy(alpha = 0.16f) else extra.cardBg,
                    borderColor = if (isCurrentUser) SecondaryCyan else extra.border,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "#$rankPos",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isCurrentUser) SecondaryCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(34.dp)
                        )
                        AvatarBadge(entry.avatarId, size = 42.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isCurrentUser) "${entry.username} (You)" else entry.username,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "Lv.${entry.level} · ${entry.wins} wins · ${entry.totalQuizzes} quizzes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${entry.xp} XP",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SecondaryCyan
                            )
                            Text(
                                entry.rank,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumSpot(
    entry: LeaderboardEntry,
    position: Int,
    medalColor: Color,
    isCurrentUser: Boolean,
    heightDp: Int
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            AvatarBadge(entry.avatarId, size = if (position == 1) 60.dp else 48.dp)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(medalColor)
                    .border(2.dp, Color.Black.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$position",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BgMain
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            entry.username,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (isCurrentUser) SecondaryCyan else MaterialTheme.colorScheme.onSurface
        )
        Text(
            "${entry.xp} XP",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = medalColor
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp * 0.42f)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(medalColor.copy(alpha = 0.35f), PrimaryVioletDark.copy(alpha = 0.18f))
                    )
                )
                .border(1.dp, medalColor.copy(alpha = 0.45f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                entry.rank,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = medalColor
            )
        }
    }
}

// ---------------- SAVED QUESTIONS ----------------

@Composable
fun SavedQuestionsScreen(
    savedQuestions: List<SavedQuestion>,
    onBack: () -> Unit,
    onRemoveBookmark: (QuizQuestion) -> Unit,
    onPracticeSaved: (List<QuizQuestion>) -> Unit
) {
    BackHandler(onBack = onBack)

    val extra = StudyArenaColors.current
    var query by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val subjectFilters = listOf("All", "Physics", "Chemistry", "Mathematics", "Biology")

    val filtered = remember(savedQuestions, query, selectedSubject) {
        savedQuestions.filter { sq ->
            val matchesSubject = selectedSubject == "All" || sq.subjectId.equals(selectedSubject, ignoreCase = true)
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                sq.questionText.contains(q, ignoreCase = true) ||
                sq.chapterTitle.contains(q, ignoreCase = true) ||
                sq.topic.contains(q, ignoreCase = true)
            matchesSubject && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("saved_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Saved Questions", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${savedQuestions.size} bookmarked for revision",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = SecondaryCyan)
            }
        }

        // Search Box
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search questions, topics, or chapters") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SecondaryCyan,
                    unfocusedBorderColor = extra.border,
                    focusedContainerColor = extra.cardBg,
                    unfocusedContainerColor = extra.cardBg
                ),
                modifier = Modifier.fillMaxWidth().testTag("saved_search_input")
            )
        }

        // Subject Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjectFilters) { subject ->
                    val selected = subject == selectedSubject
                    FilterChip(
                        selected = selected,
                        onClick = { selectedSubject = subject },
                        label = { Text(subject) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryViolet.copy(alpha = 0.24f),
                            selectedLabelColor = SecondaryCyan,
                            containerColor = extra.cardBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extra.border,
                            selectedBorderColor = PrimaryViolet
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (filtered.isNotEmpty()) {
            item {
                GradientButton(
                    text = "Practice Saved (${filtered.size})",
                    icon = Icons.Rounded.PlayArrow,
                    testTag = "practice_saved_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onPracticeSaved(filtered.map { it.toDomainQuestion() })
                    }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                StudyArenaCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = SecondaryCyan,
                            modifier = Modifier.size(38.dp)
                        )
                        Text("No saved questions", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Tap the bookmark icon during any quiz or result review to save tricky questions here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.questionKey } }) { sq ->
                val itemKey = sq.id.ifBlank { sq.questionKey }
                val isExpanded = expandedId == itemKey
                val subjectColor = Gamification.subjectColor(sq.subjectId)

                StudyArenaCard(
                    onClick = { expandedId = if (isExpanded) null else itemKey }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = subjectColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        sq.subjectId,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = subjectColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    sq.topic.ifBlank { sq.chapterTitle },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onRemoveBookmark(sq.toDomainQuestion()) },
                                modifier = Modifier.testTag("remove_bookmark_$itemKey")
                            ) {
                                Icon(
                                    Icons.Rounded.BookmarkRemove,
                                    contentDescription = "Remove bookmark",
                                    tint = ErrorRed
                                )
                            }
                        }

                        Text(
                            sq.questionText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isExpanded) "Hide answer & explanation" else "Tap to reveal answer",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SecondaryCyan
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = SecondaryCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extra.elevatedSurface)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sq.options.forEachIndexed { idx, opt ->
                                    val isCorrect = idx == sq.correctAnswerIndex
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "${('A' + idx)}. $opt",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (sq.formula.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = PrimaryViolet.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            "Formula: ${sq.formula}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SecondaryCyan,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                if (sq.explanation.isNotBlank()) {
                                    Text(
                                        sq.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun SavedQuestion.toDomainQuestion(): QuizQuestion = QuizQuestion(
    id = questionKey.ifBlank { id },
    subjectId = subjectId,
    chapterId = "",
    chapterTitle = chapterTitle,
    topic = topic,
    difficulty = difficulty,
    text = questionText,
    options = options,
    correctAnswerIndex = correctAnswerIndex,
    explanation = explanation,
    formula = formula
)
