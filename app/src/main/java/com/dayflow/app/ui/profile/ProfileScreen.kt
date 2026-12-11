package com.dayflow.app.ui.profile

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.app.core.designsystem.DayflowCard
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.domain.model.ThemeMode
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onOpenAnalytics: () -> Unit,
    onOpenFocus: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val snackbarHostState = remember { SnackbarHostState() }

    var hasNotifPermission by remember { mutableStateOf(PermissionHelper.hasNotificationPermission(context)) }
    var canExactAlarm by remember { mutableStateOf(PermissionHelper.canScheduleExactAlarms(context)) }
    var ignoringBattery by remember { mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = PermissionHelper.hasNotificationPermission(context)
                canExactAlarm = PermissionHelper.canScheduleExactAlarms(context)
                ignoringBattery = PermissionHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportBackupToUri(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.inspectBackupFromUri(it) }
    }

    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showMorningTimePicker by remember { mutableStateOf(false) }
    var showEveningTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("DAYFLOW • Your Day. Your Plan. Your Flow.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Quick shortcuts to Analytics & Focus Mode
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DayflowCard(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Analytics, contentDescription = null, tint = SoftBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Analytics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Charts & streaks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    DayflowCard(onClick = onOpenFocus, modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = SageGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Focus Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Deep work timer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Personalization & Theme
            item {
                DayflowCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Personalization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Display name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { viewModel.updateUserName(nameInput) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Save")
                            }
                        }

                        Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.updateThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                                ) {
                                    Text(mode.label.replace(" Default", ""))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Show completed tasks on Home", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Keep finished items visible on today's dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.showCompletedTasksOnHome,
                                onCheckedChange = viewModel::updateShowCompletedOnHome
                            )
                        }
                    }
                }
            }

            // Summaries & Focus defaults
            item {
                DayflowCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Daily Summaries & Focus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Morning Agenda", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                TextButton(onClick = { showMorningTimePicker = true }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Scheduled at ${DateTimeUtils.formatTime(LocalTime.of(prefs.morningSummaryHour, prefs.morningSummaryMinute))}")
                                }
                            }
                            Switch(
                                checked = prefs.morningSummaryEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateMorningSummary(enabled, prefs.morningSummaryHour, prefs.morningSummaryMinute)
                                }
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Evening Pending Summary", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                TextButton(onClick = { showEveningTimePicker = true }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Scheduled at ${DateTimeUtils.formatTime(LocalTime.of(prefs.eveningSummaryHour, prefs.eveningSummaryMinute))}")
                                }
                            }
                            Switch(
                                checked = prefs.eveningSummaryEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateEveningSummary(enabled, prefs.eveningSummaryHour, prefs.eveningSummaryMinute)
                                }
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Overdue Task Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Notify when overdue tasks need rescheduling", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.overdueAlertsEnabled,
                                onCheckedChange = viewModel::updateOverdueAlerts
                            )
                        }

                        HorizontalDivider()

                        Text("Default Focus Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45, 60).forEach { mins ->
                                FilterChip(
                                    selected = prefs.defaultFocusMinutes == mins,
                                    onClick = { viewModel.updateDefaultFocusMinutes(mins) },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }
                }
            }

            // Android 13 / OxygenOS 13 Notification & Battery Guide
            item {
                DayflowCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Notifications & Battery (Android 13)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        PermissionStatusRow(
                            title = "Notifications Permission",
                            subtitle = "Required on Android 13+ to show reminders and daily summaries.",
                            isGranted = hasNotifPermission,
                            actionLabel = if (hasNotifPermission) "Settings" else "Grant",
                            onAction = {
                                if (!hasNotifPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
                                }
                            }
                        )

                        HorizontalDivider()

                        PermissionStatusRow(
                            title = "Exact Alarms",
                            subtitle = "Allows AlarmManager to fire task reminders at the exact minute. Falls back to inexact alarms if disabled.",
                            isGranted = canExactAlarm,
                            actionLabel = "Configure",
                            onAction = {
                                context.startActivity(PermissionHelper.exactAlarmSettingsIntent(context))
                            }
                        )

                        HorizontalDivider()

                        PermissionStatusRow(
                            title = "Battery Optimization (OxygenOS 13)",
                            subtitle = "On OnePlus Nord 2 / OxygenOS, set DAYFLOW to 'Don't optimize' and allow background activity so reminders and widgets stay timely.",
                            isGranted = ignoringBattery,
                            actionLabel = "Battery Settings",
                            onAction = {
                                context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent())
                            }
                        )
                    }
                }
            }

            // Local Backup & Restore (SAF JSON)
            item {
                DayflowCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Local Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Export all tasks, subtasks, reminders, notes, focus sessions, and preferences to a local JSON file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { exportLauncher.launch("dayflow-backup-${LocalDate.now()}.json") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore JSON")
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )
    }

    if (showMorningTimePicker) {
        val pickerState = rememberTimePickerState(prefs.morningSummaryHour, prefs.morningSummaryMinute)
        AlertDialog(
            onDismissRequest = { showMorningTimePicker = false },
            title = { Text("Morning Agenda Time") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateMorningSummary(prefs.morningSummaryEnabled, pickerState.hour, pickerState.minute)
                    showMorningTimePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showMorningTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = pickerState) }
        )
    }

    if (showEveningTimePicker) {
        val pickerState = rememberTimePickerState(prefs.eveningSummaryHour, prefs.eveningSummaryMinute)
        AlertDialog(
            onDismissRequest = { showEveningTimePicker = false },
            title = { Text("Evening Summary Time") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateEveningSummary(prefs.eveningSummaryEnabled, pickerState.hour, pickerState.minute)
                    showEveningTimePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEveningTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = pickerState) }
        )
    }

    state.pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreDialog,
            title = { Text("Restore DAYFLOW Backup?") },
            text = {
                Text(
                    "Found ${payload.tasks.size} tasks, ${payload.notes.size} notes, and ${payload.focusSessions.size} focus sessions. Choose Merge to keep current data and skip duplicates, or Replace to overwrite."
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.confirmRestore(replaceExisting = false) }) {
                        Text("Merge")
                    }
                    Button(onClick = { viewModel.confirmRestore(replaceExisting = true) }) {
                        Text("Replace All")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestoreDialog) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            StatusBadge(
                label = if (isGranted) "Enabled" else "Recommended",
                color = if (isGranted) SuccessGreen else WarningAmber
            )
        }
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onAction, contentPadding = PaddingValues(0.dp)) {
            Text(actionLabel)
        }
    }
}
