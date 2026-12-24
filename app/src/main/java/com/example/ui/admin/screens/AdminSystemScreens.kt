package com.example.ui.admin.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AdminActivityLog
import com.example.model.AdminProfile
import com.example.model.AdminRole
import com.example.model.ContentReportRecord
import com.example.model.DefaultFeatureCatalog
import com.example.model.FeatureFlagConfig
import com.example.model.NotificationCampaign
import com.example.model.SystemSettingsDoc
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminConfirmDialog
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminRoleBadge
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.util.AdminFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminNotificationsScreen(
    role: AdminRole,
    campaigns: List<NotificationCampaign>,
    onSaveCampaign: (NotificationCampaign) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var targetExam by remember { mutableStateOf("ALL") }
    var targetMembership by remember { mutableStateOf("ALL") }
    var type by remember { mutableStateOf("STUDY_REMINDER") }
    var respectQuiet by remember { mutableStateOf(true) }
    var confirmSchedule by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (role.canManageNotifications) {
            item {
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Create Announcement Campaign", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        OutlinedTextField(title, { title = it }, label = { Text("Notification Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(message, { message = it }, label = { Text("Message Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (listOf("ALL") + DefaultFeatureCatalog.examNames.take(4)).forEach { ex ->
                                FilterChip(selected = targetExam == ex, onClick = { targetExam = ex }, label = { Text(ex) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL", "FREE", "PRO").forEach { m ->
                                FilterChip(selected = targetMembership == m, onClick = { targetMembership = m }, label = { Text(m) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Respect student preferences & quiet hours", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Switch(checked = respectQuiet, onCheckedChange = { respectQuiet = it })
                        }
                        if (title.isNotBlank() || message.isNotBlank()) {
                            AdminCard(borderColor = SecondaryCyan.copy(alpha = 0.5f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                                    Text(title.ifBlank { "Title" }, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark)
                                    Text(message.ifBlank { "Message..." }, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onSaveCampaign(NotificationCampaign(title = title, message = message, targetExam = targetExam, targetMembership = targetMembership, notificationType = type, status = "DRAFT", respectQuietHoursFlag = respectQuiet))
                                    title = ""; message = ""
                                },
                                enabled = title.isNotBlank() && message.isNotBlank()
                            ) { Text("Save Draft") }
                            Button(
                                onClick = { confirmSchedule = true },
                                enabled = title.isNotBlank() && message.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Schedule Campaign")
                            }
                        }
                    }
                }
            }
        }
        item { Text("Campaign History (${campaigns.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark) }
        if (campaigns.isEmpty()) {
            item { AdminEmptyState("No campaigns yet", "Draft announcements appear here. Live push delivery requires FCM server dispatch.", Icons.Rounded.Notifications) }
        } else {
            items(campaigns, key = { it.id.ifBlank { it.title } }) { c ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.title, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark)
                            AdminStatusBadge(c.status, if (c.status == "SENT") CorrectEmerald else WarningAmber)
                        }
                        Text(c.message, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        Text("Audience: ${c.targetExam} · ${c.targetMembership} · Quiet Hours: ${if (c.respectQuietHoursFlag) "Respected" else "Bypass"}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                    }
                }
            }
        }
    }

    if (confirmSchedule) {
        AdminConfirmDialog(
            title = "Schedule Campaign?",
            message = "Saves \"$title\" as SCHEDULED for $targetExam / $targetMembership. No live pushes are sent from this client.",
            confirmLabel = "Schedule",
            onConfirm = {
                onSaveCampaign(NotificationCampaign(title = title, message = message, targetExam = targetExam, targetMembership = targetMembership, notificationType = type, status = "SCHEDULED", respectQuietHoursFlag = respectQuiet))
                title = ""; message = ""; confirmSchedule = false
            },
            onDismiss = { confirmSchedule = false }
        )
    }
}

@Composable
fun AdminReportsScreen(
    role: AdminRole,
    reports: List<ContentReportRecord>,
    onUpdateReport: (String, String, String, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<ContentReportRecord?>(null) }

    val filtered = remember(reports, statusFilter) {
        if (statusFilter == "ALL") reports else reports.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "OPEN", "UNDER_REVIEW", "RESOLVED", "CLOSED").forEach { s ->
                    FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(s) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { AdminEmptyState("Inbox is clear", "Student reports and feedback items appear here with reporter identity protected.", Icons.Rounded.Inbox) }
        } else {
            items(filtered, key = { it.id }) { rep ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rep.category, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark)
                            AdminStatusBadge(
                                rep.status,
                                when (rep.status) {
                                    "OPEN" -> ErrorRed
                                    "UNDER_REVIEW" -> WarningAmber
                                    else -> CorrectEmerald
                                }
                            )
                        }
                        Text(rep.description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        if (rep.referenceId.isNotBlank()) Text("Ref: ${rep.referenceId}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                        if (role.canModerate || role.canManageContent) {
                            OutlinedButton(onClick = { editing = rep }, border = BorderStroke(1.dp, PrimaryViolet)) {
                                Text("Review / Update", color = PrimaryViolet)
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { rep ->
        var nextStatus by remember(rep) { mutableStateOf(rep.status) }
        var notes by remember(rep) { mutableStateOf(rep.internalNotes) }
        var response by remember(rep) { mutableStateOf(rep.responseMessage) }
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = ElevatedSurface,
            title = { Text("Update Report", color = TextPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "UNDER_REVIEW", "RESOLVED", "CLOSED").forEach { s ->
                            FilterChip(selected = nextStatus == s, onClick = { nextStatus = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Internal Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(response, { response = it }, label = { Text("Approved Response") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onUpdateReport(rep.id, nextStatus, notes, response); editing = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminFeatureControlsScreen(
    role: AdminRole,
    flags: List<FeatureFlagConfig>,
    onToggleFlag: (FeatureFlagConfig, Boolean) -> Unit,
    onRollback: (FeatureFlagConfig) -> Unit
) {
    var pendingToggle by remember { mutableStateOf<Pair<FeatureFlagConfig, Boolean>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Feature flags update both the admin console and live student app instantly.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
        }
        items(flags, key = { it.featureKey }) { flag ->
            val critical = flag.featureKey == "maintenance_mode" || flag.featureKey == "multiplayer_battles" || flag.featureKey == "new_registrations"
            AdminCard(borderColor = if (flag.featureKey == "maintenance_mode" && flag.enabledFlag) WarningAmber else BorderColor) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(flag.featureName, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            Text(flag.description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Text("Updated: ${AdminFormatters.formatDateTime(flag.updatedAt?.toDate()?.time)}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                        }
                        if (role.canManageSystem) {
                            Switch(
                                checked = flag.enabledFlag,
                                onCheckedChange = { next ->
                                    if (critical) pendingToggle = flag to next else onToggleFlag(flag, next)
                                }
                            )
                        } else {
                            AdminStatusBadge(if (flag.enabledFlag) "ENABLED" else "DISABLED", if (flag.enabledFlag) CorrectEmerald else ErrorRed)
                        }
                    }
                    if (role.canManageSystem && flag.previousEnabledFlag != flag.enabledFlag) {
                        OutlinedButton(onClick = { onRollback(flag) }, border = BorderStroke(1.dp, WarningAmber)) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Rollback to ${if (flag.previousEnabledFlag) "Enabled" else "Disabled"}", color = WarningAmber)
                        }
                    }
                }
            }
        }
    }

    pendingToggle?.let { (flag, next) ->
        AdminConfirmDialog(
            title = "${if (next) "Enable" else "Disable"} ${flag.featureName}?",
            message = "This immediately changes student-facing availability across active StudyArena apps and records an audit entry.",
            confirmLabel = if (next) "Enable" else "Disable",
            destructive = flag.featureKey == "maintenance_mode" && next || !next,
            onConfirm = { onToggleFlag(flag, next); pendingToggle = null },
            onDismiss = { pendingToggle = null }
        )
    }
}

@Composable
fun AdminAdministratorsScreen(
    admins: List<AdminProfile>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminCard(borderColor = PrimaryViolet.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = SecondaryCyan)
                        Text("Zero-Trust Role Provisioning", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    }
                    Text(
                        "Roles cannot be assigned or escalated from the client app. Provision or revoke administrators strictly using the server-side script:\nnode admin-backend/provision-admin.js <uid-or-email> <super_admin|content_manager|moderator|analytics_viewer|revoke>",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )
                }
            }
        }
        if (admins.isEmpty()) {
            item { AdminEmptyState("No admin profiles synced", "Run admin-backend/provision-admin.js to register authorized administrators.", Icons.Rounded.AdminPanelSettings) }
        } else {
            items(admins, key = { it.id.ifBlank { it.userId } }) { adm ->
                AdminCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(adm.displayName.ifBlank { "Administrator" }, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                            Text("${adm.emailMasked} · ${adm.department}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }
                        AdminRoleBadge(AdminRole.fromClaim(adm.adminRole))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminActivityLogsScreen(
    logs: List<AdminActivityLog>
) {
    var moduleFilter by remember { mutableStateOf("ALL") }
    val filtered = remember(logs, moduleFilter) {
        if (moduleFilter == "ALL") logs else logs.filter { it.module.equals(moduleFilter, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Append-only audit trail (client edits & deletes blocked by Firestore rules).", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "users", "question_bank", "ai_generator", "feature_controls", "subscriptions", "settings", "battles", "reports").forEach { m ->
                    FilterChip(selected = moduleFilter == m, onClick = { moduleFilter = m }, label = { Text(m) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { AdminEmptyState("No audit logs yet", "Sensitive administrative actions are automatically recorded here.", Icons.Rounded.History) }
        } else {
            items(filtered, key = { it.id.ifBlank { "${it.action}_${it.createdAt}" } }) { log ->
                AdminCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark)
                            AdminStatusBadge(log.status, if (log.status == "SUCCESS") CorrectEmerald else ErrorRed)
                        }
                        Text("Module: ${log.module} · Role: ${log.adminRole} · Target: ${log.targetId.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                        if (log.reason.isNotBlank()) Text("Reason: ${log.reason}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        if (log.changesSummary.isNotBlank()) Text("Changes: ${log.changesSummary}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        Text(AdminFormatters.formatDateTime(log.createdAt?.toDate()?.time), style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsScreen(
    role: AdminRole,
    settings: SystemSettingsDoc,
    onSave: (SystemSettingsDoc) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var confirmSave by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = SecondaryCyan)
                        Text("General Settings (v${settings.version})", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    }
                    OutlinedTextField(draft.appName, { draft = draft.copy(appName = it) }, label = { Text("Application Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(draft.tagline, { draft = draft.copy(tagline = it) }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(draft.supportEmail, { draft = draft.copy(supportEmail = it) }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(draft.maintenanceAnnouncement, { draft = draft.copy(maintenanceAnnouncement = it) }, label = { Text("Maintenance Announcement") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quiz & Battle Settings", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(draft.defaultQuestionCount.toString(), { draft = draft.copy(defaultQuestionCount = it.filter(Char::isDigit).toIntOrNull() ?: 10) }, label = { Text("Default Qs") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(draft.defaultTimerSeconds.toString(), { draft = draft.copy(defaultTimerSeconds = it.filter(Char::isDigit).toIntOrNull() ?: 60) }, label = { Text("Timer (s)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(draft.battleXpReward.toString(), { draft = draft.copy(battleXpReward = it.filter(Char::isDigit).toIntOrNull() ?: 40) }, label = { Text("Battle XP") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(draft.battleSpeedBonusXp.toString(), { draft = draft.copy(battleSpeedBonusXp = it.filter(Char::isDigit).toIntOrNull() ?: 15) }, label = { Text("Speed Bonus") }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI & Pricing Limits (No secrets stored here)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(draft.aiDailyLimit.toString(), { draft = draft.copy(aiDailyLimit = it.filter(Char::isDigit).toIntOrNull() ?: 5000) }, label = { Text("AI Daily Limit") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(draft.aiPdfMaxMb.toString(), { draft = draft.copy(aiPdfMaxMb = it.filter(Char::isDigit).toIntOrNull() ?: 10) }, label = { Text("PDF Max MB") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(draft.proMonthlyPriceInr.toString(), { draft = draft.copy(proMonthlyPriceInr = it.filter(Char::isDigit).toIntOrNull() ?: 99) }, label = { Text("Pro Monthly ₹") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(draft.proAnnualPriceInr.toString(), { draft = draft.copy(proAnnualPriceInr = it.filter(Char::isDigit).toIntOrNull() ?: 799) }, label = { Text("Pro Annual ₹") }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        if (role.canManageSystem) {
            item {
                Button(onClick = { confirmSave = true }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet), modifier = Modifier.fillMaxWidth()) {
                    Text("Save Configuration (v${settings.version + 1})")
                }
            }
        }
    }

    if (confirmSave) {
        AdminConfirmDialog(
            title = "Save System Settings?",
            message = "Publishes version ${settings.version + 1} of global StudyArena configuration and records an audit log entry.",
            confirmLabel = "Save Settings",
            onConfirm = { onSave(draft); confirmSave = false },
            onDismiss = { confirmSave = false }
        )
    }
}
