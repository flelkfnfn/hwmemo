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

/** 마감이 얼마나 급한지. 화면에서 색을 고를 때 쓴다. */
enum class Urgency { OVERDUE, TODAY, SOON, LATER, UNDATED, DONE }

data class Reminder(val minutesBefore: Int, val at: Long, val isPast: Boolean)

data class TaskReminder(val task: Task, val reminder: Reminder)

object DeadlineRules {
    const val DAY_MINUTES = 1440

    /** 마감 시각 정각 알림. */
    const val DUE_MINUTES = 0

    /** 항상 울리는 기본 알림. 저장하지 않는다. */
    val FIXED_REMINDERS = setOf(DAY_MINUTES, DUE_MINUTES)

    /** 남은 알림이 없을 때 자동으로 더하는 후보. 앞쪽부터 아직 울릴 수 있는 것을 고른다. */
    private val FALLBACK_REMINDERS = listOf(180, 60, 30, 10)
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

    fun urgency(task: Task, now: Long, zone: ZoneId): Urgency {
        val due = task.dueAt
        return when {
            task.isDone -> Urgency.DONE
            due == null -> Urgency.UNDATED
            due < now -> Urgency.OVERDUE
            else -> when (ChronoUnit.DAYS.between(date(now, zone), date(due, zone))) {
                0L -> Urgency.TODAY
                1L, 2L, 3L -> Urgency.SOON
                else -> Urgency.LATER
            }
        }
    }

    fun remaining(dueAt: Long?, now: Long): String? =
        dueAt?.takeIf { it >= now }?.let { duration((it - now) / MINUTE_MILLIS) }

    fun offsets(extra: List<Int>): List<Int> =
        (extra.asSequence().filter { it > 0 } + FIXED_REMINDERS).distinct().sortedDescending().toList()

    /**
     * 마감 전에 울릴 알림(정각 제외)이 하나도 남지 않았으면 자동으로 더할 알림(분)을 돌려준다.
     * 예: 오늘 23:59 마감을 오후에 기록하면 "하루 전"은 이미 지났으므로 3시간 전 알림을 더한다.
     */
    fun fallbackReminder(dueAt: Long?, extra: List<Int>, now: Long): Int? {
        if (dueAt == null || dueAt <= now) return null
        val hasFuture = offsets(extra).any { it > DUE_MINUTES && dueAt - it * MINUTE_MILLIS > now }
        if (hasFuture) return null
        return FALLBACK_REMINDERS.firstOrNull { dueAt - it * MINUTE_MILLIS > now }
    }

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

    /** "오늘 23:59", "내일 18:00", "12월 3일 (목) 09:00" 처럼 가까운 날은 말로 쓴다. */
    fun whenLabel(at: Long?, now: Long, zone: ZoneId): String {
        if (at == null) return "기한 미정"
        val day = date(at, zone)
        val today = date(now, zone)
        val word = when (ChronoUnit.DAYS.between(today, day)) {
            0L -> "오늘"
            1L -> "내일"
            -1L -> "어제"
            else -> dateFormat.format(day)
        }
        return "$word ${clockLabel(at, zone)}"
    }

    fun deadlineLabel(at: Long?, zone: ZoneId): String =
        if (at == null) "기한 미정" else deadlineFormat.format(Instant.ofEpochMilli(at).atZone(zone))

    fun reminderLabel(minutes: Int): String = when {
        minutes == DUE_MINUTES -> "정각"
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
