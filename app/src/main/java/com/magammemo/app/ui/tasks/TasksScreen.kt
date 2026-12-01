package com.magammemo.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.Urgency
import com.magammemo.app.ui.components.CheckCircleButton
import com.magammemo.app.ui.components.ConditionTag
import com.magammemo.app.ui.components.Count
import com.magammemo.app.ui.components.DDayBadge
import com.magammemo.app.ui.components.EmptyBox
import com.magammemo.app.ui.components.GroupHeader
import com.magammemo.app.ui.components.PageHeader
import com.magammemo.app.ui.components.Pill
import com.magammemo.app.ui.theme.Brand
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
        contentPadding = PaddingValues(start = Spacing.page, end = Spacing.page, bottom = Spacing.xl),
    ) {
        item("header") {
            PageHeader("과제", date = DeadlineRules.dateLabel(DeadlineRules.date(state.now, state.zone)))
        }
        if (state.loading) return@LazyColumn

        // 화면 설계 D: 가장 가까운 마감 → 이후 마감 → 마감 지남 → 기한 미정 → 제출 완료
        item("hero") {
            val nearest = groups.upcoming.firstOrNull()
            if (nearest == null) {
                EmptyBox("다가오는 마감 없음", "과제 추가를 눌러 수업에서 들은 과제를 기록", Modifier.fillMaxWidth().padding(top = 20.dp))
            } else {
                HeroCard(nearest, state, onClick = { onTaskClick(nearest.id) }, onDone = { onToggleDone(nearest) })
            }
        }
        taskGroup("이후 마감", groups.upcoming.drop(1), state, onTaskClick, onToggleDone)
        taskGroup("마감 지남", groups.overdue, state, onTaskClick, onToggleDone, warning = true)
        taskGroup("기한 미정", groups.undated, state, onTaskClick, onToggleDone)

        if (groups.completed.isNotEmpty()) {
            item("completed") {
                Row(
                    Modifier
                        .padding(top = 24.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClickLabel = if (state.completedExpanded) "접기" else "펼치기") { onToggleCompleted() }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("제출 완료", style = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold), color = Brand.textStrong)
                    Spacer(Modifier.width(6.dp))
                    Count(groups.completed.size)
                    Spacer(Modifier.weight(1f))
                    Icon(
                        if (state.completedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Brand.textAlternative,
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

private fun LazyListScope.taskGroup(
    title: String,
    tasks: List<Task>,
    state: TasksUiState,
    onTaskClick: (Long) -> Unit,
    onToggleDone: (Task) -> Unit,
    warning: Boolean = false,
) {
    if (tasks.isEmpty()) return
    item(title) { GroupHeader(title, tasks.size, warning) }
    items(tasks, key = Task::id) { task ->
        TaskRow(task, state, { onTaskClick(task.id) }, { onToggleDone(task) })
    }
}

/** 가장 가까운 마감. 오늘 마감이면 머스터드, 아니면 민트. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(task: Task, state: TasksUiState, onClick: () -> Unit, onDone: () -> Unit) {
    val today = DeadlineRules.urgency(task, state.now, state.zone) == Urgency.TODAY
    val pillBg = if (today) Brand.mustardWeak else Brand.greenWeak
    val pillFg = if (today) Brand.mustardHeavy else Brand.green30
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(if (today) Brand.mustardBg else Brand.greenBg),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "과제 수정", onClick = onClick)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(if (today) "오늘 마감" else "가장 가까운 마감", pillBg, pillFg)
                Spacer(Modifier.width(6.dp))
                Pill(DeadlineRules.dDay(task.dueAt, state.now, state.zone), pillBg, pillFg)
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Brand.textAlternative)
            }
            Text(
                task.title,
                style = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold),
                color = Brand.textStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                "${DeadlineRules.whenLabel(task.dueAt, state.now, state.zone)} 마감",
                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                color = Brand.textNeutral,
                modifier = Modifier.padding(top = 2.dp),
            )
            DeadlineRules.remaining(task.dueAt, state.now)?.let { left ->
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        left,
                        style = TextStyle(fontSize = 32.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold),
                        color = if (today) Brand.mustardHeavy else Brand.greenStrong,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "남음",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = Brand.textNeutral,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            FlowRow(
                Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (task.conditions.isEmpty()) ConditionTag("제출 조건 미입력", muted = true)
                task.conditions.forEach { ConditionTag(it) }
            }
        }
        val buttonShape = RoundedCornerShape(12.dp)
        Row(
            Modifier
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(buttonShape)
                .background(Brand.white)
                .border(1.dp, Brand.lineStrong, buttonShape)
                .clickable(onClick = onDone),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("✓", color = Brand.greenStrong, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold))
            Spacer(Modifier.width(6.dp))
            Text("제출 완료", color = Brand.textNormal, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun TaskRow(task: Task, state: TasksUiState, onClick: () -> Unit, onToggle: () -> Unit) {
    val urgency = DeadlineRules.urgency(task, state.now, state.zone)
    val meta = buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.SemiBold,
                color = if (urgency == Urgency.OVERDUE) Brand.redStrong else Brand.textNormal,
            ),
        ) { append(DeadlineRules.whenLabel(task.dueAt, state.now, state.zone)) }
        if (task.conditions.isNotEmpty()) append(" · " + task.conditions.joinToString(" · "))
    }
    Row(
        Modifier
            .padding(top = 2.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "과제 수정", onClick = onClick)
            .padding(start = 0.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DDayBadge(DeadlineRules.dDay(task.dueAt, state.now, state.zone), urgency)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                task.title,
                style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
                color = if (task.isDone) Brand.textNeutral else Brand.textStrong,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                meta,
                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                color = Brand.textNeutral,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CheckCircleButton(task.isDone, onToggle)
    }
}
