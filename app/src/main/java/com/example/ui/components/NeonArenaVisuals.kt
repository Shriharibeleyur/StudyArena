package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ActiveBorderViolet
import com.example.ui.theme.BiologyTeal
import com.example.ui.theme.ChemistryEmerald
import com.example.ui.theme.MathsViolet
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PhysicsBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDark
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.SoraFontFamily
import com.example.ui.theme.StudyArenaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Metallic hexagonal level badge with purple illuminated border and current level number inside.
 */
@Composable
fun HexLevelBadge(
    level: Int,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    accentColor: Color = ActiveBorderViolet
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.46f

            fun hexPath(radius: Float): Path = Path().apply {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0 * i - PI / 2.0)
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }

            // Soft outer neon glow
            drawPath(
                path = hexPath(r),
                color = accentColor.copy(alpha = 0.28f),
                style = Stroke(width = 7f, join = StrokeJoin.Round)
            )
            // Metallic inner fill
            drawPath(
                path = hexPath(r * 0.94f),
                brush = Brush.linearGradient(
                    listOf(Color(0xFF28204F), Color(0xFF15182F), Color(0xFF3A1D6E))
                )
            )
            // Illuminated outer border
            drawPath(
                path = hexPath(r * 0.94f),
                brush = Brush.linearGradient(
                    listOf(PrimaryViolet, NeonPurple, NeonPink)
                ),
                style = Stroke(width = 3.2f, join = StrokeJoin.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LVL",
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                color = NeonPurple
            )
            Text(
                text = "$level",
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                color = Color.White
            )
        }
    }
}

/**
 * Floating metallic Arena shield with subtle vertical float (max 5.dp, 5s loop).
 */
@Composable
fun FloatingShieldArt(
    size: Dp = 104.dp,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val offsetY = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "shield_float")
        val y by transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shield_y"
        )
        y
    }

    Box(
        modifier = modifier
            .offset(y = offsetY.dp)
            .size(size)
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(NeonPurple.copy(0.6f), SecondaryCyan.copy(0.45f))),
                shape = RoundedCornerShape(22.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_shield),
            contentDescription = "Metallic Neon Arena Shield",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Lightweight animated AI orb shown during Gemini quiz generation.
 */
@Composable
fun NeonAiOrb(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ai_orb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_orb_rot"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_orb_pulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = (minOf(this.size.width, this.size.height) / 2f) * 0.85f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(NeonPurple.copy(0.6f), PrimaryViolet.copy(0.22f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * pulse
            ),
            radius = r * pulse,
            center = Offset(cx, cy)
        )
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawArc(
                brush = Brush.sweepGradient(listOf(SecondaryCyan, PrimaryViolet, NeonPink, SecondaryCyan)),
                startAngle = 0f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
                size = Size(r * 1.44f, r * 1.44f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, SecondaryCyan, PrimaryViolet)),
            radius = r * 0.28f * pulse,
            center = Offset(cx, cy)
        )
    }
}

/**
 * Animated numeric counter (800ms) for XP and scores.
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    suffix: String = "",
    prefix: String = "",
    style: androidx.compose.ui.text.TextStyle,
    color: Color
) {
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "counter_anim"
    )
    Text(
        text = "$prefix$animated$suffix",
        style = style,
        color = color
    )
}

/**
 * Lightweight vector educational illustration for PCMB subjects.
 */
@Composable
fun SubjectIllustrationBox(
    subjectId: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val accent = when (subjectId.lowercase()) {
        "physics" -> PhysicsBlue
        "chemistry" -> ChemistryEmerald
        "mathematics", "maths" -> MathsViolet
        else -> BiologyTeal
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.22f), Color(0xFF11152B))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            when (subjectId.lowercase()) {
                "physics" -> {
                    // Glowing atom orbitals + nucleus
                    val stroke = Stroke(width = 2.6f)
                    listOf(0f, 60f, -60f).forEach { deg ->
                        rotate(deg, Offset(cx, cy)) {
                            drawOval(
                                color = accent,
                                topLeft = Offset(w * 0.06f, cy - h * 0.18f),
                                size = Size(w * 0.88f, h * 0.36f),
                                style = stroke
                            )
                        }
                    }
                    drawCircle(color = Color.White, radius = w * 0.10f, center = Offset(cx, cy))
                }
                "chemistry" -> {
                    // Stylized laboratory flask
                    val flask = Path().apply {
                        moveTo(w * 0.36f, h * 0.10f)
                        lineTo(w * 0.64f, h * 0.10f)
                        lineTo(w * 0.60f, h * 0.40f)
                        lineTo(w * 0.88f, h * 0.88f)
                        lineTo(w * 0.12f, h * 0.88f)
                        lineTo(w * 0.40f, h * 0.40f)
                        close()
                    }
                    val liquid = Path().apply {
                        moveTo(w * 0.26f, h * 0.64f)
                        lineTo(w * 0.74f, h * 0.64f)
                        lineTo(w * 0.85f, h * 0.85f)
                        lineTo(w * 0.15f, h * 0.85f)
                        close()
                    }
                    drawPath(liquid, color = accent.copy(alpha = 0.45f))
                    drawPath(flask, color = accent, style = Stroke(width = 2.8f, join = StrokeJoin.Round))
                    drawCircle(Color.White.copy(0.9f), radius = w * 0.06f, center = Offset(w * 0.44f, h * 0.72f))
                    drawCircle(accent, radius = w * 0.05f, center = Offset(w * 0.56f, h * 0.50f))
                }
                "mathematics", "maths" -> {
                    // Coordinate axes + glowing parabola curve
                    drawLine(accent.copy(0.45f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), strokeWidth = 2f)
                    drawLine(accent.copy(0.45f), Offset(w * 0.22f, 0f), Offset(w * 0.22f, h), strokeWidth = 2f)
                    val curve = Path().apply {
                        moveTo(w * 0.12f, h * 0.22f)
                        quadraticTo(w * 0.50f, h * 1.05f, w * 0.90f, h * 0.18f)
                    }
                    drawPath(curve, brush = Brush.horizontalGradient(listOf(PrimaryViolet, NeonPink)), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                }
                else -> {
                    // Double-helix DNA strand
                    val strand1 = Path()
                    val strand2 = Path()
                    for (i in 0..16) {
                        val t = i / 16f
                        val y = h * (0.06f + t * 0.88f)
                        val dx = sin(t * 2.2 * PI).toFloat() * w * 0.28f
                        val x1 = cx + dx
                        val x2 = cx - dx
                        if (i == 0) {
                            strand1.moveTo(x1, y)
                            strand2.moveTo(x2, y)
                        } else {
                            strand1.lineTo(x1, y)
                            strand2.lineTo(x2, y)
                        }
                        if (i % 3 == 0) {
                            drawLine(accent.copy(alpha = 0.55f), Offset(x1, y), Offset(x2, y), strokeWidth = 2f)
                        }
                    }
                    drawPath(strand1, color = accent, style = Stroke(width = 3f, cap = StrokeCap.Round))
                    drawPath(strand2, color = SecondaryCyan, style = Stroke(width = 3f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

data class SidebarNavItem(
    val routeKey: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Collapsible NEON ARENA sidebar for tablets, foldables, and landscape/desktop widths.
 */
@Composable
fun NeonDesktopSidebar(
    currentRouteKey: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = StudyArenaColors.current
    var collapsed by remember { mutableStateOf(false) }

    val items = remember {
        listOf(
            SidebarNavItem("home", "Dashboard", Icons.Rounded.Home),
            SidebarNavItem("learn", "Learn", Icons.Rounded.MenuBook),
            SidebarNavItem("arena", "Battle Arena", Icons.Rounded.Shield),
            SidebarNavItem("ai_quiz", "AI Hub", Icons.Rounded.AutoAwesome),
            SidebarNavItem("ai_tutor", "StudyArena AI", Icons.Rounded.Psychology),
            SidebarNavItem("mock_tests", "Mock Tests", Icons.Rounded.Assignment),
            SidebarNavItem("revision", "Revision Plan", Icons.Rounded.CalendarMonth),
            SidebarNavItem("flashcards", "Flashcards", Icons.Rounded.Style),
            SidebarNavItem("mistakes", "Mistakes", Icons.Rounded.MenuBook),
            SidebarNavItem("exams", "Target Exams", Icons.Rounded.School),
            SidebarNavItem("leaderboard", "Leaderboard", Icons.Rounded.Leaderboard),
            SidebarNavItem("performance", "Performance", Icons.Rounded.Insights),
            SidebarNavItem("saved", "Saved Questions", Icons.Rounded.Bookmark),
            SidebarNavItem("pro", "StudyArena Pro", Icons.Rounded.WorkspacePremium),
            SidebarNavItem("profile", "Profile", Icons.Rounded.Person),
            SidebarNavItem("settings", "Settings", Icons.Rounded.Settings)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(if (collapsed) 78.dp else 236.dp),
        color = extra.sidebarBg,
        border = BorderStroke(1.dp, extra.border.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 18.dp, horizontal = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween
            ) {
                StudyArenaLogoMark(size = 34.dp, showTitle = !collapsed)
                if (!collapsed) {
                    IconButton(onClick = { collapsed = true }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Collapse sidebar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (collapsed) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { collapsed = false }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Expand sidebar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            items.forEach { item ->
                val active = currentRouteKey == item.routeKey ||
                    (item.routeKey == "learn" && currentRouteKey.startsWith("learn")) ||
                    (item.routeKey == "arena" && currentRouteKey.startsWith("arena")) ||
                    (item.routeKey == "ai_quiz" && currentRouteKey.startsWith("ai_"))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) Brush.horizontalGradient(
                                listOf(PrimaryVioletDark.copy(alpha = 0.55f), PrimaryViolet.copy(alpha = 0.16f))
                            ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onNavigate(item.routeKey) }
                        .testTag("sidebar_${item.routeKey}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
                ) {
                    if (active && !collapsed) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(50))
                                .background(NeonPurple)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    } else if (!collapsed) {
                        Spacer(modifier = Modifier.width(13.dp))
                    }
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!collapsed) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
