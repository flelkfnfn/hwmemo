package com.magammemo.app.ui.editor

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.magammemo.app.capture.CapturedText
import com.magammemo.app.data.TaskChange
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.ui.minuteClock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditorViewModel(private val repository: TaskRepository) : ViewModel() {
    private val draft = MutableStateFlow<EditorUiState?>(null)
    private var load: Job? = null
    val state = combine(draft, minuteClock()) { current, now ->
        current?.copy(now = now, zone = ZoneId.systemDefault())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(taskId: Long? = null, prefill: CapturedText? = null) {
        if (draft.value?.busy == true) return
        load?.cancel()
        if (taskId == null) {
            // 다른 앱에서 받아온 글이 있으면 제목과 조건 입력칸에 미리 채운다 (기준값은 빈 값이라 닫을 때 확인함).
            draft.value = EditorUiState(
                title = prefill?.title.orEmpty(),
                conditionInput = prefill?.detail.orEmpty(),
            )
            return
        }
        draft.value = null
        load = viewModelScope.launch {
            val task = repository.find(taskId) ?: return@launch
            val loaded = EditorUiState(task.id, task.title, task.dueAt, task.conditions, task.extraReminders)
            draft.value = loaded.copy(baseline = loaded.fields)
        }
    }

    /** 바뀐 내용이 있으면 확인 창을 띄우고, 없으면 바로 닫는다. */
    fun requestClose() {
        val current = draft.value ?: return
        if (current.busy) return
        if (current.isDirty) draft.value = current.copy(confirmDiscard = true, picker = null) else close()
    }

    /** 확인 없이 닫는다 (변경 사항 버리기). */
    fun close() {
        if (draft.value?.busy == true) return
        load?.cancel()
        draft.value = null
    }

    fun keepEditing() = edit { copy(confirmDiscard = false, confirmPast = false) }

    fun title(value: String) = edit { copy(title = value.take(100), error = null) }

    fun pick(picker: EditorPicker?) = edit { copy(picker = picker) }

    fun clearDue() = edit { copy(dueAt = null, picker = null) }

    fun quickDate(days: Long) = date(LocalDate.now().plusDays(days))

    fun date(date: LocalDate) = edit {
        val time = localDeadline?.toLocalTime() ?: defaultDeadlineTime
        copy(dueAt = date.atTime(time).atZone(zone).toInstant().toEpochMilli(), picker = null)
    }

    fun time(time: LocalTime) = edit {
        val date = localDeadline?.toLocalDate() ?: LocalDate.now(zone)
        copy(dueAt = date.atTime(time).atZone(zone).toInstant().toEpochMilli(), picker = null)
    }

    fun toggleCondition(value: String) = edit {
        copy(conditions = if (value in conditions) conditions - value else conditions + value)
    }

    fun conditionInput(value: String) = edit { copy(conditionInput = value) }

    fun addCondition() = edit {
        val value = conditionInput.trim()
        if (value.isEmpty()) this else copy(conditions = (conditions + value).distinct(), conditionInput = "")
    }

    fun toggleReminder(minutes: Int) = edit {
        copy(extraReminders = if (minutes in extraReminders) extraReminders - minutes else extraReminders + minutes)
    }

    fun reminderAmount(value: String) = edit {
        copy(reminderAmount = value.filter { it in '0'..'9' }.take(10))
    }

    fun reminderUnit(unit: ReminderUnit) = edit { copy(reminderUnit = unit) }

    fun addReminder() = edit {
        val minutes = customMinutes
        if (minutes == null || duplicateReminder) this
        else copy(extraReminders = extraReminders + minutes, reminderAmount = "")
    }

    fun save(onSaved: () -> Unit, allowPast: Boolean = false) {
        val stored = draft.value ?: return
        if (stored.busy || stored.title.isBlank()) return
        val due = stored.dueAt
        // 이미 지난 시각이면 한 번 확인받는다. draft 의 now 는 열 때 시각이라 현재 시각으로 비교한다.
        if (!allowPast && due != null && due <= System.currentTimeMillis()) {
            draft.value = stored.copy(confirmPast = true, picker = null)
            return
        }
        val current = stored.copy(confirmPast = false, confirmDiscard = false)
        val typedCondition = current.conditionInput.trim()
        val conditions = if (typedCondition.isEmpty()) current.conditions else current.conditions + typedCondition
        runWrite(current, "저장 실패") {
            if (repository.save(current.taskId, current.title, current.dueAt, conditions, current.extraReminders)) {
                draft.value = null
                onSaved()
            } else {
                draft.value = current.copy(error = "과제 없음")
            }
        }
    }

    fun delete(onDeleted: (TaskChange) -> Unit) {
        val current = draft.value ?: return
        val id = current.taskId ?: return
        if (current.busy) return
        runWrite(current, "삭제 실패") {
            val change = repository.delete(id)
            draft.value = null
            change?.let(onDeleted)
        }
    }

    private fun edit(transform: EditorUiState.() -> EditorUiState) {
        val current = draft.value ?: return
        if (!current.busy) draft.value = current.copy(zone = ZoneId.systemDefault()).transform()
    }

    private fun runWrite(current: EditorUiState, error: String, write: suspend () -> Unit) {
        draft.value = current.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                write()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("MagamMemo", error, exception)
                draft.value = current.copy(error = error)
            }
        }
    }
}
