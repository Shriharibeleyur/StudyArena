package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdminRole
import com.example.model.AdminRoute
import com.example.model.AdminTimeRange
import com.example.ui.components.StudyArenaLogoMark
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CardBg
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.XpGold
import com.example.util.AdminFormatters
import kotlinx.coroutines.launch

data class AdminNavItem(
    val route: AdminRoute,
    val label: String,
    val icon: ImageVector,
    val section: String
)

private val ADMIN_NAV_ITEMS = listOf(
    AdminNavItem(AdminRoute.Dashboard, "Dashboard", Icons.Rounded.Dashboard, "OVERVIEW"),
    AdminNavItem(AdminRoute.Analytics, "Analytics", Icons.Rounded.Analytics, "OVERVIEW"),

    AdminNavItem(AdminRoute.Users, "Students", Icons.Rounded.Group, "MANAGEMENT"),
    AdminNavItem(AdminRoute.QuestionBank, "All Questions", Icons.Rounded.Quiz, "QUESTION BANK"),
    AdminNavItem(AdminRoute.CreateQuestion, "Add Question", Icons.Rounded.AddCircleOutline, "QUESTION BANK"),
    AdminNavItem(AdminRoute.UploadPdf, "Upload PDF", Icons.Rounded.UploadFile, "QUESTION BANK"),
    AdminNavItem(AdminRoute.ImportHistory, "Import History", Icons.Rounded.History, "QUESTION BANK"),
    AdminNavItem(AdminRoute.PendingReview, "Pending Review", Icons.Rounded.RateReview, "QUESTION BANK"),
    AdminNavItem(AdminRoute.PublishedQuestions, "Published Questions", Icons.Rounded.CheckCircle, "QUESTION BANK"),
    AdminNavItem(AdminRoute.AiGenerator, "AI Question Generator", Icons.Rounded.AutoAwesome, "QUESTION BANK"),
    AdminNavItem(AdminRoute.Exams, "Examinations", Icons.Rounded.School, "MANAGEMENT"),
    AdminNavItem(AdminRoute.Subjects, "Subjects", Icons.Rounded.Book, "MANAGEMENT"),
    AdminNavItem(AdminRoute.Chapters, "Chapters & Topics", Icons.Rounded.Layers, "MANAGEMENT"),
    AdminNavItem(AdminRoute.MockTests, "Mock Tests", Icons.Rounded.Assignment, "MANAGEMENT"),
    AdminNavItem(AdminRoute.Battles, "Battles", Icons.Rounded.Bolt, "MANAGEMENT"),

    AdminNavItem(AdminRoute.Subscriptions, "Subscriptions", Icons.Rounded.WorkspacePremium, "BUSINESS"),
    AdminNavItem(AdminRoute.Revenue, "Revenue", Icons.Rounded.Payments, "BUSINESS"),
    AdminNavItem(AdminRoute.AiManagement, "AI Usage", Icons.Rounded.BarChart, "BUSINESS"),

    AdminNavItem(AdminRoute.Notifications, "Notifications", Icons.Rounded.Notifications, "COMMUNICATION"),
    AdminNavItem(AdminRoute.Reports, "Reports & Feedback", Icons.Rounded.Inbox, "COMMUNICATION"),

    AdminNavItem(AdminRoute.FeatureControls, "Feature Controls", Icons.Rounded.ToggleOn, "SYSTEM"),
    AdminNavItem(AdminRoute.Administrators, "Administrators", Icons.Rounded.AdminPanelSettings, "SYSTEM"),
    AdminNavItem(AdminRoute.ActivityLogs, "Activity Logs", Icons.Rounded.History, "SYSTEM"),
    AdminNavItem(AdminRoute.Settings, "Settings", Icons.Rounded.Settings, "SYSTEM")
)

@Composable
fun AdminShell(
    currentRoute: AdminRoute,
    adminName: String,
    adminRole: AdminRole,
    timeRange: AdminTimeRange,
    globalQuery: String,
    pendingReportsCount: Int,
    onSelectRoute: (AdminRoute) -> Unit,
    onTimeRangeChange: (AdminTimeRange) -> Unit,
    onGlobalQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onViewStudentApp: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val authorizedItems = remember(adminRole) {
        ADMIN_NAV_ITEMS.filter { adminRole.canAccess(it.route) }
    }
    var sidebarCollapsed by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        val isWide = maxWidth >= 880.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                AdminSidebarContent(
                    items = authorizedItems,
                    currentRoute = currentRoute,
                    adminName = adminName,
                    adminRole = adminRole,
                    collapsed = sidebarCollapsed,
                    onToggleCollapse = { sidebarCollapsed = !sidebarCollapsed },
                    onSelectRoute = onSelectRoute,
                    onViewStudentApp = onViewStudentApp,
                    onLogout = onLogout,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    AdminTopBar(
                        title = currentRoute.title,
                        role = adminRole,
                        timeRange = timeRange,
                        globalQuery = globalQuery,
                        pendingReportsCount = pendingReportsCount,
                        showMenuButton = false,
                        onOpenMenu = {},
                        onTimeRangeChange = onTimeRangeChange,
                        onGlobalQueryChange = onGlobalQueryChange,
                        onRefresh = onRefresh,
                        onOpenReports = { if (adminRole.canAccess(AdminRoute.Reports)) onSelectRoute(AdminRoute.Reports) }
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content()
                    }
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = BgSecondary,
                        drawerContentColor = TextPrimaryDark,
                        modifier = Modifier.width(280.dp)
                    ) {
                        AdminSidebarContent(
                            items = authorizedItems,
                            currentRoute = currentRoute,
                            adminName = adminName,
                            adminRole = adminRole,
                            collapsed = false,
                            onToggleCollapse = { scope.launch { drawerState.close() } },
                            onSelectRoute = { route ->
                                scope.launch { drawerState.close() }
                                onSelectRoute(route)
                            },
                            onViewStudentApp = {
                                scope.launch { drawerState.close() }
                                onViewStudentApp()
                            },
                            onLogout = {
                                scope.launch { drawerState.close() }
                                onLogout()
                            },
                            modifier = Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding()
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    AdminTopBar(
                        title = currentRoute.title,
                        role = adminRole,
                        timeRange = timeRange,
                        globalQuery = globalQuery,
                        pendingReportsCount = pendingReportsCount,
                        showMenuButton = true,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onTimeRangeChange = onTimeRangeChange,
                        onGlobalQueryChange = onGlobalQueryChange,
                        onRefresh = onRefresh,
                        onOpenReports = { if (adminRole.canAccess(AdminRoute.Reports)) onSelectRoute(AdminRoute.Reports) }
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSidebarContent(
    items: List<AdminNavItem>,
    currentRoute: AdminRoute,
    adminName: String,
    adminRole: AdminRole,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onSelectRoute: (AdminRoute) -> Unit,
    onViewStudentApp: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = remember(items) { items.groupBy { it.section } }
    Column(
        modifier = modifier
            .width(if (collapsed) 76.dp else 248.dp)
            .background(BgSecondary)
            .border(width = 1.dp, color = BorderColor)
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!collapsed) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    StudyArenaLogoMark(size = 28.dp, showTitle = true)
                    Text(
                        "ADMIN CONSOLE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = SecondaryCyan
                    )
                }
            } else {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = "StudyArena Admin",
                    tint = NeonPurple,
                    modifier = Modifier.size(28.dp)
                )
            }
            IconButton(
                onClick = onToggleCollapse,
                modifier = Modifier.testTag("admin_sidebar_collapse_btn")
            ) {
                Icon(
                    if (collapsed) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                    contentDescription = if (collapsed) "Expand sidebar" else "Collapse sidebar",
                    tint = TextSecondaryDark
                )
            }
        }

        if (!collapsed) {
            Spacer(modifier = Modifier.height(8.dp))
            AdminRoleBadge(role = adminRole, modifier = Modifier.padding(horizontal = 4.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BorderColor)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sections.forEach { (section, sectionItems) ->
                if (!collapsed) {
                    Text(
                        text = section,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = TextSecondaryDark.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp)
                    )
                }
                sectionItems.forEach { item ->
                    val active = currentRoute == item.route ||
                        (item.route == AdminRoute.QuestionBank && (currentRoute == AdminRoute.CreateQuestion || currentRoute == AdminRoute.ImportQuestions)) ||
                        (item.route == AdminRoute.Users && currentRoute is AdminRoute.UserDetail) ||
                        (item.route == AdminRoute.MockTests && currentRoute == AdminRoute.CreateMockTest)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(PrimaryViolet, NeonPurple))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { onSelectRoute(item.route) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("admin_nav_${item.route.path.replace('/', '_')}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (active) Color.White else TextSecondaryDark,
                            modifier = Modifier.size(20.dp)
                        )
                        if (!collapsed) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else TextSecondaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = BorderColor)
        Spacer(modifier = Modifier.height(8.dp))

        if (!collapsed) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(PrimaryViolet.copy(alpha = 0.25f))
                        .border(1.dp, NeonPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        adminName.take(1).uppercase().ifBlank { "A" },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(adminName, style = MaterialTheme.typography.labelLarge, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(adminRole.label, style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onViewStudentApp)
                .padding(horizontal = 12.dp)
                .testTag("admin_sidebar_student_view_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Switch to Student View", tint = SecondaryCyan, modifier = Modifier.size(18.dp))
            if (!collapsed) {
                Spacer(modifier = Modifier.width(10.dp))
                Text("Switch to Student View", style = MaterialTheme.typography.labelLarge, color = SecondaryCyan)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLogout)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout", tint = ErrorRed, modifier = Modifier.size(18.dp))
            if (!collapsed) {
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge, color = ErrorRed)
            }
        }
    }
}

@Composable
private fun AdminTopBar(
    title: String,
    role: AdminRole,
    timeRange: AdminTimeRange,
    globalQuery: String,
    pendingReportsCount: Int,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onTimeRangeChange: (AdminTimeRange) -> Unit,
    onGlobalQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenReports: () -> Unit
) {
    var rangeExpanded by remember { mutableStateOf(false) }

    Surface(
        color = BgSecondary,
        border = BorderStroke(1.dp, BorderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMenuButton) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("admin_menu_btn")) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu", tint = TextPrimaryDark)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showMenuButton) {
                    Text(role.label, style = MaterialTheme.typography.labelSmall, color = SecondaryCyan)
                }
            }

            if (!showMenuButton) {
                OutlinedTextField(
                    value = globalQuery,
                    onValueChange = onGlobalQueryChange,
                    placeholder = { Text("Search students, questions...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (globalQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onGlobalQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryViolet,
                        unfocusedBorderColor = BorderColor,
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg
                    ),
                    modifier = Modifier.width(240.dp)
                )
            }

            Box {
                OutlinedButton(
                    onClick = { rangeExpanded = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(timeRange.label, style = MaterialTheme.typography.labelMedium, color = TextPrimaryDark)
                }
                DropdownMenu(expanded = rangeExpanded, onDismissRequest = { rangeExpanded = false }) {
                    AdminTimeRange.entries.forEach { range ->
                        DropdownMenuItem(
                            text = { Text(range.label) },
                            onClick = {
                                onTimeRangeChange(range)
                                rangeExpanded = false
                            }
                        )
                    }
                }
            }

            IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_btn")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh data", tint = SecondaryCyan)
            }

            Box {
                IconButton(onClick = onOpenReports, modifier = Modifier.testTag("admin_reports_bell")) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Pending reports", tint = if (pendingReportsCount > 0) WarningAmber else TextSecondaryDark)
                }
                if (pendingReportsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(ErrorRed)
                    )
                }
            }
        }
    }
}

@Composable
fun AdminCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderColor,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun AdminRoleBadge(role: AdminRole, modifier: Modifier = Modifier) {
    val tint = when (role) {
        AdminRole.SUPER_ADMIN -> XpGold
        AdminRole.CONTENT_MANAGER -> NeonPurple
        AdminRole.MODERATOR -> SecondaryCyan
        AdminRole.ANALYTICS_VIEWER -> CorrectEmerald
        AdminRole.NONE -> TextSecondaryDark
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(role.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tint)
        }
    }
}

@Composable
fun AdminStatusBadge(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    sparkline: List<Long> = emptyList(),
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    AdminCard(modifier = clickableMod, borderColor = accent.copy(alpha = 0.35f)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
                }
                if (sparkline.size >= 2) {
                    Canvas(modifier = Modifier.width(64.dp).height(26.dp)) {
                        val maxVal = (sparkline.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
                        val minVal = sparkline.minOrNull()?.toFloat() ?: 0f
                        val span = (maxVal - minVal).coerceAtLeast(1f)
                        val stepX = size.width / (sparkline.size - 1).coerceAtLeast(1)
                        val path = Path()
                        sparkline.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val y = size.height - ((v - minVal) / span) * (size.height - 4f) - 2f
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = accent, style = Stroke(width = 3f, cap = StrokeCap.Round))
                    }
                }
            }
            Text(value, style = StatDisplayMedium, color = TextPrimaryDark, maxLines = 1)
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AdminEmptyState(
    title: String,
    description: String,
    icon: ImageVector = Icons.Rounded.MenuBook,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AdminCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElevatedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
            Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(onClick = onAction, border = BorderStroke(1.dp, PrimaryViolet)) {
                    Text(actionLabel, color = PrimaryViolet)
                }
            }
        }
    }
}

@Composable
fun AdminBarChartCard(
    title: String,
    entries: List<Pair<String, Long>>,
    accent: Color = PrimaryViolet,
    modifier: Modifier = Modifier
) {
    AdminCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
            if (entries.isEmpty() || entries.all { it.second == 0L }) {
                Text(
                    "No recorded data yet for this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            } else {
                val maxVal = (entries.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L).toFloat()
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    val count = entries.size
                    val slotW = size.width / count.coerceAtLeast(1)
                    val barW = (slotW * 0.56f).coerceAtMost(48f)
                    entries.forEachIndexed { i, (_, v) ->
                        val ratio = (v.toFloat() / maxVal).coerceIn(0f, 1f)
                        val barH = (size.height - 16f) * ratio
                        val left = i * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = accent.copy(alpha = 0.85f),
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH.coerceAtLeast(4f)),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    entries.take(6).forEach { (k, v) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$v", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimaryDark)
                            Text(k.take(7), style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLineChartCard(
    title: String,
    values: List<Long>,
    accent: Color = SecondaryCyan,
    modifier: Modifier = Modifier
) {
    AdminCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
            if (values.size < 2 || values.all { it == 0L }) {
                Text(
                    "Waiting for time-series aggregate points.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            } else {
                Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    val maxVal = (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
                    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
                    val path = Path()
                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - (v.toFloat() / maxVal) * (size.height - 16f) - 8f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = accent, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - (v.toFloat() / maxVal) * (size.height - 16f) - 8f
                        drawCircle(color = accent, radius = 6f, center = Offset(x, y))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDonutChartCard(
    title: String,
    segments: List<Triple<String, Long, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second }.coerceAtLeast(0L)
    AdminCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryDark)
            if (total == 0L) {
                Text("No breakdown records available yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(modifier = Modifier.size(110.dp)) {
                        var startAngle = -90f
                        segments.forEach { (_, value, color) ->
                            if (value > 0L) {
                                val sweep = (value.toFloat() / total.toFloat()) * 360f
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 20f, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        segments.forEach { (label, value, color) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark, modifier = Modifier.weight(1f))
                                Text("$value", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimaryDark)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSearchBar(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
            }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryViolet,
            unfocusedBorderColor = BorderColor,
            focusedContainerColor = CardBg,
            unfocusedContainerColor = CardBg
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun AdminConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = { Text(title, color = TextPrimaryDark) },
        text = { Text(message, color = TextSecondaryDark) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = if (destructive) ErrorRed else PrimaryViolet)
            ) {
                Text(confirmLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondaryDark) }
        }
    )
}

@Composable
fun AdminReasonDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = true,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        title = { Text(title, color = TextPrimaryDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (required for audit log)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = reason.trim().length >= 5,
                colors = ButtonDefaults.buttonColors(containerColor = if (destructive) ErrorRed else PrimaryViolet)
            ) {
                Text(confirmLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondaryDark) }
        }
    )
}

@Composable
fun MathFormulaText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimaryDark
) {
    Text(
        text = remember(text) { AdminFormatters.prettifyMath(text) },
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = modifier
    )
}
