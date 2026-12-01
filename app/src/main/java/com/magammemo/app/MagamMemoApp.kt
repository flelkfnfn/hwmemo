package com.magammemo.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.magammemo.app.alarm.AlarmScheduler
import com.magammemo.app.data.AppDatabase
import com.magammemo.app.data.TaskRepository
import com.magammemo.app.quickadd.QuickAddNotifier
import com.magammemo.app.widget.DeadlineWidget
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MagamMemoApp : Application() {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startupScheduled = AtomicBoolean(false)
    val alarms by lazy { AlarmScheduler(this) }
    val quickAdd by lazy { QuickAddNotifier(this) }
    val repository: TaskRepository by lazy {
        TaskRepository(AppDatabase.create(this).tasks(), alarms) {
            launchBackground { DeadlineWidget().updateAll(this) }
            refreshQuickAdd()
        }
    }

    override fun onCreate() {
        super.onCreate()
        alarms.createChannel()
        quickAdd.createChannel()
        alarms.scheduleMidnightRefresh()
    }

    fun ensureScheduled() {
        if (startupScheduled.compareAndSet(false, true)) {
            launchBackground { repository.reschedule() }
        }
    }

    /** 잠금화면 상시 알림을 최신 과제 목록으로 다시 그린다 (꺼져 있으면 지운다). */
    fun refreshQuickAdd(): Job = launchBackground { quickAdd.update(repository.readAll()) }

    fun launchBackground(block: suspend () -> Unit) = ioScope.launch {
        try {
            block()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("MagamMemo", "Background operation failed", exception)
        }
    }
}

internal val Context.magamApp: MagamMemoApp
    get() = applicationContext as MagamMemoApp

internal fun BroadcastReceiver.runAsync(context: Context, block: suspend MagamMemoApp.() -> Unit) {
    val pendingResult = goAsync()
    val app = context.magamApp
    app.launchBackground {
        try {
            app.block()
        } finally {
            pendingResult.finish()
        }
    }
}
