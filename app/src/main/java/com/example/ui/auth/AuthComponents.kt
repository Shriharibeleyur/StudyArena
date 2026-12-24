package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.StudyArenaLogoMark
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CardBg
import com.example.ui.theme.CorrectEmerald
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBg
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.PrimaryVioletDeep
import com.example.ui.theme.SecondaryCyan
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.WarningAmber

/**
 * Shared responsive Neon Arena shell for all authentication screens.
 * Uses a split showcase + card layout on expanded screens (>= 840dp) and
 * a compact keyboard-friendly vertical card on mobile.
 */
@Composable
fun NeonAuthResponsiveShell(
    cardContent: @Composable ColumnScope.() -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        // Subtle violet & cyan ambient radial lighting
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PrimaryViolet.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.16f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.2f, size.height * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SecondaryCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.84f),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.85f, size.height * 0.84f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    // Left branding showcase
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        StudyArenaLogoMark(size = 52.dp, showTitle = true)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Study. Battle. Conquer.",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SecondaryCyan
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Turn exam prep into a competitive arena",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryDark
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Generate AI quizzes from your PDFs, challenge friends to live 1v1 battles, and master weak topics with smart analytics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        NeonAuthHeroBanner(modifier = Modifier.fillMaxWidth().height(230.dp))
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AuthShowcaseBadge(Icons.Rounded.AutoAwesome, "AI PDF Quizzes", PrimaryViolet, Modifier.weight(1f))
                            AuthShowcaseBadge(Icons.Rounded.Shield, "1v1 Battles", SecondaryCyan, Modifier.weight(1f))
                            AuthShowcaseBadge(Icons.Rounded.TrendingUp, "Smart Analytics", CorrectEmerald, Modifier.weight(1f))
                        }
                    }

                    // Right authentication card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = entered,
                            enter = fadeIn(tween(260))
                        ) {
                            NeonAuthCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp),
                                content = cardContent
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    StudyArenaLogoMark(size = 44.dp, showTitle = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Study. Battle. Conquer.",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = SecondaryCyan
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    AnimatedVisibility(
                        visible = entered,
                        enter = fadeIn(tween(260))
                    ) {
                        NeonAuthCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp),
                            content = cardContent
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun NeonAuthHeroBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                1.dp,
                Brush.linearGradient(listOf(PrimaryViolet.copy(alpha = 0.55f), SecondaryCyan.copy(alpha = 0.45f))),
                RoundedCornerShape(20.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_welcome_hero),
            contentDescription = "StudyArena futuristic learning arena",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, BgMain.copy(alpha = 0.72f)))
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(BgSecondary.copy(alpha = 0.85f))
                .border(1.dp, SecondaryCyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SecondaryCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Competitive Exam Prep Platform",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryDark
            )
        }
    }
}

@Composable
private fun AuthShowcaseBadge(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CardBg.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimaryDark,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NeonAuthCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = CardBg,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(PrimaryViolet.copy(alpha = 0.42f), BorderColor, SecondaryCyan.copy(alpha = 0.25f))
            )
        ),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
fun NeonAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String = "auth_text_field"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            isError = !errorText.isNullOrBlank(),
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) {
                { Text(placeholder, color = TextSecondaryDark.copy(alpha = 0.6f)) }
            } else null,
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (!errorText.isNullOrBlank()) ErrorRed else SecondaryCyan.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (isPassword && onTogglePasswordVisibility != null) {
                {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        modifier = Modifier.testTag("${testTag}_toggle_visibility")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = TextSecondaryDark
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = InputBg,
                unfocusedContainerColor = InputBg,
                disabledContainerColor = InputBg.copy(alpha = 0.6f),
                errorContainerColor = InputBg,
                focusedBorderColor = PrimaryViolet,
                unfocusedBorderColor = BorderColor,
                errorBorderColor = ErrorRed,
                focusedLabelColor = SecondaryCyan,
                unfocusedLabelColor = TextSecondaryDark,
                errorLabelColor = ErrorRed,
                focusedTextColor = TextPrimaryDark,
                unfocusedTextColor = TextPrimaryDark,
                cursorColor = SecondaryCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        AnimatedVisibility(
            visible = !errorText.isNullOrBlank(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120))
        ) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun PasswordStrengthMeter(
    evaluation: PasswordEvaluation,
    modifier: Modifier = Modifier
) {
    val barColor by animateColorAsState(
        targetValue = when (evaluation.strength) {
            PasswordStrength.EMPTY -> BorderColor
            PasswordStrength.WEAK -> ErrorRed
            PasswordStrength.FAIR -> WarningAmber
            PasswordStrength.GOOD -> SecondaryCyan
            PasswordStrength.STRONG -> CorrectEmerald
        },
        animationSpec = tween(220),
        label = "pwd_strength_color"
    )
    val animatedScore by animateFloatAsState(
        targetValue = evaluation.strength.score,
        animationSpec = spring(stiffness = 380f),
        label = "pwd_strength_score"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (evaluation.strength != PasswordStrength.EMPTY) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InputBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedScore.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(barColor)
                    )
                }
                Text(
                    text = evaluation.strength.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = barColor
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PasswordRuleRow("At least 8 characters", evaluation.hasMinLength)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PasswordRuleRow("Uppercase (A-Z)", evaluation.hasUppercase, Modifier.weight(1f))
                PasswordRuleRow("Lowercase (a-z)", evaluation.hasLowercase, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PasswordRuleRow("Number (0-9)", evaluation.hasDigit, Modifier.weight(1f))
                PasswordRuleRow("Symbol (!@#\$)", evaluation.hasSpecial, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PasswordRuleRow(
    label: String,
    met: Boolean,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (met) CorrectEmerald else TextSecondaryDark.copy(alpha = 0.7f),
        animationSpec = tween(180),
        label = "pwd_rule_tint"
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (met) "$label met" else "$label not met",
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

enum class AuthBannerType { ERROR, SUCCESS, INFO }

@Composable
fun AuthInlineBanner(
    message: String,
    type: AuthBannerType = AuthBannerType.ERROR,
    modifier: Modifier = Modifier
) {
    val (accent, icon) = when (type) {
        AuthBannerType.ERROR -> ErrorRed to Icons.Rounded.ErrorOutline
        AuthBannerType.SUCCESS -> CorrectEmerald to Icons.Rounded.CheckCircle
        AuthBannerType.INFO -> SecondaryCyan to Icons.Rounded.Info
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (type == AuthBannerType.INFO) TextPrimaryDark else accent
            )
        }
    }
}

@Composable
fun AuthLoadingButton(
    text: String,
    loadingText: String,
    isLoading: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val canClick = enabled && !isLoading
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (canClick || isLoading) {
                    Brush.linearGradient(listOf(PrimaryVioletDeep, PrimaryViolet, NeonPurple))
                } else {
                    Brush.linearGradient(listOf(InputBg, InputBg))
                }
            )
            .border(
                1.dp,
                if (canClick || isLoading) Color.White.copy(alpha = 0.22f) else BorderColor,
                RoundedCornerShape(14.dp)
            )
            .clickable(enabled = canClick, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.2.dp
                )
                Text(
                    text = loadingText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (canClick) Color.White else TextSecondaryDark.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun SocialDivider(label: String = "Or continue with") {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryDark
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
    }
}

@Composable
fun GoogleAuthOutlineButton(
    isLoading: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String = "google_sign_in_button",
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SecondaryCyan.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = InputBg,
            contentColor = TextPrimaryDark,
            disabledContainerColor = InputBg.copy(alpha = 0.55f),
            disabledContentColor = TextSecondaryDark
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = SecondaryCyan,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Connecting to Google...", style = MaterialTheme.typography.labelLarge)
        } else {
            Icon(
                imageVector = Icons.Rounded.Login,
                contentDescription = null,
                tint = SecondaryCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Continue with Google",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimaryDark
            )
        }
    }
}

@Composable
fun GlowingAuthHeroIcon(
    icon: ImageVector,
    tint: Color,
    glowColor: Color,
    contentDescription: String,
    badgeIcon: ImageVector? = null,
    badgeColor: Color = CorrectEmerald
) {
    val transition = rememberInfiniteTransition(label = "auth_icon_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .size(92.dp)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(glowColor.copy(alpha = 0.34f), Color.Transparent))
                )
        )
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(InputBg)
                .border(1.5.dp, glowColor.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
        }
        if (badgeIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(CardBg)
                    .border(1.5.dp, badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun AuthEnvelopeVisual(showSuccessBadge: Boolean = false) {
    GlowingAuthHeroIcon(
        icon = Icons.Rounded.Email,
        tint = SecondaryCyan,
        glowColor = PrimaryViolet,
        contentDescription = if (showSuccessBadge) "Email sent confirmation" else "Verify your email",
        badgeIcon = if (showSuccessBadge) Icons.Rounded.CheckCircle else null,
        badgeColor = CorrectEmerald
    )
}

@Composable
fun AuthLockVisual() {
    GlowingAuthHeroIcon(
        icon = Icons.Rounded.Lock,
        tint = NeonPurple,
        glowColor = PrimaryViolet,
        contentDescription = "Password reset lock"
    )
}

@Composable
fun AuthSuccessCheckVisual() {
    GlowingAuthHeroIcon(
        icon = Icons.Rounded.CheckCircle,
        tint = CorrectEmerald,
        glowColor = CorrectEmerald,
        contentDescription = "Password updated successfully"
    )
}

@Composable
fun AuthTextLinkRow(
    prefix: String,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryDark
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
            color = SecondaryCyan
        )
    }
}
