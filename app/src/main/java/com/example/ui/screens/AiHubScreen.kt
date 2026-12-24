package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GradientButton
import com.example.ui.components.NeonAiOrb
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.BattleDeepEnd
import com.example.ui.theme.BattleDeepMid
import com.example.ui.theme.BattleDeepStart
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold

@Composable
fun AiHubScreen(
    targetExam: String,
    doubtsUsedToday: Int,
    doubtsDailyLimit: Int,
    quizzesUsedMonth: Int,
    quizzesMonthlyLimit: Int,
    pendingMistakesCount: Int,
    dueFlashcardsCount: Int,
    pendingTasksToday: Int,
    isPro: Boolean,
    onOpenTutor: () -> Unit,
    onOpenPdfQuiz: () -> Unit,
    onOpenRevisionPlanner: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenPro: () -> Unit
) {
    val extra = StudyArenaColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("AI Hub", style = MaterialTheme.typography.displayMedium)
                    Text(
                        "StudyArena 2.0 · Intelligent study workspace",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPro) XpGold.copy(alpha = 0.16f) else PrimaryViolet.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, if (isPro) XpGold.copy(alpha = 0.55f) else PrimaryViolet.copy(alpha = 0.45f)),
                    onClick = onOpenPro,
                    modifier = Modifier.testTag("ai_hub_pro_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = "StudyArena Plan",
                            tint = if (isPro) XpGold else NeonPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (isPro) "PRO" else "Free",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isPro) XpGold else Color.White
                        )
                    }
                }
            }
        }

        // Featured Hero: StudyArena AI
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(BattleDeepStart, BattleDeepMid, BattleDeepEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NeonAiOrb(size = 58.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "StudyArena AI Tutor",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                "Solve doubts, upload question photos, or ask in English, Kannada & Hindi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuotaPill(
                            label = "Doubts today",
                            value = "$doubtsUsedToday / $doubtsDailyLimit",
                            accent = SecondaryCyan,
                            modifier = Modifier.weight(1f)
                        )
                        QuotaPill(
                            label = "PDF quizzes / mo",
                            value = "$quizzesUsedMonth / $quizzesMonthlyLimit",
                            accent = NeonPink,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GradientButton(
                        text = "Ask StudyArena AI",
                        icon = Icons.Rounded.Psychology,
                        onClick = onOpenTutor,
                        testTag = "ai_hub_open_tutor",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2x3 Module Cards Grid
        item {
            Text(
                "AI & Smart Study Modules ($targetExam)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AiHubModuleCard(
                        title = "StudyArena AI",
                        subtitle = "Doubt & photo solver",
                        badge = "EN · KN · HI",
                        icon = Icons.Rounded.Psychology,
                        accent = SecondaryCyan,
                        onClick = onOpenTutor,
                        testTag = "ai_module_tutor",
                        modifier = Modifier.weight(1f)
                    )
                    AiHubModuleCard(
                        title = "PDF Quiz Maker",
                        subtitle = "Notes & PDF to MCQs",
                        badge = "$quizzesUsedMonth/$quizzesMonthlyLimit used",
                        icon = Icons.Rounded.Description,
                        accent = NeonPurple,
                        onClick = onOpenPdfQuiz,
                        testTag = "ai_module_pdf_quiz",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AiHubModuleCard(
                        title = "Revision Planner",
                        subtitle = "Exam schedule & breaks",
                        badge = if (pendingTasksToday > 0) "$pendingTasksToday today" else "Build plan",
                        icon = Icons.Rounded.CalendarMonth,
                        accent = SuccessGreen,
                        onClick = onOpenRevisionPlanner,
                        testTag = "ai_module_revision",
                        modifier = Modifier.weight(1f)
                    )
                    AiHubModuleCard(
                        title = "AI Flashcards",
                        subtitle = "3D flip & SRS decks",
                        badge = if (dueFlashcardsCount > 0) "$dueFlashcardsCount due" else "Create deck",
                        icon = Icons.Rounded.Style,
                        accent = NeonPink,
                        onClick = onOpenFlashcards,
                        testTag = "ai_module_flashcards",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AiHubModuleCard(
                        title = "Mistake Notebook",
                        subtitle = "Auto-saved wrong Qs",
                        badge = if (pendingMistakesCount > 0) "$pendingMistakesCount pending" else "Clean slate",
                        icon = Icons.Rounded.MenuBook,
                        accent = WarningAmber,
                        onClick = onOpenMistakes,
                        testTag = "ai_module_mistakes",
                        modifier = Modifier.weight(1f)
                    )
                    AiHubModuleCard(
                        title = "AI Insights",
                        subtitle = "Grounded study tips",
                        badge = "Analytics",
                        icon = Icons.Rounded.Insights,
                        accent = PrimaryViolet,
                        onClick = onOpenInsights,
                        testTag = "ai_module_insights",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pro Banner
        item {
            StudyArenaCard(
                onClick = onOpenPro,
                containerColor = extra.secondaryBg,
                borderColor = XpGold.copy(alpha = 0.45f),
                modifier = Modifier.testTag("ai_hub_pro_banner")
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
                            .background(XpGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = XpGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isPro) "StudyArena Pro Active" else "Explore StudyArena Pro",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = XpGold
                        )
                        Text(
                            "Compare Free vs Pro limits — ₹99/mo or ₹799/yr (preview entitlement mode).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open Pro", tint = XpGold)
                }
            }
        }
    }
}

@Composable
private fun QuotaPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun AiHubModuleCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    StudyArenaCard(
        modifier = modifier
            .height(142.dp)
            .testTag(testTag),
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.42f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
