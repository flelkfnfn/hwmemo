package com.magammemo.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.magammemo.app.TaskLinks
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.domain.Urgency
import com.magammemo.app.magamApp
import com.magammemo.app.ui.theme.Brand
import java.time.ZoneId

/** 화면 설계 A(홈 위젯): 다가오는 과제와 + 버튼. 웹 MVP의 중형 위젯과 같은 구성이다. */
class DeadlineWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.magamApp.repository
        val initialTasks = repository.readAll()
        provideContent {
            val tasks by repository.tasks.collectAsState(initialTasks)
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val groups = DeadlineRules.group(tasks, now)
            val shown = groups.upcoming.take(3)
            val openCount = groups.upcoming.size + groups.overdue.size + groups.undated.size
            Column(
                GlanceModifier.fillMaxSize().background(Brand.white).cornerRadius(22.dp).padding(14.dp),
            ) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        GlanceModifier.size(20.dp).background(Brand.greenStrong).cornerRadius(6.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("✓", style = style(Brand.white, 11, bold = true)) }
                    Spacer(GlanceModifier.width(6.dp))
                    Text("마감메모", style = style(Brand.textStrong, 13, bold = true))
                    Spacer(GlanceModifier.width(6.dp))
                    Text("${openCount}개", style = style(Brand.textNeutral, 12), modifier = GlanceModifier.defaultWeight())
                    Box(
                        GlanceModifier.size(32.dp).background(Brand.greenStrong).cornerRadius(16.dp)
                            .clickable(actionStartActivity(TaskLinks.intent(context))),
                        contentAlignment = Alignment.Center,
                    ) { Text("+", style = style(Brand.white, 20)) }
                }
                Spacer(GlanceModifier.height(8.dp))
                if (shown.isEmpty()) {
                    Text("다가오는 마감 없음", style = style(Brand.textNeutral, 13), modifier = GlanceModifier.padding(top = 10.dp))
                }
                for (task in shown) {
                    val urgency = DeadlineRules.urgency(task, now, zone)
                    TaskLine(
                        dDay = DeadlineRules.dDay(task.dueAt, now, zone),
                        dDayColor = if (urgency == Urgency.TODAY) Brand.mustardHeavy else Brand.greenStrong,
                        title = task.title,
                        time = DeadlineRules.whenLabel(task.dueAt, now, zone),
                        open = actionStartActivity(TaskLinks.intent(context, task.id)),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskLine(dDay: String, dDayColor: Color, title: String, time: String, open: Action) {
    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 6.dp).clickable(open),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(dDay, style = style(dDayColor, 12, bold = true), modifier = GlanceModifier.width(48.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(title, style = style(Brand.textStrong, 13, bold = true), maxLines = 1)
            Text(time, style = style(Brand.textNeutral, 12), maxLines = 1)
        }
    }
}

private fun style(color: Color, size: Int, bold: Boolean = false) = TextStyle(
    color = ColorProvider(color, color),
    fontSize = size.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
)
