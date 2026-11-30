package com.magammemo.app.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules

@Composable
fun TasksScreen(
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
    onToggleCompleted: () -> Unit,
) {
    val groups = state.groups
    LazyColumn(Modifier.fillMaxSize()) {
        item("date") {
            ListItem(headlineContent = { Text(DeadlineRules.dateLabel(DeadlineRules.date(state.now, state.zone))) })
        }
        if (state.loading) return@LazyColumn

        val nearest = groups.upcoming.firstOrNull()
        if (nearest == null) {
            item("empty") { ListItem(headlineContent = { Text("다가오는 마감 없음") }) }
        } else {
            item(nearest.id) {
                Card(onClick = { onTaskClick(nearest.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ListItem(
                            headlineContent = { Text(nearest.title, style = MaterialTheme.typography.headlineSmall) },
                            overlineContent = { Text(DeadlineRules.dDay(nearest.dueAt, state.now, state.zone)) },
                            supportingContent = {
                                Column {
                                    Text(DeadlineRules.deadlineLabel(nearest.dueAt, state.zone))
                                    DeadlineRules.remaining(nearest.dueAt, state.now)?.let { Text(it) }
                                    nearest.conditions.forEach { Text(it) }
                                }
                            },
                        )
                        Button(onClick = { onToggleDone(nearest) }) { Text("제출 완료") }
                    }
                }
            }
        }
        taskSection("이후 마감", groups.upcoming.drop(1), state, onTaskClick, onToggleDone)
        taskSection("마감 지남", groups.overdue, state, onTaskClick, onToggleDone)
        taskSection("기한 미정", groups.undated, state, onTaskClick, onToggleDone)
        item("completed") {
            ListItem(
                modifier = Modifier.clickable(onClickLabel = if (state.completedExpanded) "접기" else "펼치기") {
                    onToggleCompleted()
                },
                headlineContent = { Text("제출 완료") },
                trailingContent = {
                    Icon(
                        if (state.completedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                    )
                },
            )
        }
        if (state.completedExpanded) {
            taskRows(groups.completed, state, onTaskClick, onToggleDone)
        }
    }
}

private fun LazyListScope.taskSection(
    title: String,
    tasks: List<Task>,
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
) {
    if (tasks.isEmpty()) return
    item(title) { ListItem(headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) }) }
    taskRows(tasks, state, onTaskClick, onToggleDone)
}

private fun LazyListScope.taskRows(
    tasks: List<Task>,
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
) {
    items(tasks, key = Task::id) { task ->
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "과제 수정") { onTaskClick(task.id) },
            leadingContent = { Text(DeadlineRules.dDay(task.dueAt, state.now, state.zone)) },
            headlineContent = { Text(task.title) },
            supportingContent = { Text(DeadlineRules.taskDetails(task, state.zone)) },
            trailingContent = {
                Checkbox(
                    checked = task.isDone,
                    onCheckedChange = { onToggleDone(task) },
                    modifier = Modifier.semantics {
                        contentDescription = if (task.isDone) "완료 취소" else "제출 완료"
                    },
                )
            },
        )
    }
}
