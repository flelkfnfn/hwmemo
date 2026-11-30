package com.magammemo.app.ui.editor

import com.magammemo.app.domain.DeadlineRules
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

internal val commonConditions = listOf("PDF만", "LMS 제출", "파일명 학번_이름", "출력본 지참")
internal val commonReminders = listOf(180, 60, 30)
internal val defaultDeadlineTime: LocalTime = LocalTime.of(23, 59)

enum class EditorPicker { DATE, TIME }

data class EditorFields(
    val title: String = "",
    val dueAt: Long? = null,
    val conditions: List<String> = emptyList(),
    val extraReminders: List<Int> = emptyList(),
)

enum class ReminderUnit(val label: String, val minutes: Int) {
    MINUTES("분", 1),
    HOURS("시간", 60),
    DAYS("일", DeadlineRules.DAY_MINUTES),
}

data class EditorUiState(
    val taskId: Long? = null,
    val title: String = "",
    val dueAt: Long? = null,
    val conditions: List<String> = emptyList(),
    val extraReminders: List<Int> = emptyList(),
    val conditionInput: String = "",
    val reminderAmount: String = "",
    val reminderUnit: ReminderUnit = ReminderUnit.MINUTES,
    val picker: EditorPicker? = null,
    val now: Long = System.currentTimeMillis(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val busy: Boolean = false,
    val error: String? = null,
    /** 시트를 열었을 때의 값. 이것과 다르면 닫기 전에 확인한다. */
    val baseline: EditorFields = EditorFields(),
    val confirmDiscard: Boolean = false,
    val confirmPast: Boolean = false,
) {
    val fields get() = EditorFields(title.trim(), dueAt, conditions, extraReminders.sorted())
    val isDirty get() = fields != baseline || conditionInput.isNotBlank()
    val isPastDue get() = dueAt != null && dueAt <= now
    val localDeadline get() = dueAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
    /** 저장할 때 자동으로 더해질 알림. 남은 알림이 있으면 null. */
    val fallbackReminder get() = DeadlineRules.fallbackReminder(dueAt, extraReminders, now)
    val reminders get() = DeadlineRules.reminders(dueAt, extraReminders + listOfNotNull(fallbackReminder), now)
    val customMinutes: Int?
        get() = reminderAmount.toIntOrNull()?.let { it.toLong() * reminderUnit.minutes }
            ?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
    val duplicateReminder get() = customMinutes?.let { it in DeadlineRules.offsets(extraReminders) } ?: false
}
