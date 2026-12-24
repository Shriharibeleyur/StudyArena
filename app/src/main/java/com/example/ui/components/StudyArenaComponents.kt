package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ActiveBorderViolet
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDark
import com.example.ui.theme.PrimaryVioletDeep
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.SecondaryCyanDark
import com.example.ui.theme.StatDisplayMedium
import com.example.ui.theme.StudyArenaColors
import com.example.util.Gamification

@Composable
fun StudyArenaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = StudyArenaColors.current.cardBg,
    borderColor: Color = StudyArenaColors.current.border,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "card_press_scale"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, if (onClick != null && pressed) ActiveBorderViolet else borderColor),
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "gradient_button",
    colors: List<Color> = listOf(PrimaryVioletDeep, NeonPurple)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "btn_press_scale"
    )
    val brush = if (enabled) {
        Brush.linearGradient(colors)
    } else {
        Brush.horizontalGradient(
            listOf(
                StudyArenaColors.current.elevatedSurface,
                StudyArenaColors.current.elevatedSurface
            )
        )
    }
    Box(
        modifier = modifier
            .scale(scale)
            .height(52.dp)
            .then(
                if (enabled) Modifier.shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = PrimaryViolet.copy(alpha = 0.26f),
                    spotColor = NeonPurple.copy(alpha = 0.28f)
                ) else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.22f) else StudyArenaColors.current.border,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .testTag(testTag)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OutlineActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "outline_button",
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = StudyArenaColors.current.border
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp).testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = StudyArenaColors.current.elevatedSurface.copy(alpha = 0.72f),
            contentColor = accentColor,
            disabledContainerColor = StudyArenaColors.current.elevatedSurface.copy(alpha = 0.35f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, if (enabled) borderColor else StudyArenaColors.current.border.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    showBorder: Boolean = true,
    borderColor: Color = ActiveBorderViolet,
    modifier: Modifier = Modifier
) {
    val avatar = Gamification.avatarById(avatarId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(avatar.primaryColor, avatar.secondaryColor))
            )
            .then(
                if (showBorder) Modifier.border(2.dp, borderColor, CircleShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = avatar.icon,
            contentDescription = "${avatar.label} avatar",
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun RankBadge(
    rankName: String,
    modifier: Modifier = Modifier
) {
    val tier = Gamification.ranks.firstOrNull { it.name.equals(rankName, ignoreCase = true) }
        ?: Gamification.ranks.first()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tier.color.copy(alpha = 0.14f))
            .border(1.dp, tier.color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Gamification.rankIcon(tier.name),
            contentDescription = "${tier.name} rank",
            tint = tier.color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = tier.name,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tier.color
        )
    }
}

/**
 * NEON ARENA angular lightning-S vector logo + two-tone wordmark ("Study" white, "Arena" neon purple).
 */
@Composable
fun StudyArenaLogoMark(
    size: Dp = 36.dp,
    showTitle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = StudyArenaColors.current.isDark
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = PrimaryViolet.copy(alpha = 0.35f),
                    spotColor = NeonPink.copy(alpha = 0.3f)
                )
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1A103B), Color(0xFF2B125E))
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(listOf(PrimaryViolet, NeonPink)),
                    shape = RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
                val w = this.size.width
                val h = this.size.height
                // Stylized angular lightning bolt forming an "S" silhouette
                val boltPath = Path().apply {
                    moveTo(w * 0.72f, h * 0.04f)
                    lineTo(w * 0.22f, h * 0.46f)
                    lineTo(w * 0.56f, h * 0.46f)
                    lineTo(w * 0.28f, h * 0.96f)
                    lineTo(w * 0.80f, h * 0.52f)
                    lineTo(w * 0.46f, h * 0.52f)
                    close()
                }
                // Soft outer neon stroke
                drawPath(
                    path = boltPath,
                    color = NeonPink.copy(alpha = 0.45f),
                    style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Core violet-to-pink gradient bolt
                drawPath(
                    path = boltPath,
                    brush = Brush.linearGradient(
                        colors = listOf(PrimaryViolet, NeonPurple, NeonPink),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            }
        }
        if (showTitle) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Study")
                    }
                    withStyle(
                        SpanStyle(
                            color = NeonPurple,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Arena")
                    }
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    letterSpacing = (-0.3).sp
                )
            )
        }
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    label: String,
    sublabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 10.dp,
    accentStart: Color = PrimaryViolet,
    accentEnd: Color = SecondaryCyan
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "ring_progress"
    )
    val trackColor = StudyArenaColors.current.elevatedSurface
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val diameter = this.size.minDimension
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentStart, accentEnd, accentStart)),
                    startAngle = -90f,
                    sweepAngle = animated * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = StatDisplayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AnimatedLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    brush: Brush = Brush.horizontalGradient(listOf(PrimaryViolet, NeonPink)),
    trackColor: Color = StudyArenaColors.current.elevatedSurface
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(0.03f))
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(brush)
            )
        }
    }
}

@Composable
fun LearningProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    AnimatedLinearProgress(
        progress = progress,
        modifier = modifier,
        height = height,
        brush = Brush.horizontalGradient(listOf(SecondaryCyanDark, SecondaryCyan))
    )
}

enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    LEARN("learn", "Learn", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    ARENA("arena", "Arena", Icons.Rounded.Shield, Icons.Rounded.Shield),
    AI_QUIZ("ai_quiz", "AI Hub", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun FloatingBottomNavBar(
    currentRoute: String,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = StudyArenaColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = PrimaryViolet.copy(alpha = 0.18f),
                    spotColor = NeonPurple.copy(alpha = 0.15f)
                ),
            shape = RoundedCornerShape(24.dp),
            color = extra.sidebarBg.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, PrimaryViolet.copy(alpha = 0.32f))
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route ||
                        (tab == MainTab.LEARN && currentRoute.startsWith("learn")) ||
                        (tab == MainTab.ARENA && currentRoute.startsWith("arena")) ||
                        (tab == MainTab.AI_QUIZ && (currentRoute.startsWith("ai_") || currentRoute == "mistakes" || currentRoute == "flashcards" || currentRoute == "revision"))

                    if (tab == MainTab.ARENA) {
                        Spacer(modifier = Modifier.width(66.dp))
                    } else {
                        val pillAlpha by animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = spring(),
                            label = "nav_pill"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PrimaryViolet.copy(alpha = 0.16f * pillAlpha))
                                .clickable { onSelectTab(tab) }
                                .testTag("nav_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) NeonPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) NeonPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Prominent elevated center Arena button
        val arenaSelected = currentRoute == MainTab.ARENA.route || currentRoute.startsWith("arena")
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-14).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = NeonPurple.copy(alpha = 0.45f),
                        spotColor = NeonPink.copy(alpha = 0.4f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(PrimaryVioletDark, PrimaryViolet, NeonPink))
                    )
                    .border(
                        width = if (arenaSelected) 2.5.dp else 1.5.dp,
                        color = if (arenaSelected) Color.White else Color.White.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                    .clickable { onSelectTab(MainTab.ARENA) }
                    .testTag("nav_arena"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Battle Arena",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Arena",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (arenaSelected) NeonPurple else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
