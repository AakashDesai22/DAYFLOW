package com.dayflow.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dayflow.app.domain.model.TaskPriority
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.ThemeMode

@Immutable
data class DayflowExtendedColors(
    val success: Color = SuccessGreen,
    val warning: Color = WarningAmber,
    val danger: Color = DangerRed,
    val accent: Color = SoftBlue,
    val secondary: Color = SageGreen,
    val cardBorder: Color = OutlineLight
)

val LocalDayflowColors = staticCompositionLocalOf { DayflowExtendedColors() }

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1E7F5),
    onPrimaryContainer = DeepNavy,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EFE9),
    onSecondaryContainer = Color(0xFF1F3B2C),
    tertiary = SoftBlue,
    onTertiary = DeepNavy,
    tertiaryContainer = Color(0xFFE3EFFB),
    onTertiaryContainer = Color(0xFF1C3554),
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = DangerRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftBlue,
    onPrimary = BackgroundDark,
    primaryContainer = Color(0xFF2B3858),
    onPrimaryContainer = Color(0xFFDCE7FA),
    secondary = SageGreen,
    onSecondary = BackgroundDark,
    secondaryContainer = Color(0xFF284234),
    onSecondaryContainer = Color(0xFFD5EBE0),
    tertiary = SoftBlue,
    onTertiary = BackgroundDark,
    tertiaryContainer = Color(0xFF263B55),
    onTertiaryContainer = Color(0xFFD8E9FA),
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = DangerRed,
    onError = BackgroundDark
)

val DayflowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
    val extended = DayflowExtendedColors(
        cardBorder = if (isDark) OutlineDark else OutlineLight
    )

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
