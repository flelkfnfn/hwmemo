package com.magammemo.app.ui.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.TaskReminder
import com.magammemo.app.ui.components.BrandMark
import com.magammemo.app.ui.components.EmptyBox
import com.magammemo.app.ui.components.PageHeader
import com.magammemo.app.ui.theme.Brand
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
    quickAddPinned: Boolean,
    onQuickAddPinned: (Boolean) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.page, end = Spacing.page, bottom = Spacing.xl),
    ) {
        item("header") { PageHeader("알림") }
        if (!permissions.notifications) {
            item("perm-notifications") {
                PermissionCard("알림이 꺼져 있습니다", "켜야 마감 알림이 휴대폰에 표시됩니다", "켜기", onFixNotifications)
            }
        }
        if (!permissions.exactAlarm) {
            item("perm-exact") {
                PermissionCard("정확한 알림이 꺼져 있습니다", "알림이 몇 분 늦게 울릴 수 있습니다", "허용", onFixExactAlarm)
            }
        }
        item("quick-add") { QuickAddCard(quickAddPinned, onQuickAddPinned) }
        // 화면 설계 E: 잠금화면 알림 미리보기 + 날짜별 알림 일정
        item("preview") { LockPreview(state) }
        if (state.groups.isEmpty()) {
            item("empty") {
                EmptyBox(
                    "예정된 알림 없음",
                    "마감이 있는 과제를 추가하면 날짜별 알림 일정이 표시됩니다",
                    Modifier.fillMaxWidth().padding(top = 28.dp),
                )
            }
        }
        for ((date, reminders) in state.groups) {
            val dateLabel = when (date) {
                state.today -> "오늘"
                state.today.plusDays(1) -> "내일"
                else -> DeadlineRules.dateLabel(date)
            }
            item(date.toString()) {
                Text(
                    dateLabel,
                    style = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
                    color = Brand.textNeutral,
                    modifier = Modifier.padding(top = 28.dp, bottom = 6.dp),
                )
            }
            items(reminders, key = { "${it.task.id}:${it.reminder.minutesBefore}" }) { alert ->
                ScheduleRow(alert, state, selected = alert == state.preview, onClick = { onSelect(alert) })
            }
        }
    }
}

/** 웹 MVP와 같은 잠금화면 모양의 미리보기. 일정 행을 누르면 내용이 바뀐다. */
@Composable
private fun LockPreview(state: AlertsUiState) {
    val alert = state.preview
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Brand.green30, Brand.green20, Brand.gray10)))
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (alert == null) {
            Text(
                "예정된 알림 없음",
                color = Brand.white.copy(alpha = 0.85f),
                style = TextStyle(fontSize = 15.sp),
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
            )
            return@Column
        }
        Text(
            DeadlineRules.dateLabel(DeadlineRules.date(alert.reminder.at, state.zone)),
            color = Brand.white.copy(alpha = 0.85f),
            style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        )
        Text(
            DeadlineRules.clockLabel(alert.reminder.at, state.zone),
            color = Brand.white,
            style = TextStyle(fontSize = 48.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold),
        )
        Column(
            Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brand.white.copy(alpha = 0.92f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(20)
                Spacer(Modifier.width(6.dp))
                Text("마감메모", color = Brand.textNormal, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold))
                Spacer(Modifier.weight(1f))
                Text(
                    DeadlineRules.reminderLabel(alert.reminder.minutesBefore),
                    color = Brand.textNeutral,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                )
            }
            Text(
                DeadlineRules.reminderTitle(alert.task, alert.reminder.minutesBefore),
                color = Brand.textStrong,
                style = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                DeadlineRules.taskDetails(alert.task, state.zone),
                color = Brand.textNormal,
                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun ScheduleRow(alert: TaskReminder, state: AlertsUiState, selected: Boolean, onClick: () -> Unit) {
    val due = DeadlineRules.whenLabel(alert.task.dueAt, state.today.atStartOfDay(state.zone).toInstant().toEpochMilli(), state.zone)
    val before = DeadlineRules.reminderLabel(alert.reminder.minutesBefore)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Brand.greenBg else Brand.white)
            .clickable(onClickLabel = "알림 미리보기", onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            DeadlineRules.clockLabel(alert.reminder.at, state.zone),
            style = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold),
            color = if (selected) Brand.greenStrong else Brand.textStrong,
            modifier = Modifier.widthIn(min = 64.dp),
        )
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                alert.task.title,
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
                color = Brand.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "마감 $before · $due",
                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                color = Brand.textNeutral,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 잠금화면에서 바로 과제를 추가하는 방법들. 상시 알림은 여기서 켠다 (기본 꺼짐). */
@Composable
private fun QuickAddCard(pinned: Boolean, onPinned: (Boolean) -> Unit) {
    Column(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.layer2)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "잠금화면에 항상 표시",
                    color = Brand.textStrong,
                    style = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    "다음 마감과 [과제 추가] 버튼을 알림으로 띄워 둡니다",
                    color = Brand.textNeutral,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                )
            }
            Spacer(Modifier.width(Spacing.s))
            Switch(
                checked = pinned,
                onCheckedChange = onPinned,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Brand.white,
                    checkedTrackColor = Brand.greenStrong,
                    uncheckedThumbColor = Brand.white,
                    uncheckedTrackColor = Brand.gray80,
                    uncheckedBorderColor = Brand.gray80,
                ),
            )
        }
        Text(
            "잠금을 풀지 않고 바로 입력할 수 있어요. 빠른 설정 패널에 \"과제 추가\" 타일을 넣거나, " +
                "삼성 휴대폰은 잠금화면 바로가기에서 \"과제 추가\" 앱을 고를 수도 있습니다.",
            color = Brand.textNeutral,
            style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
            modifier = Modifier.padding(top = 8.dp, end = 4.dp),
        )
    }
}

@Composable
private fun PermissionCard(title: String, detail: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.redWeak)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Brand.redStrong, style = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold))
            Text(detail, color = Brand.textNormal, style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp))
        }
        Spacer(Modifier.width(Spacing.s))
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.redStrong, contentColor = Brand.white),
        ) { Text(action, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
    }
}
