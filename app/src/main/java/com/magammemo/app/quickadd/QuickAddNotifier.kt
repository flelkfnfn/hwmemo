package com.magammemo.app.quickadd

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.magammemo.app.R
import com.magammemo.app.TaskLinks
import com.magammemo.app.data.Task
import com.magammemo.app.domain.DeadlineRules
import java.time.ZoneId

/**
 * 잠금화면과 알림창에 항상 떠 있는 "빠른 추가" 알림.
 * 다음 마감 한 개와 [과제 추가] 버튼을 보여 준다. 알림 탭의 스위치로 켜고 끄며, 기본은 꺼짐이다.
 */
class QuickAddNotifier(private val context: Context) {
    private val preferences = context.getSharedPreferences("quick_add", Context.MODE_PRIVATE)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    var enabled: Boolean
        get() = preferences.getBoolean(KEY_ENABLED, false)
        set(value) = preferences.edit().putBoolean(KEY_ENABLED, value).apply()

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL, context.getString(R.string.quick_add_channel), NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notifications.createNotificationChannel(channel)
    }

    /** 켜져 있으면 최신 과제 목록으로 다시 그리고, 꺼져 있으면 지운다. */
    fun update(tasks: List<Task>, now: Long = System.currentTimeMillis()) {
        if (!enabled || !canPost()) {
            notifications.cancel(NOTIFICATION_ID)
            return
        }
        val zone = ZoneId.systemDefault()
        val next = DeadlineRules.group(tasks, now).upcoming.firstOrNull()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val add = PendingIntent.getActivity(context, REQUEST_ADD, intent(context), flags)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(ContextCompat.getColor(context, R.color.brand_green))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_tile_add, context.getString(R.string.add_task), add)
        if (next == null) {
            builder.setContentTitle(context.getString(R.string.app_name))
                .setContentText("다가오는 마감 없음 · 눌러서 과제 추가")
                .setContentIntent(add)
        } else {
            val due = requireNotNull(next.dueAt)
            val detail = (listOf(DeadlineRules.whenLabel(due, now, zone)) + next.conditions).joinToString(" · ")
            val open = PendingIntent.getActivity(context, REQUEST_OPEN, TaskLinks.intent(context, next.id), flags)
            builder.setContentTitle("${DeadlineRules.dDay(due, now, zone)} · ${next.title}")
                .setContentText(detail)
                .setContentIntent(open)
        }
        notifications.notify(NOTIFICATION_ID, builder.build())
    }

    private fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    companion object {
        const val CHANNEL = "quick_add"
        private const val KEY_ENABLED = "pinned"
        private const val NOTIFICATION_ID = 2
        private const val REQUEST_ADD = 1
        private const val REQUEST_OPEN = 2

        /** 잠금화면 위에서 새 과제 입력창을 여는 인텐트. */
        fun intent(context: Context): Intent =
            Intent(context, QuickAddActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}
