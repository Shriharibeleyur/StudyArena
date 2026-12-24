package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminRole
import com.example.model.UserProfile
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AvatarBadge
import com.example.ui.components.HexLevelBadge
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.RankBadge
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.BattleDeepEnd
import com.example.ui.theme.BattleDeepMid
import com.example.ui.theme.BattleDeepStart
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.RankGold
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplaySmall
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.AuthBannerType
import com.example.ui.auth.AuthInlineBanner
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.AuthVerificationCoordinator
import com.example.ui.auth.PasswordStrengthMeter
import com.example.ui.auth.StudyArenaAuthService
import com.example.ui.auth.hasPasswordProvider
import com.example.ui.auth.isGoogleOnlyAccount
import com.example.ui.auth.providerSummaryLabel
import com.example.util.Gamification
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// ---------------- PROFILE SCREEN ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    onUpdateProfile: (Map<String, Any>, String?) -> Unit,
    onOpenSavedQuestions: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    isPro: Boolean = false,
    onOpenExams: (() -> Unit)? = null,
    onOpenShareCards: (() -> Unit)? = null,
    onOpenNotifications: (() -> Unit)? = null,
    onOpenPro: (() -> Unit)? = null
) {
    val extra = StudyArenaColors.current
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showEditAcademicDialog by remember { mutableStateOf(false) }
    var dailyGoalDraft by remember(profile.dailyGoalMinutes) { mutableIntStateOf(profile.dailyGoalMinutes) }

    val unlockedSet = remember(profile.unlockedAchievements) { profile.unlockedAchievements.toSet() }
    val allSubjects = listOf("Physics", "Chemistry", "Mathematics", "Biology")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Profile", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_icon")) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }

        // Identity Card with Neon Arena purple gradient cover & hex level badge
        item {
            StudyArenaCard(
                contentPadding = PaddingValues(0.dp),
                borderColor = NeonPurple.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(BattleDeepStart, BattleDeepMid, BattleDeepEnd)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        HexLevelBadge(
                            level = profile.level,
                            size = 44.dp,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clickable { showAvatarDialog = true }
                                .testTag("edit_avatar_button"),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            AvatarBadge(profile.avatarId, size = 84.dp, borderColor = NeonPurple)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryViolet)
                                    .border(2.dp, extra.cardBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Change avatar", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(profile.username, style = MaterialTheme.typography.headlineSmall)
                            IconButton(
                                onClick = { showEditNameDialog = true },
                                modifier = Modifier.testTag("edit_username_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit username", tint = NeonPurple, modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RankBadge(profile.rank)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isPro) XpGold.copy(alpha = 0.16f) else PrimaryViolet.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, if (isPro) XpGold else PrimaryViolet.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    if (isPro) "PRO" else "FREE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPro) XpGold else SecondaryCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            "${profile.academicLevel} · Target: ${profile.targetExam}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Level ${profile.level}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = NeonPurple
                                )
                                Text(
                                    "${profile.xp} XP",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = XpGold
                                )
                            }
                            AnimatedLinearProgress(
                                progress = Gamification.levelProgress(profile.xp),
                                height = 10.dp,
                                brush = Brush.horizontalGradient(listOf(PrimaryViolet, NeonPink))
                            )
                            Text(
                                "${Gamification.xpToNextLevel(profile.xp)} XP to Level ${profile.level + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Core Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatTile("Quizzes", "${profile.totalQuizzes}", PrimaryViolet, Modifier.weight(1f))
                ProfileStatTile("Battles", "${profile.totalBattles}", SecondaryCyan, Modifier.weight(1f))
                ProfileStatTile("Win %", "${profile.winRatePct}%", RankGold, Modifier.weight(1f))
                ProfileStatTile("Acc.", "${profile.accuracyPct}%", SuccessGreen, Modifier.weight(1f))
            }
        }

        // Academic Level & Subjects
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Study Focus", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        TextButton(onClick = { showEditAcademicDialog = true }) {
                            Text("Edit Level", color = SecondaryCyan)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allSubjects.forEach { subject ->
                            val selected = profile.subjects.any { it.equals(subject, ignoreCase = true) }
                            val color = Gamification.subjectColor(subject)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected && profile.subjects.size > 1) {
                                        profile.subjects.filterNot { it.equals(subject, ignoreCase = true) }
                                    } else if (!selected) {
                                        (profile.subjects + subject).distinct()
                                    } else profile.subjects
                                    onUpdateProfile(mapOf("subjects" to updated), "Subjects updated")
                                },
                                label = { Text(subject) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = color.copy(alpha = 0.22f),
                                    selectedLabelColor = color,
                                    containerColor = extra.elevatedSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = extra.border,
                                    selectedBorderColor = color
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Daily Goal Slider
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Study Goal", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "$dailyGoalDraft min / day",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = SecondaryCyan
                        )
                    }
                    Slider(
                        value = dailyGoalDraft.toFloat(),
                        onValueChange = { dailyGoalDraft = ((it / 5f).toInt() * 5).coerceIn(10, 120) },
                        onValueChangeFinished = {
                            onUpdateProfile(mapOf("dailyGoalMinutes" to dailyGoalDraft), "Daily goal set to $dailyGoalDraft min")
                        },
                        valueRange = 10f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = SecondaryCyan,
                            activeTrackColor = PrimaryViolet,
                            inactiveTrackColor = extra.elevatedSurface
                        ),
                        modifier = Modifier.testTag("profile_daily_goal_slider")
                    )
                }
            }
        }

        // Achievements Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Achievements", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${unlockedSet.size}/${Gamification.achievements.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SecondaryCyan
                    )
                }
                Gamification.achievements.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { badge ->
                            val unlocked = badge.id in unlockedSet
                            StudyArenaCard(
                                modifier = Modifier.weight(1f).alpha(if (unlocked) 1f else 0.58f),
                                borderColor = if (unlocked) badge.color.copy(alpha = 0.6f) else extra.border,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (unlocked) badge.color.copy(alpha = 0.22f)
                                                else extra.elevatedSurface
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (unlocked) badge.icon else Icons.Rounded.Lock,
                                            contentDescription = badge.title,
                                            tint = if (unlocked) badge.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        badge.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        badge.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Navigation Links
        item {
            StudyArenaCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    onOpenExams?.let { ProfileMenuRow("Target Exams", "KCET, JEE, NEET, PUC & CBSE", Icons.Rounded.School, SecondaryCyan, it, "profile_open_exams") }
                    onOpenShareCards?.let { ProfileMenuRow("Share Achievement Card", "Export PNG card for WhatsApp/Instagram", Icons.Rounded.Share, NeonPink, it, "profile_open_share_cards") }
                    onOpenNotifications?.let { ProfileMenuRow("Smart Notifications", "Reminders, quiet hours & toggles", Icons.Rounded.Notifications, WarningAmber, it, "profile_open_notifications") }
                    onOpenPro?.let { ProfileMenuRow("StudyArena Pro", "Compare Free vs Pro plans (₹99/mo)", Icons.Rounded.WorkspacePremium, XpGold, it, "profile_open_pro") }
                    ProfileMenuRow("Saved Questions", "Review bookmarked MCQs", Icons.Rounded.Bookmark, SecondaryCyan, onOpenSavedQuestions, "profile_open_saved")
                    ProfileMenuRow("Performance Analytics", "Accuracy trends & weak topics", Icons.Rounded.Insights, PrimaryViolet, onOpenPerformance, "profile_open_performance")
                    ProfileMenuRow("Leaderboard", "See top KCET challengers", Icons.Rounded.Leaderboard, RankGold, onOpenLeaderboard, "profile_open_leaderboard")
                    ProfileMenuRow("Settings", "Theme, privacy & account", Icons.Rounded.Settings, MaterialTheme.colorScheme.onSurface, onOpenSettings, "profile_open_settings")
                }
            }
        }

        // Logout Button
        item {
            OutlineActionButton(
                text = "Log Out",
                icon = Icons.AutoMirrored.Rounded.Logout,
                accentColor = ErrorRed,
                testTag = "profile_logout_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = onLogout
            )
        }
    }

    if (showAvatarDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarDialog = false },
            title = { Text("Choose Avatar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Gamification.avatars.chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { avatar ->
                                val isSelected = avatar.id == profile.avatarId
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onUpdateProfile(mapOf("avatarId" to avatar.id), "Avatar updated")
                                            showAvatarDialog = false
                                        }
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        modifier = if (isSelected) {
                                            Modifier.border(2.5.dp, SecondaryCyan, CircleShape).padding(2.dp)
                                        } else Modifier
                                    ) {
                                        AvatarBadge(avatar.id, size = 46.dp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(avatar.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarDialog = false }) { Text("Close") }
            }
        )
    }

    if (showEditNameDialog) {
        var nameDraft by remember { mutableStateOf(profile.username) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Username") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 24) nameDraft = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("username_edit_field")
                )
            },
            confirmButton = {
                Button(
                    enabled = nameDraft.trim().length >= 2,
                    onClick = {
                        onUpdateProfile(mapOf("username" to nameDraft.trim()), "Username updated")
                        showEditNameDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditAcademicDialog) {
        val levels = listOf("Class 11 / 1st PUC", "Class 12 / 2nd PUC", "KCET Repeater")
        var selected by remember { mutableStateOf(profile.academicLevel) }
        AlertDialog(
            onDismissRequest = { showEditAcademicDialog = false },
            title = { Text("Academic Level") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    levels.forEach { lvl ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selected = lvl },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected == lvl) PrimaryViolet.copy(alpha = 0.22f) else extra.elevatedSurface,
                            border = BorderStroke(1.dp, if (selected == lvl) SecondaryCyan else extra.border)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                                Text(lvl, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(mapOf("academicLevel" to selected), "Academic level updated")
                        showEditAcademicDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditAcademicDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    StudyArenaCard(modifier = modifier, contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = StatDisplaySmall, color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ProfileMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------- SETTINGS SCREEN ----------------

@Composable
fun SettingsScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onUpdateProfile: (Map<String, Any>, String?) -> Unit,
    onSubmitReport: (category: String, refId: String, description: String) -> Unit,
    onDeleteAllAiQuizzes: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onLogout: () -> Unit,
    onOpenAdminPanel: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val extra = StudyArenaColors.current
    val scope = rememberCoroutineScope()
    val sessionState by AuthVerificationCoordinator.sessionState.collectAsStateWithLifecycle()
    val currentUser = sessionState.currentUser ?: Firebase.auth.currentUser
    val userEmail = sessionState.email ?: currentUser?.email.orEmpty()
    val isEmailVerified = sessionState.emailVerified || (currentUser?.isEmailVerified == true)
    val hasPwdProvider = remember(currentUser, sessionState.hasPasswordProvider) {
        sessionState.hasPasswordProvider || hasPasswordProvider(currentUser)
    }
    val isGoogleOnly = remember(currentUser) { isGoogleOnlyAccount(currentUser) }
    val providerLabel = remember(currentUser) { providerSummaryLabel(currentUser) }

    var verifiedAdminRole by remember(currentUser?.uid) { mutableStateOf(AdminRole.NONE) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteAiDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var securityBanner by remember { mutableStateOf<Pair<String, AuthBannerType>?>(null) }
    var resetCooldownSec by remember { mutableIntStateOf(0) }
    var isSendingReset by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser?.uid, onOpenAdminPanel != null) {
        verifiedAdminRole = if (currentUser == null || onOpenAdminPanel == null) {
            AdminRole.NONE
        } else {
            try {
                val tokenResult = currentUser.getIdToken(true).await()
                val role = AdminRole.fromClaims(tokenResult.claims)
                AuthVerificationCoordinator.updateAdminClaimState(currentUser.uid, role.isAuthorized)
                role
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AdminRole.NONE
            }
        }
    }

    LaunchedEffect(resetCooldownSec) {
        if (resetCooldownSec > 0) {
            delay(1000L)
            resetCooldownSec -= 1
        }
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
            }
        }

        // Appearance & Experience
        item {
            Text("Experience", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
            Spacer(modifier = Modifier.height(6.dp))
            StudyArenaCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    SettingsToggleRow(
                        title = "Dark Theme",
                        subtitle = "Deep navy arena palette",
                        icon = Icons.Rounded.DarkMode,
                        checked = profile.darkTheme,
                        testTag = "toggle_dark_theme",
                        onCheckedChange = { onUpdateProfile(mapOf("darkTheme" to it), null) }
                    )
                    SettingsToggleRow(
                        title = "Notifications",
                        subtitle = "Daily goals & battle alerts",
                        icon = Icons.Rounded.Notifications,
                        checked = profile.notificationsEnabled,
                        testTag = "toggle_notifications",
                        onCheckedChange = { onUpdateProfile(mapOf("notificationsEnabled" to it), null) }
                    )
                    SettingsToggleRow(
                        title = "Reduced Motion",
                        subtitle = "Simplify screen animations",
                        icon = Icons.Rounded.MotionPhotosOff,
                        checked = profile.reducedMotion,
                        testTag = "toggle_reduced_motion",
                        onCheckedChange = { onUpdateProfile(mapOf("reducedMotion" to it), null) }
                    )
                    SettingsToggleRow(
                        title = "Public Leaderboard",
                        subtitle = "Display avatar, username & XP publicly",
                        icon = Icons.Rounded.Public,
                        checked = profile.publicLeaderboard,
                        testTag = "toggle_public_leaderboard",
                        onCheckedChange = { onUpdateProfile(mapOf("publicLeaderboard" to it), if (it) "Added to public leaderboard" else "Hidden from leaderboard") }
                    )
                }
            }
        }

        // Security & Authentication
        item {
            Text("Security", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
            Spacer(modifier = Modifier.height(6.dp))
            StudyArenaCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryViolet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userEmail.ifBlank { "Signed-in account" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Sign-in method: $providerLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isEmailVerified) SuccessGreen.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (isEmailVerified) SuccessGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEmailVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.MarkEmailRead,
                                    contentDescription = null,
                                    tint = if (isEmailVerified) SuccessGreen else WarningAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isEmailVerified) "Verified" else "Unverified",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isEmailVerified) SuccessGreen else WarningAmber
                                )
                            }
                        }
                    }

                    securityBanner?.let { (msg, type) ->
                        AuthInlineBanner(message = msg, type = type)
                    }

                    if (hasPwdProvider) {
                        ProfileMenuRow(
                            title = "Change Password",
                            subtitle = "Reauthenticate with current password to update",
                            icon = Icons.Rounded.Key,
                            tint = NeonPurple,
                            onClick = {
                                securityBanner = null
                                showChangePasswordDialog = true
                            },
                            testTag = "settings_change_password"
                        )
                        ProfileMenuRow(
                            title = if (resetCooldownSec > 0) "Reset Email Sent (${resetCooldownSec}s)" else "Send Password Reset Email",
                            subtitle = "Send a secure Firebase reset link to your email",
                            icon = Icons.Rounded.MarkEmailRead,
                            tint = SecondaryCyan,
                            onClick = {
                                if (isSendingReset || resetCooldownSec > 0 || userEmail.isBlank()) return@ProfileMenuRow
                                isSendingReset = true
                                scope.launch {
                                    val res = StudyArenaAuthService.sendPasswordReset(userEmail)
                                    isSendingReset = false
                                    res.onSuccess {
                                        resetCooldownSec = AuthValidation.RESEND_COOLDOWN_SECONDS
                                        securityBanner = "If an account exists with this email address, you will receive a password reset link." to AuthBannerType.SUCCESS
                                    }.onFailure { err ->
                                        securityBanner = (err.message ?: "Unable to send reset email right now.") to AuthBannerType.ERROR
                                    }
                                }
                            },
                            testTag = "settings_send_reset_email"
                        )
                    } else if (isGoogleOnly) {
                        AuthInlineBanner(
                            message = "Your account signs in with Google. Manage your password directly in your Google Account settings — no StudyArena password is required.",
                            type = AuthBannerType.INFO
                        )
                    }
                }
            }
        }

        // Verified Administrator Access (strictly hidden from ordinary students)
        if (onOpenAdminPanel != null && verifiedAdminRole.isAuthorized) {
            item {
                Text("Administration", style = MaterialTheme.typography.labelLarge, color = NeonPurple)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onOpenAdminPanel,
                    shape = RoundedCornerShape(16.dp),
                    color = PrimaryViolet.copy(alpha = 0.12f),
                    border = BorderStroke(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                PrimaryViolet.copy(alpha = 0.85f),
                                NeonPurple.copy(alpha = 0.7f),
                                SecondaryCyan.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("settings_admin_panel_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryViolet.copy(alpha = 0.22f))
                                .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Admin Panel",
                                tint = NeonPurple,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Panel",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Verified ${verifiedAdminRole.label} · Open dashboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Navigate to Admin Panel",
                            tint = NeonPurple
                        )
                    }
                }
            }
        }

        // Support
        item {
            Text("Support", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
            Spacer(modifier = Modifier.height(6.dp))
            StudyArenaCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    ProfileMenuRow(
                        "Help & Support",
                        "How StudyArena, AI Quizzes & 1v1 Battles work",
                        Icons.Rounded.HelpOutline,
                        SecondaryCyan,
                        { showHelpDialog = true },
                        "settings_help"
                    )
                    ProfileMenuRow(
                        "Report a Problem",
                        "Flag a question, bug, or battle issue",
                        Icons.Rounded.ReportProblem,
                        WarningAmber,
                        { showReportDialog = true },
                        "settings_report"
                    )
                }
            }
        }

        // Privacy & Data
        item {
            Text("Privacy & Data", style = MaterialTheme.typography.labelLarge, color = ErrorRed)
            Spacer(modifier = Modifier.height(6.dp))
            StudyArenaCard(contentPadding = PaddingValues(vertical = 4.dp), borderColor = ErrorRed.copy(alpha = 0.35f)) {
                Column {
                    ProfileMenuRow(
                        "Delete All AI Quizzes",
                        "Permanently remove your generated PDF/notes quizzes",
                        Icons.Rounded.DeleteSweep,
                        WarningAmber,
                        { showDeleteAiDialog = true },
                        "settings_delete_ai"
                    )
                    ProfileMenuRow(
                        "Delete Account Data",
                        "Erase profile, attempts, saved questions & sign out",
                        Icons.Rounded.DeleteForever,
                        ErrorRed,
                        { showDeleteAccountDialog = true },
                        "settings_delete_account"
                    )
                }
            }
        }

        item {
            OutlineActionButton(
                text = "Log Out",
                icon = Icons.AutoMirrored.Rounded.Logout,
                accentColor = ErrorRed,
                testTag = "settings_logout_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = onLogout
            )
        }

        item {
            Text(
                "StudyArena · Study. Battle. Conquer.\nKCET Exam Prep · Built with Jetpack Compose & Firebase",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Support") },
            text = {
                Text(
                    "• Practice Mode gives immediate explanations after every answer.\n" +
                        "• Timed Mode mirrors KCET exam pacing and scores at submission.\n" +
                        "• AI Quiz accepts PDFs up to 10 MB or pasted notes, saved privately to your account.\n" +
                        "• 1v1 Battle Rooms synchronize live via room code or WhatsApp invite link.\n" +
                        "• Public leaderboards only share your display name, avatar, rank, and XP — never your email."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Got it") }
            }
        )
    }

    if (showReportDialog) {
        var description by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report a Problem") },
            text = {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe the issue") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("report_problem_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = description.trim().length >= 5,
                    onClick = {
                        onSubmitReport("app_issue", "settings", description.trim())
                        showReportDialog = false
                    }
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAiDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAiDialog = false },
            title = { Text("Delete All AI Quizzes?") },
            text = { Text("This permanently deletes all quizzes you generated from PDFs or notes. Your practice history and XP will remain intact.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    onClick = {
                        onDeleteAllAiQuizzes()
                        showDeleteAiDialog = false
                    }
                ) { Text("Delete All", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAiDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account Data?") },
            text = { Text("This will erase your StudyArena profile, leaderboard entry, quiz attempts, saved questions, topic stats, and AI quizzes, then sign you out.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccountData()
                    }
                ) { Text("Erase & Sign Out", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showChangePasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var showCurrent by remember { mutableStateOf(false) }
        var showNew by remember { mutableStateOf(false) }
        var showConfirm by remember { mutableStateOf(false) }
        var dialogError by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }
        val eval = remember(newPwd) { AuthValidation.evaluatePassword(newPwd) }

        AlertDialog(
            onDismissRequest = { if (!saving) showChangePasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!dialogError.isNullOrBlank()) {
                        AuthInlineBanner(message = dialogError!!, type = AuthBannerType.ERROR)
                    }
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it; dialogError = null },
                        label = { Text("Current password") },
                        singleLine = true,
                        enabled = !saving,
                        visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCurrent = !showCurrent }) {
                                Icon(
                                    if (showCurrent) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showCurrent) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("change_pwd_current_input")
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; dialogError = null },
                        label = { Text("New password") },
                        singleLine = true,
                        enabled = !saving,
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNew = !showNew }) {
                                Icon(
                                    if (showNew) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showNew) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("change_pwd_new_input")
                    )
                    PasswordStrengthMeter(evaluation = eval)
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; dialogError = null },
                        label = { Text("Confirm new password") },
                        singleLine = true,
                        enabled = !saving,
                        visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showConfirm = !showConfirm }) {
                                Icon(
                                    if (showConfirm) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showConfirm) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("change_pwd_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !saving,
                    onClick = {
                        when {
                            currentPwd.isEmpty() -> dialogError = "Please enter your current password."
                            !eval.isValid -> dialogError = "Your password does not meet the requirements."
                            !AuthValidation.passwordsMatch(newPwd, confirmPwd) -> dialogError = "Both passwords must match."
                            currentPwd == newPwd -> dialogError = "Choose a new password different from your current password."
                            else -> {
                                saving = true
                                dialogError = null
                                scope.launch {
                                    val res = StudyArenaAuthService.reauthenticateAndUpdatePassword(currentPwd, newPwd)
                                    saving = false
                                    res.onSuccess {
                                        currentPwd = ""
                                        newPwd = ""
                                        confirmPwd = ""
                                        showChangePasswordDialog = false
                                        securityBanner = "Your password has been updated successfully." to AuthBannerType.SUCCESS
                                    }.onFailure { err ->
                                        dialogError = err.message ?: "Unable to update password. Please try again."
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("change_pwd_submit_button")
                ) {
                    Text(if (saving) "Updating..." else "Update Password")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { showChangePasswordDialog = false }
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PrimaryViolet.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryViolet,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}
