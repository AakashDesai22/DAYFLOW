package com.dayflow.app.core.designsystem

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.domain.model.RecurrenceType
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DayflowGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalDayflowColors.current
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(ext.bgTop, ext.bgMid, ext.bgBottom)
                    )
                )
        )
        // Hardware-accelerated RenderEffect blur on Android 12+ and smooth radial gradient orbs on Android 11
        val useHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useHardwareBlur) Modifier.blur(60.dp) else Modifier)
        ) {
            val c1 = Offset(size.width * 0.14f, size.height * 0.10f)
            val r1 = size.width * 0.50f
            val c2 = Offset(size.width * 0.90f, size.height * 0.30f)
            val r2 = size.width * 0.54f
            val c3 = Offset(size.width * 0.20f, size.height * 0.85f)
            val r3 = size.width * 0.45f
            if (useHardwareBlur) {
                drawCircle(color = ext.ambientOrb1, radius = r1, center = c1)
                drawCircle(color = ext.ambientOrb2, radius = r2, center = c2)
                drawCircle(color = ext.ambientOrb1.copy(alpha = ext.ambientOrb1.alpha * 0.7f), radius = r3, center = c3)
            } else {
                drawCircle(
                    brush = Brush.radialGradient(listOf(ext.ambientOrb1, Color.Transparent), center = c1, radius = r1 * 1.35f),
                    radius = r1 * 1.35f,
                    center = c1
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(ext.ambientOrb2, Color.Transparent), center = c2, radius = r2 * 1.35f),
                    radius = r2 * 1.35f,
                    center = c2
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(ext.ambientOrb1.copy(alpha = ext.ambientOrb1.alpha * 0.7f), Color.Transparent), center = c3, radius = r3 * 1.35f),
                    radius = r3 * 1.35f,
                    center = c3
                )
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun DayflowGlassSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = DayflowRadius.lg,
    elevated: Boolean = false,
    tintColor: Color? = null,
    borderColor: Color? = null,
    shadowElevation: Dp = if (elevated) DayflowElevation.elevated else DayflowElevation.card,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalDayflowColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) DayflowMotion.pressScaleCard else 1f,
        animationSpec = DayflowMotion.standardSpring,
        label = "glassSurfaceScale"
    )
    val animatedShadow by animateDpAsState(
        targetValue = if (onClick != null && isPressed) DayflowElevation.subtle else shadowElevation,
        label = "glassSurfaceShadow"
    )
    val baseColor = tintColor ?: if (elevated) ext.glassElevated else ext.glassSurface
    val resolvedBorder = borderColor ?: ext.cardBorder
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = animatedShadow,
                shape = shape,
                ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.48f) else DeepNavy.copy(alpha = 0.12f),
                spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.48f) else DeepNavy.copy(alpha = 0.12f)
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = baseColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (ext.isDark) 0.07f else 0.36f),
                            Color.Transparent
                        )
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun DayflowGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = DayflowRadius.lg,
    elevated: Boolean = false,
    tintColor: Color? = null,
    borderColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    DayflowGlassSurface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = cornerRadius,
        elevated = elevated,
        tintColor = tintColor,
        borderColor = borderColor,
        contentColor = contentColor,
        contentPadding = contentPadding,
        content = content
    )
}

enum class DayflowButtonStyle {
    PRIMARY,
    TONAL,
    SUCCESS,
    DANGER
}

@Composable
fun DayflowGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DayflowButtonStyle = DayflowButtonStyle.PRIMARY,
    enabled: Boolean = true,
    cornerRadius: Dp = DayflowRadius.md,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val ext = LocalDayflowColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) DayflowMotion.pressScaleButton else 1f,
        animationSpec = DayflowMotion.standardSpring,
        label = "glassButtonScale"
    )

    val containerColor = when (style) {
        DayflowButtonStyle.PRIMARY -> MaterialTheme.colorScheme.primary
        DayflowButtonStyle.TONAL -> ext.glassElevated
        DayflowButtonStyle.SUCCESS -> SuccessGreen
        DayflowButtonStyle.DANGER -> DangerRed
    }
    val contentColor = when (style) {
        DayflowButtonStyle.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        DayflowButtonStyle.TONAL -> MaterialTheme.colorScheme.onSurface
        DayflowButtonStyle.SUCCESS, DayflowButtonStyle.DANGER -> Color.White
    }
    val border = if (style == DayflowButtonStyle.TONAL) {
        BorderStroke(1.dp, ext.cardBorder)
    } else null

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        border = border,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = contentPadding,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (style == DayflowButtonStyle.TONAL) 2.dp else 4.dp,
            pressedElevation = 1.dp
        ),
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        content = content
    )
}

@Composable
fun DayflowGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 42.dp
) {
    val ext = LocalDayflowColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) DayflowMotion.pressScaleIcon else 1f,
        animationSpec = DayflowMotion.standardSpring,
        label = "glassIconScale"
    )
    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(DayflowElevation.subtle, CircleShape, ambientColor = DeepNavy.copy(alpha = 0.1f))
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = ext.glassElevated,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DayflowGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val ext = LocalDayflowColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.28f else 0.14f)
        } else {
            ext.glassSurface
        },
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ext.cardBorder,
        label = "chipBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        label = "chipText"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(DayflowRadius.sm))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DayflowRadius.sm),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DayflowGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalDayflowColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) SageGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchThumb"
    )
    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, ext.cardBorder, CircleShape)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun DayflowGlassSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalDayflowColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DayflowRadius.md),
        color = ext.glassSurface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val pillColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    label = "segBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "segText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(DayflowRadius.sm))
                        .background(pillColor)
                        .clickable { onSelect(idx) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DayflowGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null
) {
    val ext = LocalDayflowColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it) } },
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        supportingText = supportingText,
        shape = RoundedCornerShape(DayflowRadius.md),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ext.glassElevated,
            unfocusedContainerColor = ext.glassSurface,
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            unfocusedBorderColor = ext.cardBorder
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DayflowGlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun DayflowGlassStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    DayflowGlassCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = DayflowRadius.lg,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(DayflowRadius.sm))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor)
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun DayflowGlassNavigationBar(
    items: List<GlassNavItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalDayflowColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = DayflowElevation.floatingNav,
                    shape = RoundedCornerShape(DayflowRadius.xl),
                    ambientColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else DeepNavy.copy(alpha = 0.16f),
                    spotColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else DeepNavy.copy(alpha = 0.16f)
                ),
            shape = RoundedCornerShape(DayflowRadius.xl),
            color = ext.glassElevated,
            border = BorderStroke(1.2.dp, ext.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (ext.isDark) 0.08f else 0.45f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = selectedRoute == item.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.24f else 0.13f)
                        } else Color.Transparent,
                        label = "navPillBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navContentColor"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.1f else 1f,
                        animationSpec = DayflowMotion.standardSpring,
                        label = "navIconScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pillColor)
                            .clickable { onSelect(item.route) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayflowGlassProgressCard(
    title: String,
    subtitle: String,
    completionPercent: Int,
    completedCount: Int,
    pendingCount: Int,
    overdueCount: Int,
    onOverdueClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (completionPercent / 100f).coerceIn(0f, 1f),
        animationSpec = DayflowMotion.standardSpring,
        label = "glassProgressArc"
    )
    val animatedPercent by animateIntAsState(
        targetValue = completionPercent.coerceIn(0, 100),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "glassPercentInt"
    )
    val animatedCompleted by animateIntAsState(
        targetValue = completedCount,
        animationSpec = tween(durationMillis = 280),
        label = "glassDoneInt"
    )
    val animatedPending by animateIntAsState(
        targetValue = pendingCount,
        animationSpec = tween(durationMillis = 280),
        label = "glassPendingInt"
    )
    val animatedOverdue by animateIntAsState(
        targetValue = overdueCount,
        animationSpec = tween(durationMillis = 280),
        label = "glassOverdueInt"
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val arcBrush = Brush.sweepGradient(
        listOf(SoftBlue, SageGreen, Lavender, SoftBlue)
    )

    DayflowGlassCard(
        modifier = modifier,
        elevated = true,
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = arcBrush,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$animatedPercent%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Flow",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassStatItem("Done", animatedCompleted.toString(), SuccessGreen)
                    GlassStatItem("Pending", animatedPending.toString(), SoftBlue)
                    GlassStatItem(
                        label = "Overdue",
                        value = animatedOverdue.toString(),
                        color = if (overdueCount > 0) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = if (overdueCount > 0) onOverdueClick else null
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassStatItem(
    label: String,
    value: String,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DayflowGlassTaskCard(
    details: TaskWithDetails,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onDeleteClick: (() -> Unit)? = null
) {
    val task = details.task
    val isDone = task.status == TaskStatus.COMPLETED
    val isOngoing = task.status == TaskStatus.ONGOING
    val isOverdue = task.status == TaskStatus.OVERDUE
    val isCancelled = task.status == TaskStatus.CANCELLED
    val statusColor = task.status.badgeColor()
    val priorityColor = task.priority.badgeColor()
    val categoryColor = details.category?.let { Color(it.colorHex) } ?: SoftBlue
    val ext = LocalDayflowColors.current

    var wasDone by remember(task.id) { mutableStateOf(isDone) }
    var highlightSuccess by remember(task.id) { mutableStateOf(false) }
    LaunchedEffect(isDone) {
        if (isDone && !wasDone) {
            highlightSuccess = true
            delay(550L)
            highlightSuccess = false
        }
        wasDone = isDone
    }

    val checkBg by animateColorAsState(
        targetValue = if (isDone) SuccessGreen else if (isOngoing) OngoingLavender.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(durationMillis = 240),
        label = "glassCheckBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = statusColor,
        animationSpec = tween(durationMillis = 240),
        label = "glassCheckBorder"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isDone) 1.08f else 1f,
        animationSpec = DayflowMotion.bouncySpring,
        label = "glassCheckScale"
    )
    val cardTint by animateColorAsState(
        targetValue = when {
            highlightSuccess -> SuccessGreen.copy(alpha = if (ext.isDark) 0.24f else 0.18f)
            isOngoing -> OngoingLavender.copy(alpha = if (ext.isDark) 0.14f else 0.10f)
            isOverdue -> DangerRed.copy(alpha = if (ext.isDark) 0.11f else 0.06f)
            else -> ext.glassSurface
        },
        animationSpec = tween(durationMillis = 320),
        label = "taskCardTint"
    )
    val cardBorder by animateColorAsState(
        targetValue = when {
            highlightSuccess -> SuccessGreen.copy(alpha = 0.72f)
            isOngoing -> OngoingLavender.copy(alpha = 0.55f)
            isOverdue -> DangerRed.copy(alpha = 0.48f)
            else -> ext.cardBorder
        },
        animationSpec = tween(durationMillis = 280),
        label = "taskCardBorder"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isDone || isCancelled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 220),
        label = "taskTitleColor"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val deleteHandler = onDeleteClick
        val showInlineDelete = deleteHandler != null && maxWidth >= 260.dp

        DayflowGlassCard(
            modifier = Modifier.animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            onClick = onClick,
            tintColor = cardTint,
            borderColor = cardBorder,
            cornerRadius = DayflowRadius.lg,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(26.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(
                            width = 2.dp,
                            color = checkBorder,
                            shape = CircleShape
                        )
                        .clickable(onClick = onToggleComplete),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isDone,
                        enter = scaleIn(animationSpec = DayflowMotion.bouncySpring) + fadeIn(tween(140)),
                        exit = scaleOut(tween(120)) + fadeOut(tween(120))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (!isDone && isOngoing) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(OngoingLavender)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = task.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDecoration = if (isDone || isCancelled) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOngoing) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Ongoing",
                                tint = OngoingLavender,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (showInlineDelete && deleteHandler != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            DayflowGlassIconButton(
                                onClick = deleteHandler,
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Task",
                                tint = DangerRed,
                                size = 32.dp
                            )
                        }
                    }

                    if (task.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val timeLabel = buildString {
                            if (showDate) {
                                append(DateTimeUtils.formatDate(task.scheduledDate))
                                append(" • ")
                            }
                            append(DateTimeUtils.formatTimeRange(task.startTime, task.endTime))
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOverdue) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        details.category?.let { cat ->
                            StatusBadge(label = cat.name, color = categoryColor)
                        }

                        if (task.status != TaskStatus.PENDING && task.status != TaskStatus.COMPLETED) {
                            StatusBadge(label = task.status.label, color = statusColor)
                        } else if (!isDone) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(priorityColor)
                            )
                        }

                        if (task.recurrenceRule != null && task.recurrenceRule.type != RecurrenceType.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Recurring",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    if (details.subtasks.isNotEmpty()) {
                        val doneSub = details.subtasks.count { it.isCompleted }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Subtasks $doneSub/${details.subtasks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayflowSwipeToDeleteContainer(
    itemKey: Any,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (onCardClickGuard: (() -> Unit) -> () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val revealWidthPx = remember(density) { with(density) { 108.dp.toPx() } }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    val offsetX = remember(itemKey) { Animatable(0f) }
    var isDeleting by remember(itemKey) { mutableStateOf(false) }

    val triggerDelete: () -> Unit = {
        if (!isDeleting) {
            isDeleting = true
            scope.launch {
                val targetOut = if (cardWidthPx > 0f) -cardWidthPx else -revealWidthPx * 3f
                offsetX.animateTo(targetOut, tween(durationMillis = 180))
                onDelete()
            }
        }
    }

    val revealProgress = ((-offsetX.value) / revealWidthPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
    ) {
        if (offsetX.value < -2f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(DayflowRadius.lg))
                    .background(DangerRed.copy(alpha = 0.88f + 0.12f * revealProgress))
                    .clickable(enabled = !isDeleting) { triggerDelete() }
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        val s = 0.82f + 0.18f * revealProgress
                        scaleX = s
                        scaleY = s
                        alpha = revealProgress
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(itemKey, cardWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (isDeleting) return@detectHorizontalDragGestures
                            val maxLeft = if (cardWidthPx > 0f) cardWidthPx else revealWidthPx * 2.5f
                            val next = (offsetX.value + dragAmount).coerceIn(-maxLeft, 0f)
                            if (dragAmount < 0f || offsetX.value < 0f) {
                                change.consume()
                                scope.launch { offsetX.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (!isDeleting) {
                                val fullDeleteThreshold = if (cardWidthPx > 0f) cardWidthPx * 0.56f else revealWidthPx * 2f
                                val draggedLeft = -offsetX.value
                                scope.launch {
                                    when {
                                        draggedLeft >= fullDeleteThreshold -> triggerDelete()
                                        draggedLeft >= revealWidthPx * 0.45f -> {
                                            offsetX.animateTo(
                                                -revealWidthPx,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                        else -> {
                                            offsetX.animateTo(0f, DayflowMotion.standardSpring)
                                        }
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            if (!isDeleting) {
                                scope.launch { offsetX.animateTo(0f, DayflowMotion.standardSpring) }
                            }
                        }
                    )
                }
        ) {
            content { action ->
                {
                    if (offsetX.value < -8f) {
                        scope.launch { offsetX.animateTo(0f, DayflowMotion.standardSpring) }
                    } else if (!isDeleting) {
                        action()
                    }
                }
            }
        }
    }
}

@Composable
fun DayflowGlassDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        DayflowGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            elevated = true,
            cornerRadius = DayflowRadius.xl,
            shadowElevation = DayflowElevation.dialog,
            contentPadding = PaddingValues(22.dp)
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            content()
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dismissButton != null) {
                    dismissButton()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                confirmButton()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayflowGlassBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalDayflowColors.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = DayflowRadius.xl, topEnd = DayflowRadius.xl),
        containerColor = if (ext.isDark) Color(0xF2192236) else Color(0xF5F6F9FF),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content
    )
}
