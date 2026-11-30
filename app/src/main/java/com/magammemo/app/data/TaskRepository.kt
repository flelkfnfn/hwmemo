package com.magammemo.app.data

import com.magammemo.app.alarm.AlarmScheduler
import com.magammemo.app.domain.DeadlineRules
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class TaskRepository(
    private val dao: TaskDao,
    private val alarms: AlarmScheduler,
    private val onTasksChanged: () -> Unit,
) {
    private val writes = Mutex()
    val tasks = dao.observeAll()

    suspend fun readAll(): List<Task> = dao.readAll()

    suspend fun find(id: Long): Task? = dao.find(id)

    suspend fun save(
        id: Long?,
        title: String,
        dueAt: Long?,
        conditions: List<String>,
        extraReminders: List<Int>,
    ): Boolean = mutate {
        val normalizedTitle = title.trim()
        require(normalizedTitle.isNotEmpty() && normalizedTitle.length <= 100)
        val previous = if (id != null) dao.find(id) ?: return@mutate false else null
        val next = (previous ?: Task(title = normalizedTitle, createdAt = System.currentTimeMillis())).copy(
            title = normalizedTitle,
            dueAt = dueAt,
            conditions = conditions.map(String::trim).filter(String::isNotEmpty).distinct(),
            extraReminders = DeadlineRules.offsets(
                extraReminders + listOfNotNull(
                    DeadlineRules.fallbackReminder(dueAt, extraReminders, System.currentTimeMillis()),
                ),
            ).filterNot { it in DeadlineRules.FIXED_REMINDERS },
        )
        if (previous == null) {
            val newId = dao.insert(next)
            reconcile(null, next.copy(id = newId))
        } else {
            dao.update(next)
            reconcile(previous, next)
        }
        true
    }

    suspend fun setDone(id: Long, isDone: Boolean): TaskChange? = mutate {
        val previous = dao.find(id) ?: return@mutate null
        if (previous.isDone == isDone) return@mutate null
        val next = previous.copy(
            isDone = isDone,
            doneAt = if (isDone) System.currentTimeMillis() else null,
        )
        dao.update(next)
        reconcile(previous, next)
        TaskChange(previous, next)
    }

    suspend fun delete(id: Long): TaskChange? = mutate {
        val previous = dao.find(id) ?: return@mutate null
        dao.delete(id)
        reconcile(previous, null)
        TaskChange(previous, null)
    }

    suspend fun undo(change: TaskChange) = mutate {
        val previous = change.before
        val expected = change.after
        val current = dao.find(previous.id)
        if (expected == null && current == null) {
            dao.insert(previous)
            reconcile(null, previous)
        } else if (expected != null && current != null &&
            current.isDone == expected.isDone && current.doneAt == expected.doneAt
        ) {
            val restored = current.copy(isDone = previous.isDone, doneAt = previous.doneAt)
            dao.update(restored)
            reconcile(current, restored)
        }
    }

    suspend fun reschedule() = writes.withLock {
        val now = System.currentTimeMillis()
        dao.readAll().forEach { alarms.schedule(it, now) }
        onTasksChanged()
    }

    suspend fun withCurrentReminder(
        id: Long,
        minutes: Int,
        scheduledAt: Long,
        deliver: (Task) -> Unit,
    ) = writes.withLock {
        val task = dao.find(id) ?: return@withLock
        val now = System.currentTimeMillis()
        if (task.isDone || task.dueAt == null || now < scheduledAt) return@withLock
        // 마감 전 알림은 마감이 지나면 버리고, 정각 알림은 늦게 깨어나도 1시간까지는 보여준다.
        val latest = if (minutes == DeadlineRules.DUE_MINUTES) task.dueAt + LATE_DUE_MILLIS else task.dueAt - 1
        if (now > latest) return@withLock
        if (DeadlineRules.reminders(task.dueAt, task.extraReminders, now).any {
                it.minutesBefore == minutes && it.at == scheduledAt
            }) {
            deliver(task)
        }
    }

    private suspend fun <T> mutate(block: suspend () -> T): T = writes.withLock {
        // Once a write starts, finish reconciling its alarms even if the screen closes.
        withContext(NonCancellable) { block() }
    }

    private fun reconcile(previous: Task?, next: Task?) {
        previous?.let(alarms::cancel)
        next?.let { alarms.schedule(it, System.currentTimeMillis()) }
        onTasksChanged()
    }
}

private const val LATE_DUE_MILLIS = 60 * 60_000L

data class TaskChange(val before: Task, val after: Task?)
