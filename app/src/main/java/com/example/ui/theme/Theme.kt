package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class StudyArenaExtraColors(
    val cardBg: Color,
    val secondaryBg: Color,
    val sidebarBg: Color,
    val elevatedSurface: Color,
    val inputBg: Color,
    val modalBg: Color,
    val border: Color,
    val activeBorder: Color,
    val cyanBorder: Color,
    val mutedText: Color,
    val success: Color,
    val correct: Color,
    val error: Color,
    val warning: Color,
    val xpGold: Color,
    val cyan: Color,
    val pink: Color,
    val physics: Color,
    val chemistry: Color,
    val maths: Color,
    val biology: Color,
    val isDark: Boolean
)

val LocalStudyArenaColors = staticCompositionLocalOf {
    StudyArenaExtraColors(
        cardBg = CardBg,
        secondaryBg = BgSecondary,
        sidebarBg = SidebarBg,
        elevatedSurface = ElevatedSurface,
        inputBg = InputBg,
        modalBg = ModalBg,
        border = BorderColor,
        activeBorder = ActiveBorderViolet,
        cyanBorder = CyanBorder,
        mutedText = TextMutedDark,
        success = SuccessGreen,
        correct = CorrectEmerald,
        error = ErrorRed,
        warning = WarningAmber,
        xpGold = XpGold,
        cyan = SecondaryCyan,
        pink = NeonPink,
        physics = PhysicsBlue,
        chemistry = ChemistryEmerald,
        maths = MathsViolet,
        biology = BiologyTeal,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281952),
    onPrimaryContainer = PrimaryVioletLight,
    secondary = SecondaryCyan,
    onSecondary = Color(0xFF042128),
    secondaryContainer = Color(0xFF0C3442),
    onSecondaryContainer = SecondaryCyan,
    tertiary = NeonPink,
    onTertiary = Color(0xFF2A082E),
    background = BgMain,
    onBackground = TextPrimaryDark,
    surface = CardBg,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = BgMain,
    surfaceContainerLow = BgSecondary,
    surfaceContainer = CardBg,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = Color(0xFF232952),
    outline = BorderColor,
    outlineVariant = Color(0xFF1F2442),
    error = ErrorRed,
    onError = Color(0xFF2E0710)
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryVioletDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B1A99),
    secondary = SecondaryCyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF0E4958),
    tertiary = Color(0xFF9333EA),
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = TextPrimaryLight,
    surface = LightCardBg,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBgSecondary,
    surfaceContainer = LightCardBg,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = Color(0xFFDDE4F2),
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val StudyArenaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun StudyArenaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) {
        StudyArenaExtraColors(
            cardBg = CardBg,
            secondaryBg = BgSecondary,
            sidebarBg = SidebarBg,
            elevatedSurface = ElevatedSurface,
            inputBg = InputBg,
            modalBg = ModalBg,
            border = BorderColor,
            activeBorder = ActiveBorderViolet,
            cyanBorder = CyanBorder,
            mutedText = TextMutedDark,
            success = SuccessGreen,
            correct = CorrectEmerald,
            error = ErrorRed,
            warning = WarningAmber,
            xpGold = XpGold,
            cyan = SecondaryCyan,
            pink = NeonPink,
            physics = PhysicsBlue,
            chemistry = ChemistryEmerald,
            maths = MathsViolet,
            biology = BiologyTeal,
            isDark = true
        )
    } else {
        StudyArenaExtraColors(
            cardBg = LightCardBg,
            secondaryBg = LightBgSecondary,
            sidebarBg = Color.White,
            elevatedSurface = LightElevated,
            inputBg = Color(0xFFF1F5F9),
            modalBg = Color.White,
            border = LightBorder,
            activeBorder = PrimaryVioletDark,
            cyanBorder = SecondaryCyanDark,
            mutedText = Color(0xFF64748B),
            success = Color(0xFF16A34A),
            correct = Color(0xFF059669),
            error = Color(0xFFE11D48),
            warning = Color(0xFFD97706),
            xpGold = Color(0xFFD97706),
            cyan = SecondaryCyanDark,
            pink = Color(0xFFC026D3),
            physics = Color(0xFF0284C7),
            chemistry = Color(0xFF059669),
            maths = PrimaryVioletDark,
            biology = BiologyTeal,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalStudyArenaColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudyArenaTypography,
            shapes = StudyArenaShapes,
            content = content
        )
    }
}

object StudyArenaColors {
    val current: StudyArenaExtraColors
        @Composable get() = LocalStudyArenaColors.current
}
