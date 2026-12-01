package com.magammemo.app.alarm

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.magammemo.app.R
import com.magammemo.app.TaskLinks
import androidx.glance.appwidget.updateAll
import com.magammemo.app.alarm.AlarmScheduler.Companion.ACTION_COMPLETE
import com.magammemo.app.alarm.AlarmScheduler.Companion.ACTION_REFRESH_WIDGET
import com.magammemo.app.alarm.AlarmScheduler.Companion.ACTION_REMIND
import com.magammemo.app.alarm.AlarmScheduler.Companion.EXTRA_AT
import com.magammemo.app.alarm.AlarmScheduler.Companion.EXTRA_ID
import com.magammemo.app.alarm.AlarmScheduler.Companion.EXTRA_MINUTES
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules
import com.magammemo.app.runAsync
import com.magammemo.app.widget.DeadlineWidget
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_WIDGET) {
            runAsync(context) {
                DeadlineWidget().updateAll(context)
                quickAdd.update(repository.readAll())
                alarms.scheduleMidnightRefresh()
            }
            return
        }
        val id = intent.getLongExtra(EXTRA_ID, 0)
        if (id <= 0) return
        when (intent.action) {
            ACTION_COMPLETE -> runAsync(context) { repository.setDone(id, true) }
            ACTION_REMIND -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)
                val at = intent.getLongExtra(EXTRA_AT, 0)
                if (minutes <= 0 || at <= 0) return
                runAsync(context) {
                    repository.withCurrentReminder(id, minutes, at) { task ->
                        notify(context, task, minutes)
                    }
                    // 정각 알림 뒤에는 상시 알림의 "다음 마감"이 바뀐다.
                    quickAdd.update(repository.readAll())
                }
            }
        }
    }

    private fun notify(context: Context, task: Task, minutes: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(context, 0, TaskLinks.intent(context, task.id), flags)
        val completeIntent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_COMPLETE)
            .setData(Uri.parse("magammemo://complete/${task.id}"))
            .putExtra(EXTRA_ID, task.id)
        val complete = PendingIntent.getBroadcast(context, 0, completeIntent, flags)
        val detail = DeadlineRules.taskDetails(task, ZoneId.systemDefault())
        val notification = NotificationCompat.Builder(context, AlarmScheduler.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(ContextCompat.getColor(context, R.color.brand_green))
            .setContentTitle(DeadlineRules.reminderTitle(task, minutes))
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_stat_notify, context.getString(R.string.mark_done), complete)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(
            AlarmScheduler.notificationTag(task.id, minutes), AlarmScheduler.NOTIFICATION_ID, notification,
        )
    }
}
