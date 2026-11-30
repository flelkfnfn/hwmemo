package com.magammemo.app.ui.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.TaskReminder
import com.magammemo.app.ui.components.EmptyState
import com.magammemo.app.ui.components.SectionHeader
import com.magammemo.app.ui.theme.Spacing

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
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.xs, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (!permissions.notifications) {
            item("perm-notifications") {
                PermissionCard("알림이 꺼져 있음", "마감 알림이 휴대폰에 표시되지 않습니다", "켜기", onFixNotifications)
            }
        }
        if (!permissions.exactAlarm) {
            item("perm-exact") {
                PermissionCard("정확한 알림이 꺼져 있음", "알림이 몇 분 늦게 울릴 수 있습니다", "허용", onFixExactAlarm)
            }
        }
        state.preview?.let { alert ->
            item("preview-header") { SectionHeader("다음 알림 미리보기") }
            item("preview") { NotificationPreview(alert, state) }
        }
        if (state.groups.isEmpty()) {
            item("empty") {
                EmptyState(
                    Icons.Default.Notifications,
                    "예정된 알림 없음",
                    "마감이 있는 과제를 추가하면 여기에 표시",
                )
            }
        }
        for ((date, reminders) in state.groups) {
            val dateLabel = when (date) {
                state.today -> "오늘"
                state.today.plusDays(1) -> "내일"
                else -> DeadlineRules.dateLabel(date)
            }
            item(date.toString()) { SectionHeader(dateLabel, reminders.size) }
            items(reminders, key = { "${it.task.id}:${it.reminder.minutesBefore}" }) { alert ->
                AlertRow(alert, state, selected = alert == state.preview, onClick = { onSelect(alert) })
            }
        }
    }
}

@Composable
private fun AlertRow(alert: TaskReminder, state: AlertsUiState, selected: Boolean, onClick: () -> Unit) {
    val due = DeadlineRules.deadlineLabel(alert.task.dueAt, state.zone)
    val before = DeadlineRules.reminderLabel(alert.reminder.minutesBefore)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            Text(
                DeadlineRules.clockLabel(alert.reminder.at, state.zone),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                Text(
                    alert.task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "마감 $before · $due",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 실제 시스템 알림과 비슷한 모양의 미리보기. */
@Composable
private fun NotificationPreview(alert: TaskReminder, state: AlertsUiState) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(Spacing.l)) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Icon(Icons.Default.Notifications, null, Modifier.padding(Spacing.s).size(20.dp))
            }
            Spacer(Modifier.width(Spacing.m))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "마감메모 · ${DeadlineRules.clockLabel(alert.reminder.at, state.zone)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    DeadlineRules.reminderTitle(alert.task, alert.reminder.minutesBefore),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    DeadlineRules.taskDetails(alert.task, state.zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(title: String, detail: String, action: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null)
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(Spacing.s))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text(action) }
        }
    }
}
