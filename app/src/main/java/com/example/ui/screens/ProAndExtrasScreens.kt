package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.NotificationPreferences
import com.example.model.SubscriptionRecord
import com.example.model.UserProfile
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.BattleDeepEnd
import com.example.ui.theme.BattleDeepMid
import com.example.ui.theme.BattleDeepStart
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.util.AchievementCardRenderer

// ---------------- STUDYARENA PRO (PREVIEW / SERVER-VERIFIED ONLY) ----------------

@Composable
fun StudyArenaProScreen(
    subscription: SubscriptionRecord?,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val extra = StudyArenaColors.current
    var selectedBilling by remember { mutableStateOf("annual") } // monthly or annual
    val isPro = subscription?.isProActive == true

    // Exact arithmetic: ₹99 × 12 = ₹1,188. ₹1,188 - ₹799 = ₹389 saved (33%)
    val annualFull = 99 * 12
    val annualPrice = 799
    val annualSavings = annualFull - annualPrice
    val annualPct = (annualSavings * 100) / annualFull

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("pro_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("StudyArena Pro", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(BattleDeepStart, BattleDeepMid, BattleDeepEnd)))
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pro_crown),
                        contentDescription = "StudyArena Pro Crown",
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        if (isPro) "PRO Active" else "Upgrade Your Prep",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = XpGold
                    )
                    Text(
                        "Expanded AI Tutor quotas, PDF quizzes, advanced mock insights & revision automation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Billing cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = { selectedBilling = "monthly" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = if (selectedBilling == "monthly") PrimaryViolet.copy(alpha = 0.22f) else extra.cardBg,
                    border = BorderStroke(1.5.dp, if (selectedBilling == "monthly") XpGold else extra.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Monthly", style = MaterialTheme.typography.labelLarge)
                        Text("₹99", style = StatDisplayMedium, color = Color.White)
                        Text("per month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    onClick = { selectedBilling = "annual" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = if (selectedBilling == "annual") XpGold.copy(alpha = 0.16f) else extra.cardBg,
                    border = BorderStroke(1.5.dp, if (selectedBilling == "annual") XpGold else extra.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Annual", style = MaterialTheme.typography.labelLarge, color = XpGold)
                        Text("₹799", style = StatDisplayMedium, color = XpGold)
                        Text(
                            "Save ₹$annualSavings/year ($annualPct%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SuccessGreen
                        )
                    }
                }
            }
        }

        // Honest Comparison Table
        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Free vs Pro Comparison", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    ComparisonRow("AI Tutor Doubts", "5 / day", "30 / day")
                    ComparisonRow("AI PDF Quizzes", "3 / month", "30 / month")
                    ComparisonRow("Mistake Notebook", "Included", "Included")
                    ComparisonRow("AI Flashcards & SRS", "Included", "Included")
                    ComparisonRow("1v1 Battle Arena", "Included", "Included")
                    ComparisonRow("Server Verification", "Signed-in", "Billing backend")
                }
            }
        }

        // Server-verified notice
        item {
            StudyArenaCard(borderColor = WarningAmber.copy(alpha = 0.55f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = WarningAmber)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Test / Preview Mode — Server-Verified Entitlements",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = WarningAmber
                        )
                        Text(
                            "Client-side Pro activation is disabled for security. Live ₹99/mo & ₹799/yr billing requires Google Play Billing or Razorpay webhook verification before production launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            GradientButton(
                text = if (isPro) "Pro Already Active" else "Preview Billing (${if (selectedBilling == "annual") "₹799/yr" else "₹99/mo"})",
                enabled = !isPro,
                onClick = {
                    onToast("Billing gateway not connected in preview build. No charge made.")
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "pro_preview_button"
            )
        }
    }
}

@Composable
private fun ComparisonRow(feature: String, freeVal: String, proVal: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(feature, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.3f))
        Text(freeVal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
        Text(proVal, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = XpGold, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
    }
}

// ---------------- SHAREABLE ACHIEVEMENT CARDS ----------------

@Composable
fun AchievementCardsScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedFormat by remember { mutableStateOf(AchievementCardRenderer.CardFormat.SQUARE) }

    val previewBitmap = remember(selectedFormat, profile.username, profile.rank, profile.level, profile.xp, profile.accuracyPct) {
        AchievementCardRenderer.renderBitmap(
            format = selectedFormat,
            username = profile.username,
            achievementTitle = "StudyArena Champion",
            scoreText = "${profile.xp} XP",
            accuracyPct = profile.accuracyPct,
            rankName = profile.rank,
            level = profile.level
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Share Achievement Card", style = MaterialTheme.typography.headlineSmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AchievementCardRenderer.CardFormat.entries.forEach { fmt ->
                FilterChip(
                    selected = selectedFormat == fmt,
                    onClick = { selectedFormat = fmt },
                    label = { Text(fmt.label, maxLines = 1) },
                    modifier = Modifier.height(44.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF080A18)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Generated achievement share card preview",
                modifier = Modifier.fillMaxSize().padding(12.dp),
                contentScale = ContentScale.Fit
            )
        }

        Text(
            "Zero personal email or private data is included on exported cards.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        GradientButton(
            text = "Share PNG Card",
            icon = Icons.Rounded.Share,
            onClick = {
                val res = AchievementCardRenderer.saveAndShareBitmap(
                    context = context,
                    bitmap = previewBitmap,
                    shareText = "I reached Level ${profile.level} (${profile.rank}) on StudyArena 2.0 with ${profile.accuracyPct}% accuracy!"
                )
                if (res.isFailure) onToast("Unable to export card right now.")
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "share_achievement_card_button"
        )
    }
}

// ---------------- SMART NOTIFICATION SETTINGS ----------------

@Composable
fun NotificationSettingsScreen(
    prefs: NotificationPreferences?,
    onBack: () -> Unit,
    onSavePrefs: (NotificationPreferences) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var state by remember(prefs) { mutableStateOf(prefs ?: NotificationPreferences()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            state = state.copy(pushEnabled = true)
            onSavePrefs(state)
        } else {
            state = state.copy(pushEnabled = false)
            onToast("Notification permission denied. You can enable it anytime in Android settings.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Smart Notifications", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            StudyArenaCard(borderColor = SecondaryCyan.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Study Reminders", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Opt-in alerts respecting quiet hours (${state.quietStartHour}:00–${state.quietEndHour}:00).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.pushEnabled,
                        onCheckedChange = { wantOn ->
                            if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    state = state.copy(pushEnabled = true)
                                    onSavePrefs(state)
                                }
                            } else {
                                state = state.copy(pushEnabled = wantOn)
                                onSavePrefs(state)
                            }
                        }
                    )
                }
            }
        }

        item {
            StudyArenaCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NotifToggle("Pause All Temporarily", state.pausedFlag) { state = state.copy(pausedFlag = it) }
                    NotifToggle("Revision Reminders", state.revisionReminders) { state = state.copy(revisionReminders = it) }
                    NotifToggle("Flashcards Due", state.flashcardsDue) { state = state.copy(flashcardsDue = it) }
                    NotifToggle("Mock Test Alerts", state.mockTestAlerts) { state = state.copy(mockTestAlerts = it) }
                    NotifToggle("Battle Challenges", state.battleChallenges) { state = state.copy(battleChallenges = it) }
                    NotifToggle("Achievement Alerts", state.achievementAlerts) { state = state.copy(achievementAlerts = it) }
                    NotifToggle("Daily Study Goal", state.dailyStudyReminder) { state = state.copy(dailyStudyReminder = it) }
                    NotifToggle("Disable Promotional Alerts", state.promotionalDisabled) { state = state.copy(promotionalDisabled = it) }
                }
            }
        }

        item {
            GradientButton(
                text = "Save Preferences",
                icon = Icons.Rounded.CheckCircle,
                onClick = { onSavePrefs(state) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NotifToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
