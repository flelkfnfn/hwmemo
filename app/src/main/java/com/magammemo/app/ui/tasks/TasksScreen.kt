package com.magammemo.app.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.ui.components.DDayBadge
import com.magammemo.app.ui.components.EmptyState
import com.magammemo.app.ui.components.SectionHeader
import com.magammemo.app.ui.components.Tag
import com.magammemo.app.ui.theme.FabClearance
import com.magammemo.app.ui.theme.Spacing

@Composable
fun TasksScreen(
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
    onToggleCompleted: () -> Unit,
) {
    val groups = state.groups
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.xs, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (state.loading) return@LazyColumn

        val nothingOpen = groups.upcoming.isEmpty() && groups.overdue.isEmpty() && groups.undated.isEmpty()
        if (nothingOpen) {
            item("empty") {
                EmptyState(
                    Icons.Default.CheckCircle,
                    "남은 과제 없음",
                    "수업에서 들은 과제를 과제 추가로 바로 기록",
                )
            }
        }

        // 마감이 지났지만 아직 제출하지 않은 과제가 가장 급하므로 맨 위에 둔다.
        taskSection("마감 지남", groups.overdue, state, onTaskClick, onToggleDone, isWarning = true)

        groups.upcoming.firstOrNull()?.let { nearest ->
            item("nearest-header") { SectionHeader("다음 마감") }
            item(nearest.id) {
                NearestCard(nearest, state, onClick = { onTaskClick(nearest.id) }, onDone = { onToggleDone(nearest) })
            }
        }
        taskSection("이후 마감", groups.upcoming.drop(1), state, onTaskClick, onToggleDone)
        taskSection("기한 미정", groups.undated, state, onTaskClick, onToggleDone)

        if (groups.completed.isNotEmpty()) {
            item("completed") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = if (state.completedExpanded) "접기" else "펼치기") {
                            onToggleCompleted()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader("제출 완료", groups.completed.size, modifier = Modifier.weight(1f))
                    Icon(
                        if (state.completedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.s),
                    )
                }
            }
            if (state.completedExpanded) {
                items(groups.completed, key = Task::id) { task ->
                    TaskRow(task, state, { onTaskClick(task.id) }, { onToggleDone(task) })
                }
            }
        }
    }
}

private fun LazyListScope.taskSection(
    title: String,
    tasks: List<Task>,
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
    isWarning: Boolean = false,
) {
    if (tasks.isEmpty()) return
    item(title) {
        SectionHeader(
            title,
            tasks.size,
            color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    items(tasks, key = Task::id) { task ->
        TaskRow(task, state, { onTaskClick(task.id) }, { onToggleDone(task) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NearestCard(task: Task, state: TasksUiState, onClick: () -> Unit, onDone: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(Spacing.l + Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DDayBadge(
                    DeadlineRules.dDay(task.dueAt, state.now, state.zone),
                    DeadlineRules.urgency(task, state.now, state.zone),
                )
                Spacer(Modifier.weight(1f))
                DeadlineRules.remaining(task.dueAt, state.now)?.let {
                    Text("$it 남음", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                task.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            Text(DeadlineRules.deadlineLabel(task.dueAt, state.zone), style = MaterialTheme.typography.bodyLarge)
            if (task.conditions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    task.conditions.forEach { Tag(it, container = MaterialTheme.colorScheme.surfaceContainerLowest) }
                }
            }
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("제출 완료")
            }
        }
    }
}

@Composable
private fun TaskRow(task: Task, state: TasksUiState, onClick: () -> Unit, onToggle: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.padding(start = Spacing.l, end = Spacing.xs, top = Spacing.m, bottom = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DDayBadge(
                DeadlineRules.dDay(task.dueAt, state.now, state.zone),
                DeadlineRules.urgency(task, state.now, state.zone),
            )
            Spacer(Modifier.width(Spacing.m))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (task.isDone) muted else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                )
                Text(
                    DeadlineRules.taskDetails(task, state.zone),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Checkbox(
                checked = task.isDone,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics { contentDescription = if (task.isDone) "완료 취소" else "제출 완료" },
            )
        }
    }
}
