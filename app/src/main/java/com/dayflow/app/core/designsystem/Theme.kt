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
import androidx.compose.ui.unit.dp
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
    val lavender: Color = SoftLavender,
    val secondary: Color = SageGreen,
    val cardBorder: Color = GlassBorderLight,
    val glassSurface: Color = GlassSurfaceLight,
    val glassElevated: Color = GlassElevatedLight,
    val glassTint: Color = GlassTintLight,
    val bgTop: Color = IcyBlueLight,
    val bgMid: Color = LavenderMistLight,
    val bgBottom: Color = BlueGrayLight,
    val ambientOrb1: Color = Color(0x5584A9F5),
    val ambientOrb2: Color = Color(0x4DA794F0)
)

val LocalDayflowColors = staticCompositionLocalOf { DayflowExtendedColors() }

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FA),
    onPrimaryContainer = DeepNavy,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF1E9),
    onSecondaryContainer = Color(0xFF1B3A2C),
    tertiary = SoftLavender,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEBE6FD),
    onTertiaryContainer = Color(0xFF2D225A),
    background = CoolWhiteLight,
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
    primary = Color(0xFF9AB9FF),
    onPrimary = DeepNavyDark,
    primaryContainer = Color(0xFF283659),
    onPrimaryContainer = Color(0xFFE2ECFF),
    secondary = Color(0xFF79C7A8),
    onSecondary = DeepNavyDark,
    secondaryContainer = Color(0xFF213C33),
    onSecondaryContainer = Color(0xFFD8F3E8),
    tertiary = Color(0xFFB3A5F8),
    onTertiary = DeepNavyDark,
    tertiaryContainer = Color(0xFF2E2952),
    onTertiaryContainer = Color(0xFFE9E4FF),
    background = DeepNavyDark,
    onBackground = TextPrimaryDark,
    surface = GlassElevatedDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF26314A),
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = DangerRed,
    onError = DeepNavyDark
)

val DayflowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
            cardBorder = GlassBorderDark,
            glassSurface = GlassSurfaceDark,
            glassElevated = GlassElevatedDark,
            glassTint = GlassTintDark,
            bgTop = DeepNavyDark,
            bgMid = MutedCharcoalDark,
            bgBottom = SlateDark,
            ambientOrb1 = Color(0x385886E6),
            ambientOrb2 = Color(0x338F7CE2)
        )
    } else {
        DayflowExtendedColors(
            isDark = false,
            cardBorder = GlassBorderLight,
            glassSurface = GlassSurfaceLight,
            glassElevated = GlassElevatedLight,
            glassTint = GlassTintLight,
            bgTop = IcyBlueLight,
            bgMid = LavenderMistLight,
            bgBottom = BlueGrayLight,
            ambientOrb1 = Color(0x5584A9F5),
            ambientOrb2 = Color(0x4DA794F0)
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
    TaskStatus.ONGOING -> WarningAmber
    TaskStatus.COMPLETED -> SuccessGreen
    TaskStatus.OVERDUE -> DangerRed
    TaskStatus.CANCELLED -> Color(0xFF8A94A6)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
