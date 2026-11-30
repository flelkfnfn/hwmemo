package com.magammemo.app.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.magammemo.app.R
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.reminders), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** 정확한 시각 알림을 쓸 수 있는지. Android 12 미만은 항상 가능. */
    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun schedule(task: Task, now: Long) {
        if (task.isDone) return
        for (reminder in DeadlineRules.reminders(task.dueAt, task.extraReminders, now)) {
            if (reminder.isPast) continue
            val intent = alarmIntent(task.id, reminder.minutesBefore).putExtra(EXTRA_AT, reminder.at)
            val operation = PendingIntent.getBroadcast(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            try {
                if (canScheduleExact()) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, operation)
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, operation)
                }
            } catch (_: SecurityException) {
                // Exact alarm access can change between checking it and scheduling.
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, operation)
            }
        }
    }

    fun cancel(task: Task) {
        for (minutes in DeadlineRules.offsets(task.extraReminders)) {
            PendingIntent.getBroadcast(
                context, 0, alarmIntent(task.id, minutes),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )?.let { operation ->
                alarms.cancel(operation)
                operation.cancel()
            }
            notifications.cancel(notificationTag(task.id, minutes), NOTIFICATION_ID)
        }
    }

    /** 위젯의 D-day가 날짜가 바뀐 직후 갱신되도록 다음 자정 1분 뒤에 깨운다. */
    fun scheduleMidnightRefresh(now: ZonedDateTime = ZonedDateTime.now()) {
        val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusMinutes(1)
        val operation = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, AlarmReceiver::class.java).setAction(ACTION_REFRESH_WIDGET),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // 정확할 필요가 없고 기기를 깨울 필요도 없다.
        alarms.set(AlarmManager.RTC, next.toInstant().toEpochMilli(), operation)
    }

    private fun alarmIntent(id: Long, minutes: Int): Intent =
        Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_REMIND)
            .setData(Uri.parse("magammemo://reminders/$id/$minutes"))
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_MINUTES, minutes)

    companion object {
        const val CHANNEL = "deadlines"
        const val NOTIFICATION_ID = 1
        const val ACTION_REMIND = "com.magammemo.app.REMIND"
        const val ACTION_COMPLETE = "com.magammemo.app.COMPLETE"
        const val ACTION_REFRESH_WIDGET = "com.magammemo.app.REFRESH_WIDGET"
        const val EXTRA_ID = "taskId"
        const val EXTRA_MINUTES = "minutesBefore"
        const val EXTRA_AT = "reminderAt"

        fun notificationTag(id: Long, minutes: Int) = "$id:$minutes"
    }
}
