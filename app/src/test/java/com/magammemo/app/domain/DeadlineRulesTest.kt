package com.magammemo.app.domain

import com.magammemo.app.data.Task
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeadlineRulesTest {
    private val now = time("2026-11-29T10:00:00+09:00")
    private val zone = ZonedDateTime.parse("2026-11-29T10:00:00+09:00[Asia/Seoul]").zone

    @Test
    fun groupsAndSortsTasksByTheirRelevantDate() {
        val tasks = listOf(
            task(1, "2026-11-29T23:59:00+09:00"),
            task(2, null),
            task(3, "2026-11-29T11:00:00+09:00"),
            task(4, "2026-11-28T23:59:00+09:00"),
            task(5, "2026-11-29T09:59:00+09:00"),
            task(6, "2026-11-29T23:59:00+09:00", "2026-11-29T08:00:00+09:00"),
            task(7, null, "2026-11-29T09:00:00+09:00"),
            task(8, "2026-11-29T10:00:00+09:00"),
        )

        val groups = DeadlineRules.group(tasks, now)

        assertEquals(listOf(8L, 3L, 1L), groups.upcoming.map { it.id })
        assertEquals(listOf(5L, 4L), groups.overdue.map { it.id })
        assertEquals(listOf(2L), groups.undated.map { it.id })
        assertEquals(listOf(7L, 6L), groups.completed.map { it.id })
    }

    @Test
    fun dDayUsesCalendarDaysAndMarksPastDueTimes() {
        assertEquals("미정", DeadlineRules.dDay(null, now, zone))
        assertEquals("지남", DeadlineRules.dDay(now - 1, now, zone))
        assertEquals("D-DAY", DeadlineRules.dDay(time("2026-11-29T23:59:00+09:00"), now, zone))
        val lateToday = time("2026-11-29T23:59:00+09:00")
        val earlyTomorrow = time("2026-11-30T00:01:00+09:00")
        assertEquals("D-1", DeadlineRules.dDay(earlyTomorrow, lateToday, zone))
    }

    @Test
    fun remainingTimeShowsTheTwoLargestRelevantUnits() {
        assertNull(DeadlineRules.remaining(null, now))
        assertNull(DeadlineRules.remaining(now - 1, now))
        assertEquals("0분", DeadlineRules.remaining(now, now))
        assertEquals("42분", DeadlineRules.remaining(now + 42 * 60_000, now))
        assertEquals("2시간 5분", DeadlineRules.remaining(now + 125 * 60_000, now))
        assertEquals("1일 2시간", DeadlineRules.remaining(now + 1_585 * 60_000, now))
    }

    @Test
    fun remindersAlwaysIncludeOneDayAndDeduplicateOffsets() {
        val reminders = DeadlineRules.reminders(
            time("2026-11-29T11:00:00+09:00"),
            listOf(30, 180, 30, 60, 1440, -1, 0),
            now,
        )

        assertEquals(listOf(1440, 180, 60, 30), reminders.map { it.minutesBefore })
        assertEquals(listOf(true, true, true, false), reminders.map { it.isPast })
        assertEquals(time("2026-11-29T10:30:00+09:00"), reminders.last().at)
        assertEquals(emptyList<Reminder>(), DeadlineRules.reminders(null, listOf(30), now))
    }

    @Test
    fun upcomingRemindersExcludeCompletedUndatedAndElapsedReminders() {
        val tasks = listOf(
            task(1, "2026-11-29T12:00:00+09:00").copy(extraReminders = listOf(30)),
            task(2, null).copy(extraReminders = listOf(30)),
            task(3, "2026-11-29T12:00:00+09:00", "2026-11-29T09:00:00+09:00")
                .copy(extraReminders = listOf(30)),
            task(4, "2026-11-29T11:00:00+09:00").copy(extraReminders = listOf(30)),
        )
        val alerts = DeadlineRules.upcomingReminders(tasks, now)

        assertEquals(listOf(4L, 1L), alerts.map { it.task.id })
        assertEquals(listOf(30, 30), alerts.map { it.reminder.minutesBefore })
    }

    private fun task(id: Long, dueAt: String?, doneAt: String? = null) = Task(
        id = id,
        title = "과제",
        dueAt = dueAt?.let(::time),
        isDone = doneAt != null,
        doneAt = doneAt?.let(::time),
        createdAt = now,
    )

    private fun time(value: String) = ZonedDateTime.parse(value).toInstant().toEpochMilli()
}
