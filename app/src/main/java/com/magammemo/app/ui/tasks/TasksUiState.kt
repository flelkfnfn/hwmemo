package com.magammemo.app.ui.tasks

import com.magammemo.app.domain.TaskGroups
import java.time.ZoneId

data class TasksUiState(
    val groups: TaskGroups = TaskGroups(),
    val now: Long = System.currentTimeMillis(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val completedExpanded: Boolean = false,
    val loading: Boolean = true,
)
