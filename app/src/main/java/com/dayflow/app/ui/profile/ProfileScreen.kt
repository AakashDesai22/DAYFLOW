package com.dayflow.app.ui.profile

import android.Manifest
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.dayflow.app.BuildConfig
import com.dayflow.app.core.designsystem.DayflowButtonStyle
import com.dayflow.app.core.designsystem.DayflowGlassButton
import com.dayflow.app.core.designsystem.DayflowGlassCard
import com.dayflow.app.core.designsystem.DayflowGlassChip
import com.dayflow.app.core.designsystem.DayflowGlassDialog
import com.dayflow.app.core.designsystem.DayflowGlassSectionHeader
import com.dayflow.app.core.designsystem.DayflowGlassSegmentedRow
import com.dayflow.app.core.designsystem.DayflowGlassStatCard
import com.dayflow.app.core.designsystem.DayflowGlassSwitch
import com.dayflow.app.core.designsystem.DayflowGlassTextField
import com.dayflow.app.core.designsystem.DayflowSpacing
import com.dayflow.app.core.designsystem.SageGreen
import com.dayflow.app.core.designsystem.SoftBlue
import com.dayflow.app.core.designsystem.StatusBadge
import com.dayflow.app.core.designsystem.SuccessGreen
import com.dayflow.app.core.designsystem.WarningAmber
import com.dayflow.app.core.util.DateTimeUtils
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.domain.model.ThemeMode
import com.dayflow.app.ui.components.FocusDurationPickerDialog
import com.dayflow.app.ui.components.FocusDurationPresetRow
import com.dayflow.app.ui.components.formatFocusDurationShort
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
    var showFocusDurationDialog by remember { mutableStateOf(false) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DayflowSpacing.lg,
                end = DayflowSpacing.lg,
                top = DayflowSpacing.md,
                bottom = DayflowSpacing.bottomBarClearance
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "DAYFLOW v${BuildConfig.VERSION_NAME} • Your Day. Your Plan. Your Flow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DayflowGlassStatCard(
                        value = "Analytics",
                        label = "Charts & streaks",
                        icon = Icons.Rounded.Analytics,
                        accentColor = SoftBlue,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                    DayflowGlassStatCard(
                        value = "Focus Mode",
                        label = "Deep work timer",
                        icon = Icons.Rounded.Timer,
                        accentColor = SageGreen,
                        onClick = onOpenFocus,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                DayflowGlassCard(elevated = true, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DayflowGlassSectionHeader(
                            title = "Personalization",
                            icon = Icons.Rounded.Person
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DayflowGlassTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = "Display name",
                                placeholder = "Achiever",
                                modifier = Modifier.weight(1f)
                            )
                            DayflowGlassButton(
                                onClick = { viewModel.updateUserName(nameInput) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text("Save")
                            }
                        }

                        Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        DayflowGlassSegmentedRow(
                            options = ThemeMode.entries.map { it.label.replace(" Default", "") },
                            selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode),
                            onSelect = { idx -> viewModel.updateThemeMode(ThemeMode.entries[idx]) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Show completed tasks on Home", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Keep finished items visible on today's dashboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DayflowGlassSwitch(
                                checked = prefs.showCompletedTasksOnHome,
                                onCheckedChange = viewModel::updateShowCompletedOnHome
                            )
                        }
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DayflowGlassSectionHeader(
                            title = "Daily Summaries & Focus",
                            icon = Icons.Rounded.Schedule
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Morning Agenda", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                DayflowGlassChip(
                                    label = DateTimeUtils.formatTime(LocalTime.of(prefs.morningSummaryHour, prefs.morningSummaryMinute)),
                                    selected = prefs.morningSummaryEnabled,
                                    leadingIcon = Icons.Rounded.Alarm,
                                    onClick = { showMorningTimePicker = true }
                                )
                            }
                            DayflowGlassSwitch(
                                checked = prefs.morningSummaryEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateMorningSummary(enabled, prefs.morningSummaryHour, prefs.morningSummaryMinute)
                                }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Evening Pending Summary", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                DayflowGlassChip(
                                    label = DateTimeUtils.formatTime(LocalTime.of(prefs.eveningSummaryHour, prefs.eveningSummaryMinute)),
                                    selected = prefs.eveningSummaryEnabled,
                                    leadingIcon = Icons.Rounded.Alarm,
                                    onClick = { showEveningTimePicker = true }
                                )
                            }
                            DayflowGlassSwitch(
                                checked = prefs.eveningSummaryEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateEveningSummary(enabled, prefs.eveningSummaryHour, prefs.eveningSummaryMinute)
                                }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Overdue Task Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Notify when overdue tasks need rescheduling", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DayflowGlassSwitch(
                                checked = prefs.overdueAlertsEnabled,
                                onCheckedChange = viewModel::updateOverdueAlerts
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Default Focus Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            StatusBadge(
                                label = formatFocusDurationShort(prefs.defaultFocusMinutes),
                                color = SoftBlue
                            )
                        }
                        FocusDurationPresetRow(
                            selectedMinutes = prefs.defaultFocusMinutes,
                            onSelectMinutes = { mins -> viewModel.updateDefaultFocusMinutes(mins) },
                            onOpenCustomPicker = { showFocusDurationDialog = true }
                        )
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DayflowGlassSectionHeader(
                            title = "Notifications & Battery",
                            icon = Icons.Rounded.NotificationsActive
                        )

                        PermissionStatusRow(
                            title = "Notifications Permission",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "Required on Android 13+ to show reminders and daily summaries."
                            } else {
                                "Managed in Android system notification settings."
                            },
                            isGranted = hasNotifPermission,
                            actionLabel = if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "Grant Permission"
                            } else {
                                "Open Settings"
                            },
                            onAction = {
                                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
                                }
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        PermissionStatusRow(
                            title = "Exact Alarms",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Allows AlarmManager to fire task reminders at the exact minute. Falls back to inexact alarms if disabled."
                            } else {
                                "Exact alarms are automatically supported on Android 11."
                            },
                            isGranted = canExactAlarm,
                            actionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Configure Exact Alarms"
                            } else {
                                "App Info"
                            },
                            onAction = {
                                context.startActivity(PermissionHelper.exactAlarmSettingsIntent(context))
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        PermissionStatusRow(
                            title = "Battery Optimization",
                            subtitle = "On OxygenOS / ColorOS devices (OnePlus & OPPO), set DAYFLOW to 'Don't optimize' and allow background activity so reminders and widgets stay timely.",
                            isGranted = ignoringBattery,
                            actionLabel = "Battery Settings",
                            onAction = {
                                context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent())
                            }
                        )
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                item {
                    // Unified DayflowGlassCard matching the entire application design language
                    DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DayflowGlassSectionHeader(
                                title = "Debug Reminder Tester",
                                icon = Icons.Rounded.BugReport
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("POST_NOTIFICATIONS", style = MaterialTheme.typography.bodySmall)
                                StatusBadge(
                                    label = if (hasNotifPermission) "Granted" else "Denied",
                                    color = if (hasNotifPermission) SuccessGreen else WarningAmber
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Exact Alarm Availability", style = MaterialTheme.typography.bodySmall)
                                StatusBadge(
                                    label = if (canExactAlarm) "Available" else "Inexact Fallback",
                                    color = if (canExactAlarm) SuccessGreen else WarningAmber
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Pending Reminder Records", style = MaterialTheme.typography.bodySmall)
                                StatusBadge(
                                    label = "${state.pendingReminderCount} active",
                                    color = SoftBlue
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DayflowGlassButton(
                                    onClick = viewModel::sendTestNotificationNow,
                                    style = DayflowButtonStyle.PRIMARY,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Text("Notify Now", maxLines = 1)
                                }
                                DayflowGlassButton(
                                    onClick = viewModel::scheduleTestReminderInOneMinute,
                                    style = DayflowButtonStyle.TONAL,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Alarm +1m", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item {
                DayflowGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DayflowGlassSectionHeader(title = "Local Backup & Restore")
                        Text(
                            text = "Export all tasks, subtasks, reminders, notes, focus sessions, and preferences to a local JSON file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DayflowGlassButton(
                                onClick = { exportLauncher.launch("dayflow-backup-${LocalDate.now()}.json") },
                                style = DayflowButtonStyle.PRIMARY,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON", maxLines = 1)
                            }
                            DayflowGlassButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                                style = DayflowButtonStyle.TONAL,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore JSON", maxLines = 1)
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
                .padding(bottom = 100.dp)
        )
    }

    if (showMorningTimePicker) {
        val pickerState = rememberTimePickerState(prefs.morningSummaryHour, prefs.morningSummaryMinute)
        DayflowGlassDialog(
            onDismissRequest = { showMorningTimePicker = false },
            title = "Morning Agenda Time",
            confirmButton = {
                DayflowGlassButton(onClick = {
                    viewModel.updateMorningSummary(prefs.morningSummaryEnabled, pickerState.hour, pickerState.minute)
                    showMorningTimePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { showMorningTimePicker = false },
                    style = DayflowButtonStyle.TONAL
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = pickerState)
        }
    }

    if (showEveningTimePicker) {
        val pickerState = rememberTimePickerState(prefs.eveningSummaryHour, prefs.eveningSummaryMinute)
        DayflowGlassDialog(
            onDismissRequest = { showEveningTimePicker = false },
            title = "Evening Summary Time",
            confirmButton = {
                DayflowGlassButton(onClick = {
                    viewModel.updateEveningSummary(prefs.eveningSummaryEnabled, pickerState.hour, pickerState.minute)
                    showEveningTimePicker = false
                }) { Text("Save") }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = { showEveningTimePicker = false },
                    style = DayflowButtonStyle.TONAL
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = pickerState)
        }
    }

    if (showFocusDurationDialog) {
        FocusDurationPickerDialog(
            initialMinutes = prefs.defaultFocusMinutes,
            onDismiss = { showFocusDurationDialog = false },
            onConfirmMinutes = { mins ->
                viewModel.updateDefaultFocusMinutes(mins)
                showFocusDurationDialog = false
            }
        )
    }

    state.pendingRestorePayload?.let { payload ->
        DayflowGlassDialog(
            onDismissRequest = viewModel::dismissRestoreDialog,
            title = "Restore DAYFLOW Backup?",
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayflowGlassButton(
                        onClick = { viewModel.confirmRestore(replaceExisting = false) },
                        style = DayflowButtonStyle.TONAL
                    ) { Text("Merge") }
                    DayflowGlassButton(
                        onClick = { viewModel.confirmRestore(replaceExisting = true) },
                        style = DayflowButtonStyle.PRIMARY
                    ) { Text("Replace All") }
                }
            },
            dismissButton = {
                DayflowGlassButton(
                    onClick = viewModel::dismissRestoreDialog,
                    style = DayflowButtonStyle.TONAL
                ) { Text("Cancel") }
            }
        ) {
            Text(
                "Found ${payload.tasks.size} tasks, ${payload.notes.size} notes, and ${payload.focusSessions.size} focus sessions. Choose Merge to keep current data and skip duplicates, or Replace to overwrite.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            StatusBadge(
                label = if (isGranted) "Enabled" else "Recommended",
                color = if (isGranted) SuccessGreen else WarningAmber
            )
        }
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DayflowGlassChip(
            label = actionLabel,
            selected = false,
            onClick = onAction
        )
    }
}
