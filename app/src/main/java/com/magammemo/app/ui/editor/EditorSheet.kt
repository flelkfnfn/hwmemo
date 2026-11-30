package com.magammemo.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.magammemo.app.ui.theme.Spacing
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.magammemo.app.domain.DeadlineRules
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorSheet(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onRequestClose: () -> Unit,
    onKeepEditing: () -> Unit,
    onTitle: (String) -> Unit,
    onQuickDate: (Long) -> Unit,
    onPicker: (EditorPicker?) -> Unit,
    onDate: (LocalDate) -> Unit,
    onTime: (LocalTime) -> Unit,
    onClearDue: () -> Unit,
    onToggleCondition: (String) -> Unit,
    onConditionInput: (String) -> Unit,
    onAddCondition: () -> Unit,
    onToggleReminder: (Int) -> Unit,
    onReminderAmount: (String) -> Unit,
    onReminderUnit: (ReminderUnit) -> Unit,
    onAddReminder: () -> Unit,
    onSave: () -> Unit,
    onSavePast: () -> Unit,
    onDelete: () -> Unit,
) {
    val dirty by rememberUpdatedState(state.isDirty)
    val requestClose by rememberUpdatedState(onRequestClose)
    // 바뀐 내용이 있으면 쓸어내리기·바깥 터치·뒤로 가기로 바로 닫히지 않고 확인 창을 띄운다.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && dirty) {
                requestClose()
                false
            } else {
                true
            }
        },
    )
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.taskId) {
        if (state.taskId == null) {
            snapshotFlow { sheetState.isVisible }.first { it }
            titleFocus.requestFocus()
            keyboard?.show()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.xl, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (state.taskId == null) "과제 추가" else "과제 수정",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (state.taskId != null) {
                IconButton(onClick = onDelete, enabled = !state.busy) {
                    Icon(Icons.Default.Delete, contentDescription = "삭제", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitle,
                label = { Text("제목") },
                placeholder = { Text("예: 자료구조 과제 3") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.m).focusRequester(titleFocus),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (state.title.isNotBlank() && !state.busy) onSave()
                }),
            )

            SheetSection("마감")
            val today = DeadlineRules.date(state.now, state.zone)
            val chosenDate = state.localDeadline?.toLocalDate()
            val quickDates = listOf("오늘" to 0L, "내일" to 1L, "일주일 뒤" to 7L)
            ChipRow {
                for ((label, days) in quickDates) {
                    FilterChip(
                        selected = chosenDate == today.plusDays(days),
                        onClick = { onQuickDate(days) },
                        label = { Text(label) },
                    )
                }
                FilterChip(
                    selected = chosenDate != null && quickDates.none { chosenDate == today.plusDays(it.second) },
                    onClick = { keyboard?.hide(); onPicker(EditorPicker.DATE) },
                    label = { Text("날짜 선택") },
                    leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(FilterChipDefaults.IconSize)) },
                )
                FilterChip(selected = state.dueAt == null, onClick = onClearDue, label = { Text("기한 미정") })
            }
            state.dueAt?.let { due ->
                Surface(
                    color = if (state.isPastDue) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { keyboard?.hide(); onPicker(EditorPicker.DATE) }) {
                            Text(
                                DeadlineRules.dateLabel(DeadlineRules.date(due, state.zone)),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        TextButton(onClick = { keyboard?.hide(); onPicker(EditorPicker.TIME) }) {
                            Text(DeadlineRules.clockLabel(due, state.zone), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.weight(1f))
                        if (state.isPastDue) {
                            Text(
                                "이미 지난 시각",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(end = Spacing.s),
                            )
                        }
                    }
                }
            }

            SheetSection("제출 조건")
            ChipRow {
                for (condition in commonConditions) {
                    FilterChip(condition in state.conditions, { onToggleCondition(condition) }, { Text(condition) })
                }
                for (condition in state.conditions.filterNot(commonConditions::contains)) {
                    InputChip(
                        true, { onToggleCondition(condition) }, { Text(condition) },
                        trailingIcon = { Icon(Icons.Default.Close, "삭제", Modifier.size(InputChipDefaults.IconSize)) },
                    )
                }
            }
            InlineAddField(
                value = state.conditionInput,
                onValueChange = onConditionInput,
                label = "조건 직접 입력",
                enabled = state.conditionInput.isNotBlank(),
                onAdd = onAddCondition,
            )

            if (state.dueAt != null) {
                SheetSection("마감 알림")
                ChipRow {
                    FilterChip(true, {}, { Text("하루 전") }, enabled = false)
                    FilterChip(true, {}, { Text("정각") }, enabled = false)
                    for (minutes in commonReminders) {
                        FilterChip(
                            minutes in state.extraReminders,
                            { onToggleReminder(minutes) },
                            { Text(DeadlineRules.reminderLabel(minutes)) },
                        )
                    }
                    for (minutes in state.extraReminders.filterNot(commonReminders::contains)) {
                        InputChip(
                            true, { onToggleReminder(minutes) }, { Text(DeadlineRules.reminderLabel(minutes)) },
                            trailingIcon = { Icon(Icons.Default.Close, "삭제", Modifier.size(InputChipDefaults.IconSize)) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for (unit in ReminderUnit.entries) {
                        FilterChip(
                            state.reminderUnit == unit, { onReminderUnit(unit) }, { Text(unit.label) },
                            modifier = Modifier.padding(end = Spacing.s),
                        )
                    }
                }
                InlineAddField(
                    value = state.reminderAmount,
                    onValueChange = onReminderAmount,
                    label = "${state.reminderUnit.label} 전 알림 추가",
                    enabled = state.customMinutes != null && !state.duplicateReminder,
                    onAdd = onAddReminder,
                    error = if (state.duplicateReminder) "이미 있는 알림" else null,
                    keyboardType = KeyboardType.Number,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        val fallback = state.fallbackReminder
                        for (reminder in state.reminders) {
                            val color = if (reminder.isPast) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Notifications, null,
                                    Modifier.size(16.dp),
                                    tint = if (reminder.isPast) color else MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(Spacing.s))
                                Text(
                                    DeadlineRules.deadlineLabel(reminder.at, state.zone),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = color,
                                    textDecoration = if (reminder.isPast) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f),
                                )
                                val note = when {
                                    reminder.isPast -> "지남"
                                    reminder.minutesBefore == fallback -> "자동 추가"
                                    else -> DeadlineRules.reminderLabel(reminder.minutesBefore)
                                }
                                Text(
                                    note,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Button(
            onClick = onSave,
            enabled = state.title.isNotBlank() && !state.busy,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l).height(52.dp),
        ) { Text("저장", style = MaterialTheme.typography.titleMedium) }
    }

    when (state.picker) {
        EditorPicker.DATE -> DueDatePicker(
            initialDate = state.localDeadline?.toLocalDate() ?: DeadlineRules.date(state.now, state.zone),
            onDismiss = { onPicker(null) },
            onDate = onDate,
        )
        EditorPicker.TIME -> DueTimePicker(
            initialTime = state.localDeadline?.toLocalTime() ?: defaultDeadlineTime,
            onDismiss = { onPicker(null) },
            onTime = onTime,
        )
        null -> Unit
    }

    if (state.confirmDiscard) {
        AlertDialog(
            onDismissRequest = onKeepEditing,
            title = { Text("변경 사항 버리기") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("버리기") } },
            dismissButton = { TextButton(onClick = onKeepEditing) { Text("계속 작성") } },
        )
    }
    if (state.confirmPast) {
        AlertDialog(
            onDismissRequest = onKeepEditing,
            title = { Text("이미 지난 마감 시각") },
            text = { state.dueAt?.let { Text(DeadlineRules.deadlineLabel(it, state.zone)) } },
            confirmButton = { TextButton(onClick = onSavePast) { Text("그대로 저장") } },
            dismissButton = { TextButton(onClick = onKeepEditing) { Text("시간 수정") } },
        )
    }
}

@Composable
private fun SheetSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.m),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) { content() }
}

@Composable
private fun InlineAddField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    onAdd: () -> Unit,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (enabled) onAdd() }),
        trailingIcon = {
            IconButton(onClick = onAdd, enabled = enabled) { Icon(Icons.Default.Add, contentDescription = "추가") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDatePicker(initialDate: LocalDate, onDismiss: () -> Unit, onDate: (LocalDate) -> Unit) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val picker = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    picker.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                },
                enabled = picker.selectedDateMillis != null,
            ) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    ) {
        DatePicker(state = picker)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueTimePicker(initialTime: LocalTime, onDismiss: () -> Unit, onTime: (LocalTime) -> Unit) {
    val picker = rememberTimePickerState(initialTime.hour, initialTime.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("시간 선택") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(state = picker) } },
        confirmButton = {
            TextButton(onClick = { onTime(LocalTime.of(picker.hour, picker.minute)) }) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
