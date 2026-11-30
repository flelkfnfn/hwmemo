package com.magammemo.app.ui.editor

import androidx.compose.foundation.layout.Column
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
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).imePadding()) {
            Text(if (state.taskId == null) "과제 추가" else "과제 수정", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitle,
                label = { Text("제목") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (state.title.isNotBlank() && !state.busy) onSave()
                }),
            )
            Text("마감", style = MaterialTheme.typography.titleMedium)
            val today = DeadlineRules.date(state.now, state.zone)
            val chosenDate = state.localDeadline?.toLocalDate()
            val quickDates = listOf("오늘" to 0L, "내일" to 1L, "일주일 뒤" to 7L)
            FlowRow {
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
                )
                FilterChip(selected = state.dueAt == null, onClick = onClearDue, label = { Text("기한 미정") })
            }
            state.dueAt?.let { due ->
                Row {
                    TextButton(onClick = { keyboard?.hide(); onPicker(EditorPicker.DATE) }) {
                        Text(DeadlineRules.dateLabel(DeadlineRules.date(due, state.zone)))
                    }
                    TextButton(onClick = { keyboard?.hide(); onPicker(EditorPicker.TIME) }) {
                        Text(DeadlineRules.clockLabel(due, state.zone))
                    }
                }
                if (state.isPastDue) {
                    Text("이미 지난 시각", color = MaterialTheme.colorScheme.error)
                }
            }
            Text("제출 조건", style = MaterialTheme.typography.titleMedium)
            FlowRow {
                for (condition in commonConditions) {
                    FilterChip(condition in state.conditions, { onToggleCondition(condition) }, { Text(condition) })
                }
                for (condition in state.conditions.filterNot(commonConditions::contains)) {
                    InputChip(true, { onToggleCondition(condition) }, { Text(condition) })
                }
            }
            Row {
                OutlinedTextField(
                    value = state.conditionInput,
                    onValueChange = onConditionInput,
                    label = { Text("직접 입력") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddCondition() }),
                )
                TextButton(onClick = onAddCondition, enabled = state.conditionInput.isNotBlank()) { Text("추가") }
            }

            Text("마감 알림", style = MaterialTheme.typography.titleMedium)
            FlowRow {
                FilterChip(true, {}, { Text("하루 전") }, enabled = false)
                for (minutes in commonReminders) {
                    FilterChip(
                        minutes in state.extraReminders,
                        { onToggleReminder(minutes) },
                        { Text(DeadlineRules.reminderLabel(minutes)) },
                    )
                }
                for (minutes in state.extraReminders.filterNot(commonReminders::contains)) {
                    InputChip(true, { onToggleReminder(minutes) }, { Text(DeadlineRules.reminderLabel(minutes)) })
                }
            }
            Row {
                OutlinedTextField(
                    value = state.reminderAmount,
                    onValueChange = onReminderAmount,
                    label = { Text("숫자") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddReminder() }),
                )
                TextButton(onClick = onAddReminder, enabled = state.customMinutes != null && !state.duplicateReminder) {
                    Text("추가")
                }
            }
            FlowRow {
                for (unit in ReminderUnit.entries) {
                    FilterChip(state.reminderUnit == unit, { onReminderUnit(unit) }, { Text(unit.label) })
                }
            }
            if (state.duplicateReminder) Text("중복 알림")
            for (reminder in state.reminders) {
                val label = DeadlineRules.reminderLabel(reminder.minutesBefore)
                val at = DeadlineRules.deadlineLabel(reminder.at, state.zone)
                Text(if (reminder.isPast) "$label · $at · 지남" else "$label · $at")
            }
            state.error?.let { Text(it) }
        }
        Row {
            Button(onClick = onSave, enabled = state.title.isNotBlank() && !state.busy) { Text("저장") }
            if (state.taskId != null) {
                TextButton(onClick = onDelete, enabled = !state.busy) { Text("삭제") }
            }
        }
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
