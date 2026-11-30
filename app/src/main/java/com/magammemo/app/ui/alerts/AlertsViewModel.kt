package com.magammemo.app.ui.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.TaskReminder
import com.magammemo.app.ui.minuteClock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AlertsUiState(
    val today: LocalDate = LocalDate.now(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val groups: Map<LocalDate, List<TaskReminder>> = emptyMap(),
    val preview: TaskReminder? = null,
) {
    val todayCount: Int get() = groups[today]?.size ?: 0
}

class AlertsViewModel(repository: TaskRepository) : ViewModel() {
    private val selected = MutableStateFlow<Pair<Long, Int>?>(null)
    val state = combine(repository.tasks, minuteClock(), selected) { tasks, now, previewKey ->
        val zone = ZoneId.systemDefault()
        val upcoming = DeadlineRules.upcomingReminders(tasks, now)
        AlertsUiState(
            today = DeadlineRules.date(now, zone),
            zone = zone,
            groups = upcoming.groupBy { DeadlineRules.date(it.reminder.at, zone) },
            // 고른 알림이 없거나 이미 지나갔으면 가장 가까운 알림을 보여준다.
            preview = upcoming.firstOrNull { (it.task.id to it.reminder.minutesBefore) == previewKey }
                ?: upcoming.firstOrNull(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlertsUiState())

    fun select(reminder: TaskReminder) {
        selected.value = reminder.task.id to reminder.reminder.minutesBefore
    }
}
