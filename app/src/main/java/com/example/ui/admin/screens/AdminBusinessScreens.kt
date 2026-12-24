package com.example.ui.admin.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AdminRole
import com.example.model.AiUsageMetricRecord
import com.example.model.DefaultFeatureCatalog
import com.example.model.PaymentRecord
import com.example.model.PlatformAnalyticsDoc
import com.example.model.SubscriptionPlanConfig
import com.example.model.SubscriptionRecord
import com.example.ui.admin.AdminBarChartCard
import com.example.ui.admin.AdminCard
import com.example.ui.admin.AdminDonutChartCard
import com.example.ui.admin.AdminEmptyState
import com.example.ui.admin.AdminKpiCard
import com.example.ui.admin.AdminLineChartCard
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.theme.BgMain
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.util.AdminFormatters

@Composable
fun AdminSubscriptionsScreen(
    role: AdminRole,
    plans: List<SubscriptionPlanConfig>,
    subscriptions: List<SubscriptionRecord>,
    onSavePlan: (SubscriptionPlanConfig) -> Unit,
    onGrantCompPro: (String, Int, String) -> Unit
) {
    var compUid by remember { mutableStateOf("") }
    var compDays by remember { mutableStateOf("30") }
    var compReason by remember { mutableStateOf("") }

    val activeCount = subscriptions.count { it.status == "ACTIVE" || it.status == "COMP_ACTIVE" }
    val expiredCount = subscriptions.count { it.status == "EXPIRED" }
    val cancelledCount = subscriptions.count { it.status == "CANCELLED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard("Active", "$activeCount", "Paid & comp", Icons.Rounded.WorkspacePremium, XpGold, modifier = Modifier.weight(1f))
                AdminKpiCard("Expired", "$expiredCount", "Needs renewal", Icons.Rounded.WorkspacePremium, WarningAmber, modifier = Modifier.weight(1f))
                AdminKpiCard("Cancelled", "$cancelledCount", "Churned", Icons.Rounded.WorkspacePremium, ErrorRed, modifier = Modifier.weight(1f))
            }
        }
        item { Text("Membership Plans & Limits", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark) }
        items(plans, key = { it.planCode }) { plan ->
            var quizLim by remember(plan) { mutableStateOf(plan.aiQuizzesPerMonth.toString()) }
            var doubtLim by remember(plan) { mutableStateOf(plan.aiDoubtsPerDay.toString()) }
            AdminCard(borderColor = if (plan.priceInr > 0) XpGold.copy(alpha = 0.45f) else SecondaryCyan.copy(alpha = 0.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${plan.name} — ${if (plan.priceInr == 0) "Free" else AdminFormatters.formatInr(plan.priceInr)}", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        AdminStatusBadge(if (plan.activeFlag) "ACTIVE" else "HIDDEN", if (plan.activeFlag) CorrectEmerald else WarningAmber)
                    }
                    Text("Cycle: ${plan.billingCycle} · Flashcards/day: ${plan.aiFlashcardsPerDay} · Premium Mocks: ${if (plan.premiumMocksFlag) "Yes" else "No"}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                    if (role.isSuperAdmin) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(quizLim, { quizLim = it.filter(Char::isDigit) }, label = { Text("Quizzes/mo") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(doubtLim, { doubtLim = it.filter(Char::isDigit) }, label = { Text("Doubts/day") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedButton(
                            onClick = {
                                onSavePlan(plan.copy(aiQuizzesPerMonth = quizLim.toIntOrNull() ?: plan.aiQuizzesPerMonth, aiDoubtsPerDay = doubtLim.toIntOrNull() ?: plan.aiDoubtsPerDay))
                            },
                            border = BorderStroke(1.dp, PrimaryViolet)
                        ) { Text("Update Limits", color = PrimaryViolet) }
                    }
                }
            }
        }
        if (role.isSuperAdmin) {
            item {
                AdminCard(borderColor = PrimaryViolet.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Grant Complimentary Pro (Audited)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                        Text("Paid memberships update only via verified payment webhooks. Use this strictly for authorized complimentary access.", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        OutlinedTextField(compUid, { compUid = it }, label = { Text("Student UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(compDays, { compDays = it.filter(Char::isDigit) }, label = { Text("Duration (days)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(compReason, { compReason = it }, label = { Text("Reason (required for audit log)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onGrantCompPro(compUid.trim(), compDays.toIntOrNull() ?: 30, compReason.trim())
                                compUid = ""; compReason = ""
                            },
                            enabled = compUid.isNotBlank() && compReason.trim().length >= 5,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                        ) { Text("Grant Complimentary Access") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminRevenueScreen(
    analytics: PlatformAnalyticsDoc?,
    payments: List<PaymentRecord>
) {
    val gross = payments.sumOf { it.amountInr.toLong() }
    val refunds = payments.sumOf { it.refundAmountInr.toLong() }
    val net = (gross - refunds).coerceAtLeast(0L)
    val aiCost = analytics?.estimatedAiCostInr ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Revenue Analytics (Verified INR Records Only)", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard("Gross Revenue", AdminFormatters.formatInr(gross), "Verified payments", Icons.Rounded.Payments, CorrectEmerald, modifier = Modifier.weight(1f))
                AdminKpiCard("Refunds", AdminFormatters.formatInr(refunds), "Processed", Icons.Rounded.Payments, ErrorRed, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard("Net Collected", AdminFormatters.formatInr(net), "After refunds", Icons.Rounded.Payments, SecondaryCyan, modifier = Modifier.weight(1f))
                AdminKpiCard("Est. AI Cost", AdminFormatters.formatInr(aiCost), "Estimated ops cost", Icons.Rounded.AutoAwesome, WarningAmber, modifier = Modifier.weight(1f))
            }
        }
        item { AdminLineChartCard("Monthly Revenue Trend (INR)", analytics?.revenueSeriesInr.orEmpty(), CorrectEmerald) }
        item {
            val monthly = payments.count { it.planCode.contains("MONTHLY", true) }.toLong()
            val annual = payments.count { it.planCode.contains("ANNUAL", true) }.toLong()
            AdminDonutChartCard("Monthly vs Annual Plans", listOf(Triple("Pro Monthly ₹99", monthly, SecondaryCyan), Triple("Pro Annual ₹799", annual, XpGold)))
        }
        if (payments.isEmpty()) {
            item {
                AdminEmptyState(
                    title = "No verified payment records yet",
                    description = "Connect Razorpay or Google Play Billing server webhooks to write verified entries into paymentRecords. No fabricated revenue is shown.",
                    icon = Icons.Rounded.Payments
                )
            }
        } else {
            items(payments.take(25), key = { it.id }) { p ->
                AdminCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${p.planCode} · ${AdminFormatters.formatInr(p.amountInr)}", style = MaterialTheme.typography.bodyMedium, color = TextPrimaryDark)
                            Text("${p.provider.ifBlank { "Gateway" }} · ${AdminFormatters.formatDateTime(p.createdAt?.toDate()?.time)}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        }
                        AdminStatusBadge(p.status, if (p.status == "VERIFIED") CorrectEmerald else WarningAmber)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAiManagementScreen(
    role: AdminRole,
    metrics: List<AiUsageMetricRecord>,
    onSaveMetricConfig: (AiUsageMetricRecord) -> Unit
) {
    val merged = remember(metrics) {
        DefaultFeatureCatalog.aiFeatureLabels.map { (key, label) ->
            label to (metrics.firstOrNull { it.featureKey == key } ?: AiUsageMetricRecord(id = key, featureKey = key))
        }
    }
    val totalReq = merged.sumOf { it.second.totalRequests }
    val totalCost = merged.sumOf { it.second.estimatedCostInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminCard(borderColor = NeonPurple.copy(alpha = 0.45f)) {
                Text("Firebase AI Logic (Gemini) — Zero Client API Keys", style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
                Spacer(Modifier.size(4.dp))
                Text(
                    "Total recorded requests: $totalReq · Estimated cost: ${AdminFormatters.formatInr(totalCost)} (estimated). Secret API keys and private student prompts are never displayed or stored here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }
        item {
            AdminBarChartCard(
                "Requests by AI Feature",
                merged.map { it.first.take(10) to it.second.totalRequests },
                NeonPurple
            )
        }
        items(merged, key = { it.second.featureKey }) { (label, rec) ->
            var daily by remember(rec) { mutableStateOf(rec.dailyLimit.toString()) }
            var warning by remember(rec) { mutableStateOf(rec.costWarningInr.toInt().toString()) }
            AdminCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark)
                            Text("Req: ${rec.totalRequests} · Success: ${rec.successRequests} · Failed: ${rec.failedRequests} · Latency: ${rec.avgLatencyMs}ms", style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                            Text("Tokens in/out: ${rec.inputTokens}/${rec.outputTokens} · Est. cost: ${AdminFormatters.formatInr(rec.estimatedCostInr)}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        }
                        if (role.canManageAiConfig) {
                            Switch(checked = rec.enabledFlag, onCheckedChange = { onSaveMetricConfig(rec.copy(enabledFlag = it)) })
                        }
                    }
                    if (role.canManageAiConfig) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(daily, { daily = it.filter(Char::isDigit) }, label = { Text("Daily Limit") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(warning, { warning = it.filter(Char::isDigit) }, label = { Text("Warn ₹") }, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onSaveMetricConfig(rec.copy(dailyLimit = daily.toIntOrNull() ?: rec.dailyLimit, costWarningInr = warning.toDoubleOrNull() ?: rec.costWarningInr))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryViolet)
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }
    }
}
