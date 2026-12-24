package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GradientButton
import com.example.ui.components.StudyArenaCard
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StudyArenaColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Gamification

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialUsername: String,
    onFinish: (username: String, avatarId: String, academicLevel: String, subjects: List<String>, dailyGoalMinutes: Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var username by remember { mutableStateOf(initialUsername.ifBlank { "Student" }) }
    var selectedAvatar by remember { mutableStateOf("avatar-01") }
    var academicLevel by remember { mutableStateOf("Class 12 / 2nd PUC") }
    var selectedSubjects by remember { mutableStateOf(setOf("Physics", "Chemistry", "Mathematics")) }
    var dailyGoal by remember { mutableIntStateOf(30) }
    var customMode by remember { mutableStateOf(false) }

    val totalSteps = 6
    val extra = StudyArenaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar with back & progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(onClick = { step -= 1 }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous step",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    AnimatedLinearProgress(progress = (step + 1).toFloat() / totalSteps.toFloat(), height = 8.dp)
                }
                Text(
                    text = "${step + 1}/$totalSteps",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryCyan
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 4 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 4 })
                },
                label = "onboarding_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Text("Choose your identity", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Pick a battle handle and avatar shown on leaderboards and 1v1 duels.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it.take(30) },
                                label = { Text("Username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_username"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryViolet,
                                    unfocusedBorderColor = extra.border,
                                    focusedContainerColor = extra.cardBg,
                                    unfocusedContainerColor = extra.cardBg
                                )
                            )
                            Text("Select Avatar", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                maxItemsInEachRow = 4
                            ) {
                                Gamification.avatars.forEach { av ->
                                    val chosen = av.id == selectedAvatar
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (chosen) PrimaryViolet.copy(alpha = 0.18f) else extra.cardBg)
                                            .border(
                                                width = if (chosen) 2.dp else 1.dp,
                                                color = if (chosen) SecondaryCyan else extra.border,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable { selectedAvatar = av.id }
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AvatarBadge(av.id, size = 50.dp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(av.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text("Your academic level", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "We tailor chapter priorities and difficulty around your current stage.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val levels = listOf(
                                "Class 11 / 1st PUC" to "Build rock-solid fundamentals for KCET",
                                "Class 12 / 2nd PUC" to "Board + KCET high-weightage mastery",
                                "Exam preparation" to "Full-speed revision, battles & mock practice"
                            )
                            levels.forEach { (title, sub) ->
                                val selected = academicLevel == title
                                StudyArenaCard(
                                    onClick = { academicLevel = title },
                                    borderColor = if (selected) SecondaryCyan else extra.border,
                                    containerColor = if (selected) PrimaryViolet.copy(alpha = 0.14f) else extra.cardBg
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = if (selected) SecondaryCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, style = MaterialTheme.typography.titleMedium)
                                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = SecondaryCyan)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text("Target examination", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Version 1.0 is focused on KCET preparation. More competitive tracks are coming soon.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StudyArenaCard(
                                borderColor = SecondaryCyan,
                                containerColor = PrimaryViolet.copy(alpha = 0.18f)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(PrimaryViolet),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("KCET", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("KCET — Active", style = MaterialTheme.typography.titleMedium)
                                        Text("Karnataka Common Entrance Test (PCMB)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = SuccessGreen)
                                }
                            }
                            listOf("JEE Main & Advanced", "NEET UG").forEach { upcoming ->
                                StudyArenaCard(
                                    containerColor = extra.secondaryBg,
                                    borderColor = extra.border.copy(alpha = 0.6f)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(upcoming, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Upcoming syllabus expansion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = WarningAmber.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                "Coming Soon",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = WarningAmber,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text("Select your subjects", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Choose at least one subject to personalize your dashboard and weak-topic tracking.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val subjectDefs = listOf(
                                "Physics" to "Mechanics, Electrostatics, Ray Optics",
                                "Chemistry" to "Physical, Inorganic & Organic Chemistry",
                                "Mathematics" to "Calculus, Matrices, Vectors & Probability",
                                "Biology" to "Cell Biology, Physiology, Genetics & Ecology"
                            )
                            subjectDefs.forEach { (name, desc) ->
                                val selected = name in selectedSubjects
                                val sColor = Gamification.subjectColor(name)
                                StudyArenaCard(
                                    onClick = {
                                        selectedSubjects = if (selected && selectedSubjects.size > 1) selectedSubjects - name
                                        else selectedSubjects + name
                                    },
                                    borderColor = if (selected) sColor else extra.border,
                                    containerColor = if (selected) sColor.copy(alpha = 0.14f) else extra.cardBg
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(sColor)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(name, style = MaterialTheme.typography.titleMedium)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = sColor)
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            Text("Daily study target", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Hit your daily ring to earn +50 bonus XP and unlock the Consistent Learner badge.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val presets = listOf(15, 30, 45, 60)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                presets.forEach { mins ->
                                    val selected = !customMode && dailyGoal == mins
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                customMode = false
                                                dailyGoal = mins
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) PrimaryViolet else extra.cardBg,
                                        border = BorderStroke(1.dp, if (selected) SecondaryCyan else extra.border)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "${mins}m",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            StudyArenaCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SecondaryCyan)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Custom target: $dailyGoal minutes / day", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Slider(
                                        value = dailyGoal.toFloat(),
                                        onValueChange = {
                                            customMode = true
                                            dailyGoal = it.toInt()
                                        },
                                        valueRange = 10f..120f,
                                        steps = 21,
                                        colors = SliderDefaults.colors(
                                            thumbColor = SecondaryCyan,
                                            activeTrackColor = PrimaryViolet
                                        )
                                    )
                                }
                            }
                        }

                        5 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AvatarBadge(selectedAvatar, size = 84.dp)
                                Text(
                                    text = "Ready to conquer, ${username.ifBlank { "Student" }}!",
                                    style = MaterialTheme.typography.displayMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "Your personalized KCET dashboard is configured and saved to your account.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                StudyArenaCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SummaryRow("Academic Level", academicLevel)
                                        SummaryRow("Target Exam", "KCET")
                                        SummaryRow("Subjects", selectedSubjects.joinToString(", "))
                                        SummaryRow("Daily Target", "$dailyGoal minutes / day")
                                        SummaryRow("Starting Rank", "Bronze · Level 1")
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            GradientButton(
                text = if (step < totalSteps - 1) "Continue" else "Enter StudyArena",
                icon = if (step < totalSteps - 1) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.RocketLaunch,
                enabled = if (step == 0) username.isNotBlank() else true,
                onClick = {
                    if (step < totalSteps - 1) {
                        step += 1
                    } else {
                        onFinish(username.trim(), selectedAvatar, academicLevel, selectedSubjects.toList(), dailyGoal)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_next_button"
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}
