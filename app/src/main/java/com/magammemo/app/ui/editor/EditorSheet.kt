package com.magammemo.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.ui.components.PillChip
import com.magammemo.app.ui.theme.Brand
import com.magammemo.app.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Brand.white,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.page)
                .imePadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (state.taskId == null) "새 과제" else "과제 수정",
                    style = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold),
                    color = Brand.textNeutral,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRequestClose) {
                    Icon(Icons.Default.Close, contentDescription = "닫기", tint = Brand.textNeutral)
                }
            }
            TextField(
                value = state.title,
                onValueChange = onTitle,
                placeholder = { Text("과제 제목", style = TitleStyle, color = Brand.textAlternative) },
                textStyle = TitleStyle.copy(color = Brand.textStrong),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Brand.greenStrong,
                    unfocusedIndicatorColor = Brand.lineStrong,
                    cursorColor = Brand.greenStrong,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (state.title.isNotBlank() && !state.busy) onSave()
                }),
            )

            Block("마감") {
                val today = DeadlineRules.date(state.now, state.zone)
                val chosenDate = state.localDeadline?.toLocalDate()
                val quickDates = listOf("오늘" to 0L, "내일" to 1L, "일주일 뒤" to 7L)
                ChipRow {
                    PillChip("기한 미정", state.dueAt == null, onClearDue)
                    for ((label, days) in quickDates) {
                        PillChip(label, chosenDate == today.plusDays(days), { onQuickDate(days) })
                    }
                    PillChip(
                        "날짜 선택",
                        chosenDate != null && quickDates.none { chosenDate == today.plusDays(it.second) },
                        { keyboard?.hide(); onPicker(EditorPicker.DATE) },
                    )
                }
                state.dueAt?.let { due ->
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        FieldButton(DeadlineRules.dateLabel(DeadlineRules.date(due, state.zone)), Modifier.weight(1f)) {
                            keyboard?.hide(); onPicker(EditorPicker.DATE)
                        }
                        FieldButton(DeadlineRules.clockLabel(due, state.zone), Modifier.weight(1f)) {
                            keyboard?.hide(); onPicker(EditorPicker.TIME)
                        }
                    }
                    if (state.isPastDue) ErrorText("이미 지난 시각입니다")
                }
            }

            Block("제출 조건", hint = "선택") {
                ChipRow {
                    for (condition in commonConditions) {
                        PillChip(condition, condition in state.conditions, { onToggleCondition(condition) })
                    }
                    for (condition in state.conditions.filterNot(commonConditions::contains)) {
                        PillChip(condition, true, null, onRemove = { onToggleCondition(condition) })
                    }
                }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandField(
                        value = state.conditionInput,
                        onValueChange = onConditionInput,
                        placeholder = "직접 입력",
                        onDone = onAddCondition,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    SubButton("추가", enabled = state.conditionInput.isNotBlank(), onClick = onAddCondition)
                }
            }

            Block("마감 알림") {
                if (state.dueAt == null) {
                    Text(
                        "마감을 정하면 하루 전과 정각에 알림이 울립니다",
                        style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                        color = Brand.textNeutral,
                    )
                    return@Block
                }
                var customOpen by rememberSaveable { mutableStateOf(false) }
                ChipRow {
                    PillChip("하루 전", true, null)
                    PillChip("정각", true, null)
                    for (minutes in commonReminders) {
                        PillChip(DeadlineRules.reminderLabel(minutes), minutes in state.extraReminders, { onToggleReminder(minutes) })
                    }
                    for (minutes in state.extraReminders.filterNot(commonReminders::contains)) {
                        PillChip(DeadlineRules.reminderLabel(minutes), true, null, onRemove = { onToggleReminder(minutes) })
                    }
                    PillChip(if (customOpen) "직접 입력 닫기" else "+ 직접 입력", false, { customOpen = !customOpen }, ghost = true)
                }
                if (customOpen) {
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrandField(
                            value = state.reminderAmount,
                            onValueChange = onReminderAmount,
                            placeholder = "숫자",
                            onDone = onAddReminder,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.widthIn(max = 96.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        for (unit in ReminderUnit.entries) {
                            PillChip("${unit.label} 전", state.reminderUnit == unit, { onReminderUnit(unit) })
                            Spacer(Modifier.width(4.dp))
                        }
                    }
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.duplicateReminder) ErrorText("이미 있는 알림 시점입니다", Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                        SubButton("추가", enabled = state.customMinutes != null && !state.duplicateReminder, onClick = onAddReminder)
                    }
                }
                AlarmTimes(state)
            }
            state.error?.let { ErrorText(it) }
            Spacer(Modifier.height(Spacing.page))
        }
        HorizontalDivider(color = Brand.lineNormal)
        Row(
            Modifier.padding(horizontal = Spacing.page, vertical = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (state.taskId != null) {
                Button(
                    onClick = onDelete,
                    enabled = !state.busy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.redWeak, contentColor = Brand.redStrong),
                    modifier = Modifier.height(56.dp),
                ) { Text("삭제", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
            }
            Button(
                onClick = onSave,
                enabled = state.title.isNotBlank() && !state.busy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand.greenStrong,
                    contentColor = Brand.white,
                    disabledContainerColor = Brand.greenStrong.copy(alpha = 0.4f),
                    disabledContentColor = Brand.white,
                ),
                modifier = Modifier.weight(1f).height(56.dp),
            ) { Text("저장", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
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
            containerColor = Brand.white,
            title = { Text("작성 중인 내용을 버릴까요?", fontWeight = FontWeight.Bold) },
            confirmButton = { TextButton(onClick = onDismiss) { Text("버리기", color = Brand.redStrong) } },
            dismissButton = { TextButton(onClick = onKeepEditing) { Text("계속 작성", color = Brand.greenStrong) } },
        )
    }
    if (state.confirmPast) {
        AlertDialog(
            onDismissRequest = onKeepEditing,
            containerColor = Brand.white,
            title = { Text("이미 지난 마감 시각입니다", fontWeight = FontWeight.Bold) },
            text = { state.dueAt?.let { Text(DeadlineRules.deadlineLabel(it, state.zone)) } },
            confirmButton = { TextButton(onClick = onSavePast) { Text("그대로 저장", color = Brand.greenStrong) } },
            dismissButton = { TextButton(onClick = onKeepEditing) { Text("시간 수정", color = Brand.textNeutral) } },
        )
    }
}

private val TitleStyle = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold)

@Composable
private fun Block(label: String, hint: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = Spacing.xl)) {
        Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
            Text(label, style = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold), color = Brand.textStrong)
            if (hint != null) {
                Spacer(Modifier.width(6.dp))
                Text(hint, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = Brand.textNeutral)
            }
        }
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

/** 날짜·시간처럼 눌러서 고르는 입력 칸. */
@Composable
private fun FieldButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Brand.lineStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand.textStrong),
        modifier = modifier.height(48.dp),
    ) { Text(text, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium)) }
}

@Composable
private fun BrandField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Brand.textNeutral) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Brand.greenStrong,
            unfocusedBorderColor = Brand.lineStrong,
            cursorColor = Brand.greenStrong,
            focusedTextColor = Brand.textStrong,
            unfocusedTextColor = Brand.textStrong,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier,
    )
}

/** 연한 민트 바탕의 보조 버튼. */
@Composable
private fun SubButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Brand.greenWeak,
            contentColor = Brand.greenStrong,
            disabledContainerColor = Brand.greenWeak.copy(alpha = 0.4f),
            disabledContentColor = Brand.greenStrong.copy(alpha = 0.4f),
        ),
        modifier = Modifier.height(48.dp),
    ) { Text(text, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)) }
}

@Composable
private fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
        color = Brand.redStrong,
        modifier = modifier.padding(top = Spacing.s),
    )
}

/** 선택한 알림이 실제로 울리는 시각 목록. */
@Composable
private fun AlarmTimes(state: EditorUiState) {
    val fallback = state.fallbackReminder
    Column(
        Modifier
            .padding(top = Spacing.m)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Brand.layer2)
            .padding(horizontal = 14.dp, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        for (reminder in state.reminders) {
            val dim = reminder.isPast
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    DeadlineRules.reminderLabel(reminder.minutesBefore),
                    style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                    color = if (dim) Brand.textAlternative else Brand.textNeutral,
                    modifier = Modifier.width(64.dp),
                )
                Text(
                    DeadlineRules.whenLabel(reminder.at, state.now, state.zone),
                    style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                    color = if (dim) Brand.textAlternative else Brand.textNormal,
                    modifier = Modifier.weight(1f),
                )
                val note = when {
                    dim -> "지남"
                    reminder.minutesBefore == fallback -> "자동 추가"
                    else -> null
                }
                note?.let {
                    Text(it, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = Brand.textNeutral)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDatePicker(initialDate: LocalDate, onDismiss: () -> Unit, onDate: (LocalDate) -> Unit) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val picker = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    val colors = DatePickerDefaults.colors(
        containerColor = Brand.white,
        selectedDayContainerColor = Brand.greenStrong,
        todayDateBorderColor = Brand.greenStrong,
        todayContentColor = Brand.greenStrong,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            TextButton(
                onClick = {
                    picker.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                },
                enabled = picker.selectedDateMillis != null,
            ) { Text("확인", color = Brand.greenStrong) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = Brand.textNeutral) } },
    ) {
        DatePicker(state = picker, colors = colors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueTimePicker(initialTime: LocalTime, onDismiss: () -> Unit, onTime: (LocalTime) -> Unit) {
    val picker = rememberTimePickerState(initialTime.hour, initialTime.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Brand.white,
        title = { Text("마감 시간", fontWeight = FontWeight.Bold) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(state = picker) } },
        confirmButton = {
            TextButton(onClick = { onTime(LocalTime.of(picker.hour, picker.minute)) }) { Text("확인", color = Brand.greenStrong) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소", color = Brand.textNeutral) } },
    )
}
