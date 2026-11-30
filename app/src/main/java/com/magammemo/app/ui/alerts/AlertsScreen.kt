package com.magammemo.app.ui.alerts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.TaskReminder

/** 알림이 제대로 울리기 위한 권한 상태. */
data class AlertPermissions(
    val notifications: Boolean = true,
    val exactAlarm: Boolean = true,
) {
    val allGranted: Boolean get() = notifications && exactAlarm
}

@Composable
fun AlertsScreen(
    state: AlertsUiState,
    permissions: AlertPermissions,
    onFixNotifications: () -> Unit,
    onFixExactAlarm: () -> Unit,
    onSelect: (TaskReminder) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (!permissions.notifications) {
            PermissionCard("알림 꺼짐", "마감 알림이 표시되지 않음", "켜기", onFixNotifications)
        }
        if (!permissions.exactAlarm) {
            PermissionCard("정확한 알림 꺼짐", "알림이 늦게 울릴 수 있음", "허용", onFixExactAlarm)
        }
        state.preview?.let { alert ->
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    overlineContent = {
                        Text("미리보기 · ${DeadlineRules.clockLabel(alert.reminder.at, state.zone)}")
                    },
                    headlineContent = {
                        Text(DeadlineRules.reminderTitle(alert.task, alert.reminder.minutesBefore))
                    },
                    supportingContent = { Text(DeadlineRules.taskDetails(alert.task, state.zone)) },
                )
            }
        }
        LazyColumn {
            if (state.groups.isEmpty()) {
                item { ListItem(headlineContent = { Text("예정된 알림 없음") }) }
            }
            for ((date, reminders) in state.groups) {
                val dateLabel = when (date) {
                    state.today -> "오늘"
                    state.today.plusDays(1) -> "내일"
                    else -> DeadlineRules.dateLabel(date)
                }
                item(date.toString()) {
                    ListItem(headlineContent = { Text(dateLabel, style = MaterialTheme.typography.titleMedium) })
                }
                items(reminders, key = { "${it.task.id}:${it.reminder.minutesBefore}" }) { alert ->
                    val due = DeadlineRules.deadlineLabel(alert.task.dueAt, state.zone)
                    val before = DeadlineRules.reminderLabel(alert.reminder.minutesBefore)
                    ListItem(
                        modifier = Modifier.clickable(onClickLabel = "알림 미리보기") { onSelect(alert) },
                        leadingContent = { Text(DeadlineRules.clockLabel(alert.reminder.at, state.zone)) },
                        headlineContent = { Text(alert.task.title) },
                        supportingContent = { Text("마감 $before · $due") },
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(title: String, detail: String, action: String, onAction: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(detail) },
            trailingContent = { TextButton(onClick = onAction) { Text(action) } },
        )
    }
}
