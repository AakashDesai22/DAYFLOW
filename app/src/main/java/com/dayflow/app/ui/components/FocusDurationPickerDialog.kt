package com.dayflow.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayflow.app.core.designsystem.DangerRed
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassDialog
import com.dayflow.app.core.designsystem.DayflowGlassIconButton
import com.dayflow.app.core.designsystem.DayflowRadius
import com.dayflow.app.focus.FocusTimerManager

val FOCUS_PRESET_MINUTES = listOf(15, 25, 30, 45, 60, 90)

fun formatFocusDurationShort(minutes: Int): String {
    val safe = minutes.coerceAtLeast(1)
    val hrs = safe / 60
    val mins = safe % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusDurationPresetRow(
    selectedMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomSelected = selectedMinutes !in FOCUS_PRESET_MINUTES
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FOCUS_PRESET_MINUTES.forEach { mins ->
            DayflowGlassChip(
                label = "${mins}m",
                selected = selectedMinutes == mins,
                onClick = { onSelectMinutes(mins) }
            )
        }
        DayflowGlassChip(
            label = if (isCustomSelected) "Custom (${formatFocusDurationShort(selectedMinutes)})" else "Custom",
            selected = isCustomSelected,
            leadingIcon = Icons.Rounded.Tune,
            onClick = onOpenCustomPicker
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusDurationPickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirmMinutes: (Int) -> Unit
) {
    val clampedInit = initialMinutes.coerceIn(1, FocusTimerManager.MAX_FOCUS_MINUTES)
    var hours by remember(initialMinutes) { mutableIntStateOf(clampedInit / 60) }
    var minutes by remember(initialMinutes) { mutableIntStateOf(clampedInit % 60) }

    val totalMinutes = hours * 60 + minutes
    val isValid = totalMinutes in 1..FocusTimerManager.MAX_FOCUS_MINUTES

    DayflowGlassDialog(
        onDismissRequest = onDismiss,
        title = "Custom Focus Duration",
        confirmButton = {
            DayflowGlassButton(
                onClick = { if (isValid) onConfirmMinutes(totalMinutes) },
                enabled = isValid
            ) {
                Text("Set Duration")
            }
        },
        dismissButton = {
            DayflowGlassButton(
                onClick = onDismiss,
                style = DayflowButtonStyle.TONAL
            ) {
                Text("Cancel")
            }
        }
    ) {
        Text(
            text = "Pick any focus length up to 8 hours.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TimeUnitStepperCard(
                label = "Hours",
                value = hours,
                onDecrement = { hours = (hours - 1).coerceAtLeast(0) },
                onIncrement = {
                    val nextHours = (hours + 1).coerceAtMost(8)
                    hours = nextHours
                    if (nextHours == 8) minutes = 0
                },
                modifier = Modifier.weight(1f)
            )
            TimeUnitStepperCard(
                label = "Minutes",
                value = minutes,
                onDecrement = {
                    minutes = if (minutes > 0) minutes - 1 else 59
                },
                onIncrement = {
                    if (hours < 8) {
                        minutes = if (minutes < 59) minutes + 1 else 0
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Quick minute adjustments",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 5, 10, 15, 30, 45).forEach { m ->
                DayflowGlassChip(
                    label = "${m}m",
                    selected = minutes == m,
                    onClick = {
                        if (hours == 8 && m > 0) hours = 7
                        minutes = m
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (!isValid) {
            Text(
                text = "Duration must be at least 1 minute.",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = DangerRed
            )
        } else {
            Text(
                text = "Total: ${formatFocusDurationShort(totalMinutes)} ($totalMinutes min)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TimeUnitStepperCard(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    DayflowGlassCard(
        modifier = modifier,
        cornerRadius = DayflowRadius.md,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                DayflowGlassIconButton(
                    onClick = onDecrement,
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label",
                    size = 34.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = value.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(10.dp))
                DayflowGlassIconButton(
                    onClick = onIncrement,
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase $label",
                    size = 34.dp
                )
            }
        }
    }
}
