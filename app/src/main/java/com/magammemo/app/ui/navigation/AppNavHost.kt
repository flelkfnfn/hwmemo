package com.magammemo.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.magammemo.app.EditorRequest
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.ui.alerts.AlertPermissions
import com.magammemo.app.ui.alerts.AlertsScreen
import com.magammemo.app.ui.alerts.AlertsViewModel
import com.magammemo.app.ui.editor.EditorSheet
import com.magammemo.app.ui.editor.EditorViewModel
import com.magammemo.app.ui.tasks.TasksScreen
import com.magammemo.app.ui.tasks.TasksViewModel
import com.magammemo.app.ui.theme.Brand
import com.magammemo.app.ui.theme.Spacing
import kotlinx.coroutines.flow.collectLatest

private const val TASKS = "tasks"
private const val ALERTS = "alerts"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavHost(
    repository: TaskRepository,
    editorRequest: EditorRequest?,
    permissions: AlertPermissions,
    onRequestHandled: () -> Unit,
    onTaskSaved: () -> Unit,
    exactAlarmPrompt: Boolean,
    onExactAlarmPrompt: (allow: Boolean) -> Unit,
    onFixNotifications: () -> Unit,
    onFixExactAlarm: () -> Unit,
    quickAddPinned: Boolean,
    onQuickAddPinned: (Boolean) -> Unit,
) {
    val factory = remember(repository) {
        viewModelFactory {
            initializer { TasksViewModel(repository) }
            initializer { EditorViewModel(repository) }
            initializer { AlertsViewModel(repository) }
        }
    }
    val tasks: TasksViewModel = viewModel(factory = factory)
    val editor: EditorViewModel = viewModel(factory = factory)
    val alerts: AlertsViewModel = viewModel(factory = factory)
    val alertsState by alerts.state.collectAsStateWithLifecycle()
    val tasksState by tasks.state.collectAsStateWithLifecycle()
    val editorState by editor.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val onTasks = entry?.destination?.route != ALERTS
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(editorRequest) {
        if (editorRequest != null) {
            nav.openTab(TASKS)
            editor.open(editorRequest.taskId, editorRequest.prefill)
            onRequestHandled()
        }
    }
    LaunchedEffect(tasks, snackbar) {
        tasks.messages.collectLatest { message ->
            val result = snackbar.showSnackbar(message.message, actionLabel = "되돌리기", withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) tasks.undo(message.change)
        }
    }

    Scaffold(
        containerColor = Brand.white,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = Brand.textStrong,
                    contentColor = Brand.white,
                    actionColor = Brand.greenWeak,
                    dismissActionContentColor = Brand.textAlternative,
                )
            }
        },
        bottomBar = {
            Column(Modifier.background(Brand.white)) {
                if (onTasks) {
                    // 웹 MVP와 같이 목록 아래에 고정된 진한 녹색 버튼
                    Button(
                        onClick = { editor.open() },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.greenStrong, contentColor = Brand.white),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.s, bottom = Spacing.m)
                            .height(56.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(Spacing.xs))
                        Text("과제 추가", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    }
                }
                HorizontalDivider(color = Brand.lineStrong)
                NavigationBar(containerColor = Brand.white, tonalElevation = 0.dp) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Brand.greenStrong,
                        selectedTextColor = Brand.textStrong,
                        indicatorColor = Brand.greenBg,
                        unselectedIconColor = Brand.textNeutral,
                        unselectedTextColor = Brand.textNeutral,
                    )
                    NavigationBarItem(
                        selected = onTasks,
                        onClick = { nav.openTab(TASKS) },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("과제", fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = !onTasks,
                        onClick = { nav.openTab(ALERTS) },
                        icon = {
                            BadgedBox(badge = {
                                when {
                                    alertsState.todayCount > 0 -> Badge(containerColor = Brand.greenStrong, contentColor = Brand.white) {
                                        Text(alertsState.todayCount.toString())
                                    }
                                    !permissions.allGranted -> Badge(containerColor = Brand.redStrong)
                                }
                            }) {
                                Icon(Icons.Default.Notifications, contentDescription = null)
                            }
                        },
                        label = { Text("알림", fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                    )
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = TASKS, modifier = Modifier.padding(padding)) {
            composable(TASKS) {
                TasksScreen(tasksState, { editor.open(it) }, tasks::toggleDone, tasks::toggleCompletedSection)
            }
            composable(ALERTS) {
                AlertsScreen(
                    alertsState, permissions, onFixNotifications, onFixExactAlarm, alerts::select,
                    quickAddPinned, onQuickAddPinned,
                )
            }
        }
    }

    if (exactAlarmPrompt) {
        AlertDialog(
            onDismissRequest = { onExactAlarmPrompt(false) },
            containerColor = Brand.white,
            title = { Text("정확한 시각에 알림 받기", fontWeight = FontWeight.Bold) },
            text = { Text("허용하지 않으면 마감 알림이 몇 분 늦게 울릴 수 있습니다.") },
            confirmButton = { TextButton(onClick = { onExactAlarmPrompt(true) }) { Text("허용") } },
            dismissButton = { TextButton(onClick = { onExactAlarmPrompt(false) }) { Text("나중에") } },
        )
    }

    editorState?.let { state ->
        EditorSheet(
            state = state,
            onDismiss = editor::close,
            onRequestClose = editor::requestClose,
            onKeepEditing = editor::keepEditing,
            onTitle = editor::title,
            onQuickDate = editor::quickDate,
            onPicker = editor::pick,
            onDate = editor::date,
            onTime = editor::time,
            onClearDue = editor::clearDue,
            onToggleCondition = editor::toggleCondition,
            onConditionInput = editor::conditionInput,
            onAddCondition = editor::addCondition,
            onToggleReminder = editor::toggleReminder,
            onReminderAmount = editor::reminderAmount,
            onReminderUnit = editor::reminderUnit,
            onAddReminder = editor::addReminder,
            onSave = { editor.save(onTaskSaved) },
            onSavePast = { editor.save(onTaskSaved, allowPast = true) },
            onDelete = { editor.delete(tasks::taskDeleted) },
        )
    }
}

private fun NavHostController.openTab(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
