package com.magammemo.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.magammemo.app.data.Task
import com.magammemo.app.data.TaskChange
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.ui.minuteClock
import java.time.ZoneId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    private val completedExpanded = MutableStateFlow(false)
    private val snackbars = Channel<TaskSnackbar>(Channel.BUFFERED)
    val messages = snackbars.receiveAsFlow()

    val state = combine(repository.tasks, minuteClock(), completedExpanded) { tasks, now, expanded ->
        TasksUiState(DeadlineRules.group(tasks, now), now, ZoneId.systemDefault(), expanded, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun toggleCompletedSection() {
        completedExpanded.value = !completedExpanded.value
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            val change = repository.setDone(task.id, !task.isDone) ?: return@launch
            val message = if (task.isDone) "완료 취소" else "제출 완료"
            snackbars.send(TaskSnackbar(message, change))
        }
    }

    fun taskDeleted(change: TaskChange) {
        viewModelScope.launch { snackbars.send(TaskSnackbar("과제 삭제", change)) }
    }

    fun undo(change: TaskChange) {
        viewModelScope.launch { repository.undo(change) }
    }
}

data class TaskSnackbar(val message: String, val change: TaskChange)
