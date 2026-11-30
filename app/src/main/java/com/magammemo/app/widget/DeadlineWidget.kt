package com.magammemo.app.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.text.Text
import com.magammemo.app.TaskLinks
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.magamApp
import java.time.ZoneId

class DeadlineWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = context.magamApp.repository
        val initialTasks = repository.readAll()
        provideContent {
            val tasks by repository.tasks.collectAsState(initialTasks)
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val upcoming = DeadlineRules.group(tasks, now).upcoming.take(3)
            Column(GlanceModifier.fillMaxSize()) {
                Row { Button("+", actionStartActivity(TaskLinks.intent(context))) }
                if (upcoming.isEmpty()) Text("다가오는 마감 없음")
                for (task in upcoming) {
                    val open = actionStartActivity(TaskLinks.intent(context, task.id))
                    Column(GlanceModifier.fillMaxWidth().clickable(open)) {
                        Text("${DeadlineRules.dDay(task.dueAt, now, zone)} · ${task.title}", maxLines = 1)
                        Text(DeadlineRules.deadlineLabel(task.dueAt, zone), maxLines = 1)
                    }
                }
            }
        }
    }
}
