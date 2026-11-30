package com.magammemo.app.domain

import com.magammemo.app.data.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class TaskGroups(
    val upcoming: List<Task> = emptyList(),
    val overdue: List<Task> = emptyList(),
    val undated: List<Task> = emptyList(),
    val completed: List<Task> = emptyList(),
)

data class Reminder(val minutesBefore: Int, val at: Long, val isPast: Boolean)

data class TaskReminder(val task: Task, val reminder: Reminder)

object DeadlineRules {
    const val DAY_MINUTES = 1440
    private const val MINUTE_MILLIS = 60_000L
    private val dateFormat = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)
    private val deadlineFormat = DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm", Locale.KOREAN)
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.KOREAN)

    fun group(tasks: List<Task>, now: Long): TaskGroups {
        val (completed, open) = tasks.partition(Task::isDone)
        val (undated, dated) = open.partition { it.dueAt == null }
        val (overdue, upcoming) = dated.partition { requireNotNull(it.dueAt) < now }
        return TaskGroups(
            upcoming = upcoming.sortedWith(compareBy({ it.dueAt }, { it.id })),
            overdue = overdue.sortedWith(compareByDescending<Task> { it.dueAt }.thenByDescending { it.id }),
            undated = undated.sortedWith(compareByDescending<Task> { it.createdAt }.thenByDescending { it.id }),
            completed = completed.sortedWith(compareByDescending<Task> { it.doneAt }.thenByDescending { it.id }),
        )
    }

    fun dDay(dueAt: Long?, now: Long, zone: ZoneId): String {
        if (dueAt == null) return "미정"
        if (dueAt < now) return "지남"
        val days = ChronoUnit.DAYS.between(date(now, zone), date(dueAt, zone))
        return if (days == 0L) "D-DAY" else "D-$days"
    }

    fun remaining(dueAt: Long?, now: Long): String? =
        dueAt?.takeIf { it >= now }?.let { duration((it - now) / MINUTE_MILLIS) }

    fun offsets(extra: List<Int>): List<Int> =
        (extra.asSequence().filter { it > 0 } + DAY_MINUTES).distinct().sortedDescending().toList()

    fun reminders(dueAt: Long?, extra: List<Int>, now: Long): List<Reminder> {
        if (dueAt == null) return emptyList()
        return offsets(extra).map { minutes ->
            val at = dueAt - minutes * MINUTE_MILLIS
            Reminder(minutes, at, at <= now)
        }
    }

    fun upcomingReminders(tasks: List<Task>, now: Long): List<TaskReminder> =
        tasks.asSequence().filterNot(Task::isDone)
            .flatMap { task ->
                reminders(task.dueAt, task.extraReminders, now).asSequence()
                    .filterNot(Reminder::isPast).map { TaskReminder(task, it) }
            }
            .sortedWith(compareBy({ it.reminder.at }, { it.task.id }))
            .toList()

    fun date(at: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

    fun dateLabel(date: LocalDate): String = dateFormat.format(date)

    fun clockLabel(at: Long, zone: ZoneId): String =
        timeFormat.format(Instant.ofEpochMilli(at).atZone(zone))

    fun deadlineLabel(at: Long?, zone: ZoneId): String =
        if (at == null) "기한 미정" else deadlineFormat.format(Instant.ofEpochMilli(at).atZone(zone))

    fun reminderLabel(minutes: Int): String = when {
        minutes % DAY_MINUTES == 0 -> "${minutes / DAY_MINUTES}일 전"
        minutes % 60 == 0 -> "${minutes / 60}시간 전"
        else -> "${minutes}분 전"
    }

    fun reminderTitle(task: Task, minutes: Int): String =
        "${task.title} · 마감 ${reminderLabel(minutes)}"

    fun taskDetails(task: Task, zone: ZoneId): String =
        (listOf(deadlineLabel(task.dueAt, zone)) + task.conditions).joinToString(" · ")

    private fun duration(minutes: Long): String = when {
        minutes >= DAY_MINUTES -> "${minutes / DAY_MINUTES}일 ${minutes % DAY_MINUTES / 60}시간"
        minutes >= 60 -> "${minutes / 60}시간 ${minutes % 60}분"
        else -> "${minutes}분"
    }
}
