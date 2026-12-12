package com.dayflow.app.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dayflow.app.core.designsystem.DayflowElevation
import com.dayflow.app.core.designsystem.DayflowGlassBackground
import com.dayflow.app.core.designsystem.DayflowGlassNavigationBar
import com.dayflow.app.core.designsystem.DayflowMotion
import com.dayflow.app.core.designsystem.DayflowTheme
import com.dayflow.app.core.designsystem.GlassNavItem
import com.dayflow.app.core.designsystem.LocalDayflowColors
import com.dayflow.app.core.util.PermissionHelper
import com.dayflow.app.domain.model.TaskWithDetails
import com.dayflow.app.ui.MainViewModel
import com.dayflow.app.ui.analytics.AnalyticsScreen
import com.dayflow.app.ui.calendar.CalendarScreen
import com.dayflow.app.ui.components.FocusTimerBanner
import com.dayflow.app.ui.components.GlobalSearchSheet
import com.dayflow.app.ui.components.TaskDetailSheet
import com.dayflow.app.ui.components.TaskEditorSheet
import com.dayflow.app.ui.focus.FocusScreen
import com.dayflow.app.ui.home.HomeScreen
import com.dayflow.app.ui.notes.NotesScreen
import com.dayflow.app.ui.profile.ProfileScreen
import com.dayflow.app.ui.tasks.TasksScreen
import java.time.LocalDate

enum class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    CALENDAR("calendar", "Calendar", Icons.Rounded.CalendarMonth),
    TASKS("tasks", "Tasks", Icons.Rounded.Checklist),
    NOTES("notes", "Notes", Icons.Rounded.NoteAlt),
    PROFILE("profile", "Profile", Icons.Rounded.Person)
}

object ExtraRoutes {
    const val ANALYTICS = "analytics"
    const val FOCUS = "focus"
    const val FOCUS_WITH_TASK = "focus?taskId={taskId}"
    fun focusRoute(taskId: Long? = null): String =
        if (taskId != null && taskId > 0L) "focus?taskId=$taskId" else FOCUS
}

data class ExternalLaunchRequest(
    val taskId: Long? = null,
    val openQuickAdd: Boolean = false,
    val openTab: String? = null,
    val requestKey: Long = 0L
)

@Composable
fun DayflowApp(
    launchRequest: ExternalLaunchRequest,
    onLaunchRequestConsumed: () -> Unit,
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val appState by mainViewModel.appState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showTaskEditor by remember { mutableStateOf(false) }
    var editorQuickMode by remember { mutableStateOf(false) }
    var editorInitialDate by remember { mutableStateOf(LocalDate.now()) }
    var editingTask by remember { mutableStateOf<TaskWithDetails?>(null) }

    var detailTaskId by remember { mutableStateOf<Long?>(null) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var pendingOpenNoteId by remember { mutableStateOf<Long?>(null) }
    var pendingCreateNote by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(launchRequest.requestKey) {
        if (launchRequest.requestKey == 0L) return@LaunchedEffect
        launchRequest.openTab?.let { tabRoute ->
            val targetRoute = if (tabRoute == ExtraRoutes.FOCUS) ExtraRoutes.focusRoute() else tabRoute
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        if (launchRequest.openQuickAdd) {
            editingTask = null
            editorInitialDate = LocalDate.now()
            editorQuickMode = true
            showTaskEditor = true
        }
        launchRequest.taskId?.let { id ->
            if (id > 0L) detailTaskId = id
        }
        onLaunchRequestConsumed()
    }

    val activeDetailTask = detailTaskId?.let { id ->
        appState.allTasks.firstOrNull { it.task.id == id }
    }
    val isTopLevelTab = BottomNavTab.entries.any { it.route == currentRoute }
    val navItems = remember {
        BottomNavTab.entries.map { GlassNavItem(it.route, it.label, it.icon) }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        mainViewModel.undoDeleteEvents.collect { snapshot ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Deleted \"${snapshot.details.task.title}\"",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                mainViewModel.restoreDeletedTask(snapshot)
            }
        }
    }

    DayflowTheme(themeMode = appState.themeMode) {
        val ext = LocalDayflowColors.current

        DayflowGlassBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                if (currentRoute?.startsWith(ExtraRoutes.FOCUS) != true) {
                    FocusTimerBanner(
                        state = appState.focusTimerState,
                        onOpenFocus = { navController.navigate(ExtraRoutes.focusRoute()) },
                        onTogglePauseResume = mainViewModel::toggleFocusPauseResume
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = BottomNavTab.HOME.route,
                    enterTransition = { fadeIn(animationSpec = tween(DayflowMotion.navTransitionMs)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BottomNavTab.HOME.route) {
                        HomeScreen(
                            onOpenQuickAdd = {
                                editingTask = null
                                editorInitialDate = LocalDate.now()
                                editorQuickMode = true
                                showTaskEditor = true
                            },
                            onOpenSearch = { showSearchSheet = true },
                            onOpenTask = { details -> detailTaskId = details.task.id },
                            onDeleteTask = mainViewModel::deleteTask,
                            onOpenAnalytics = { navController.navigate(ExtraRoutes.ANALYTICS) },
                            onOpenFocus = { navController.navigate(ExtraRoutes.focusRoute()) },
                            onOpenCalendarOverdue = {
                                navController.navigate(BottomNavTab.CALENDAR.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(BottomNavTab.CALENDAR.route) {
                        CalendarScreen(
                            onOpenTask = { details -> detailTaskId = details.task.id },
                            onCreateTaskForDate = { date ->
                                editingTask = null
                                editorInitialDate = date
                                editorQuickMode = false
                                showTaskEditor = true
                            }
                        )
                    }

                    composable(BottomNavTab.TASKS.route) {
                        TasksScreen(
                            onOpenTask = { details -> detailTaskId = details.task.id },
                            onDeleteTask = mainViewModel::deleteTask,
                            onCreateTask = {
                                editingTask = null
                                editorInitialDate = LocalDate.now()
                                editorQuickMode = false
                                showTaskEditor = true
                            }
                        )
                    }

                    composable(BottomNavTab.NOTES.route) {
                        NotesScreen(
                            externalOpenNoteId = pendingOpenNoteId,
                            externalCreateNoteTrigger = pendingCreateNote,
                            onConsumedExternalNoteRequest = {
                                pendingOpenNoteId = null
                                pendingCreateNote = false
                            }
                        )
                    }

                    composable(BottomNavTab.PROFILE.route) {
                        ProfileScreen(
                            onOpenAnalytics = { navController.navigate(ExtraRoutes.ANALYTICS) },
                            onOpenFocus = { navController.navigate(ExtraRoutes.focusRoute()) }
                        )
                    }

                    composable(ExtraRoutes.ANALYTICS) {
                        AnalyticsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = ExtraRoutes.FOCUS_WITH_TASK,
                        arguments = listOf(
                            navArgument("taskId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val taskIdArg = entry.arguments?.getLong("taskId")?.takeIf { it > 0L }
                        FocusScreen(
                            preselectedTaskId = taskIdArg,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            if (isTopLevelTab) {
                Surface(
                    onClick = {
                        editingTask = null
                        editorInitialDate = LocalDate.now()
                        editorQuickMode = true
                        showTaskEditor = true
                    },
                    shape = CircleShape,
                    color = ext.glassElevated,
                    contentColor = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.2.dp, ext.cardBorder),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 92.dp)
                        .size(56.dp)
                        .shadow(
                            elevation = DayflowElevation.floatingNav,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.25f)
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Quick Add Task", modifier = Modifier.size(26.dp))
                    }
                }

                DayflowGlassNavigationBar(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = if (isTopLevelTab) 156.dp else 18.dp)
            ) { data ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.glassElevated,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shadowElevation = DayflowElevation.floatingNav
                ) {
                    Snackbar(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        action = {
                            data.visuals.actionLabel?.let { label ->
                                TextButton(onClick = { data.performAction() }) {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    ) {
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (showTaskEditor) {
            TaskEditorSheet(
                categories = appState.categories,
                initialTask = editingTask,
                initialDate = editorInitialDate,
                startInQuickMode = editorQuickMode,
                onDismiss = {
                    showTaskEditor = false
                    editingTask = null
                },
                onSave = { task, subtasks, reminderDrafts ->
                    mainViewModel.saveTask(task, subtasks, editingTask, reminderDrafts)
                    showTaskEditor = false
                    editingTask = null
                }
            )
        }

        activeDetailTask?.let { details ->
            TaskDetailSheet(
                details = details,
                onDismiss = { detailTaskId = null },
                onToggleComplete = { mainViewModel.toggleTaskCompletion(details.task.id) },
                onSetStatus = { status -> mainViewModel.setTaskStatus(details.task.id, status) },
                onToggleSubtask = { subId, checked -> mainViewModel.toggleSubtask(subId, checked) },
                onEdit = {
                    editingTask = details
                    editorQuickMode = false
                    detailTaskId = null
                    showTaskEditor = true
                },
                onDuplicate = {
                    mainViewModel.duplicateTask(details.task.id)
                    detailTaskId = null
                },
                onDelete = {
                    mainViewModel.deleteTask(details.task.id)
                    detailTaskId = null
                },
                onStartFocus = {
                    detailTaskId = null
                    navController.navigate(ExtraRoutes.focusRoute(details.task.id))
                },
                onOpenNote = { noteId ->
                    detailTaskId = null
                    pendingOpenNoteId = noteId
                    navController.navigate(BottomNavTab.NOTES.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        if (showSearchSheet) {
            GlobalSearchSheet(
                tasks = appState.allTasks,
                notes = appState.allNotes,
                onDismiss = { showSearchSheet = false },
                onToggleTask = mainViewModel::toggleTaskCompletion,
                onOpenTask = { details -> detailTaskId = details.task.id },
                onOpenNote = { noteId ->
                    pendingOpenNoteId = noteId
                    navController.navigate(BottomNavTab.NOTES.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onQuickAddTask = {
                    editingTask = null
                    editorInitialDate = LocalDate.now()
                    editorQuickMode = true
                    showTaskEditor = true
                },
                onQuickAddNote = {
                    pendingCreateNote = true
                    navController.navigate(BottomNavTab.NOTES.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}
