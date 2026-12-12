package com.dayflow.app.core.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.core.view.WindowCompat
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.ThemeMode

@Immutable
data class DayflowExtendedColors(
    val isDark: Boolean = false,
    val success: Color = SuccessGreen,
    val warning: Color = WarningAmber,
    val danger: Color = DangerRed,
    val accent: Color = SoftBlue,
    val lavender: Color = Lavender,
    val secondary: Color = SageGreen,
    val mint: Color = MutedMint,
    val cardBorder: Color = GlassBorderLight,
    val glassSurface: Color = GlassSurfaceLight,
    val glassElevated: Color = GlassElevatedLight,
    val glassTint: Color = GlassTintLight,
    val bgTop: Color = IcyBlue,
    val bgMid: Color = LavenderMistLight,
    val bgBottom: Color = BackgroundLight,
    val ambientOrb1: Color = Color(0x5283A9D5),
    val ambientOrb2: Color = Color(0x57C8BDF2)
)

val LocalDayflowColors = staticCompositionLocalOf { DayflowExtendedColors() }

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FA),
    onPrimaryContainer = DeepNavy,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFF0E7),
    onSecondaryContainer = Color(0xFF1D3B2C),
    tertiary = Lavender,
    onTertiary = DeepNavy,
    tertiaryContainer = Color(0xFFEDE8FC),
    onTertiaryContainer = Color(0xFF2E2359),
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = GlassElevatedLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFE3EAF6),
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = DangerRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftBlue,
    onPrimary = DeepNavyDark,
    primaryContainer = Color(0xFF28375A),
    onPrimaryContainer = Color(0xFFE2ECFF),
    secondary = SageGreen,
    onSecondary = DeepNavyDark,
    secondaryContainer = Color(0xFF213C33),
    onSecondaryContainer = Color(0xFFD7EFE4),
    tertiary = SoftLavenderDark,
    onTertiary = DeepNavyDark,
    tertiaryContainer = Color(0xFF2E2952),
    onTertiaryContainer = Color(0xFFE9E4FF),
    background = DeepNavyDark,
    onBackground = TextPrimaryDark,
    surface = GlassElevatedDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF253048),
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = DangerRed,
    onError = DeepNavyDark
)

val DayflowShapes = Shapes(
    small = RoundedCornerShape(DayflowRadius.sm),
    medium = RoundedCornerShape(DayflowRadius.md),
    large = RoundedCornerShape(DayflowRadius.lg),
    extraLarge = RoundedCornerShape(DayflowRadius.xl)
)

@Composable
fun DayflowTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extended = if (isDark) {
        DayflowExtendedColors(
            isDark = true,
            lavender = SoftLavenderDark,
            cardBorder = GlassBorderDark,
            glassSurface = GlassSurfaceDark,
            glassElevated = GlassElevatedDark,
            glassTint = GlassTintDark,
            bgTop = DeepNavyDark,
            bgMid = MutedCharcoalDark,
            bgBottom = SlateDark,
            ambientOrb1 = Color(0x3B83A9D5),
            ambientOrb2 = Color(0x36C8BDF2)
        )
    } else {
        DayflowExtendedColors(
            isDark = false,
            cardBorder = GlassBorderLight,
            glassSurface = GlassSurfaceLight,
            glassElevated = GlassElevatedLight,
            glassTint = GlassTintLight,
            bgTop = IcyBlue,
            bgMid = LavenderMistLight,
            bgBottom = BackgroundLight,
            ambientOrb1 = Color(0x5483A9D5),
            ambientOrb2 = Color(0x5CC8BDF2)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalDayflowColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DayflowTypography,
            shapes = DayflowShapes,
            content = content
        )
    }
}

fun TaskPriority.badgeColor(): Color = when (this) {
    TaskPriority.LOW -> SageGreen
    TaskPriority.MEDIUM -> SoftBlue
    TaskPriority.HIGH -> WarningAmber
    TaskPriority.URGENT -> DangerRed
}

fun TaskStatus.badgeColor(): Color = when (this) {
    TaskStatus.PENDING -> SoftBlue
    TaskStatus.ONGOING -> OngoingLavender
    TaskStatus.COMPLETED -> SuccessGreen
    TaskStatus.OVERDUE -> DangerRed
    TaskStatus.CANCELLED -> Color(0xFF8A94A6)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
