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

        assertEquals(listOf(1440, 180, 60, 30, 0), reminders.map { it.minutesBefore })
        assertEquals(listOf(true, true, true, false, false), reminders.map { it.isPast })
        assertEquals(time("2026-11-29T10:30:00+09:00"), reminders[3].at)
        assertEquals(time("2026-11-29T11:00:00+09:00"), reminders.last().at)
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

        assertEquals(listOf(4L, 4L, 1L, 1L), alerts.map { it.task.id })
        assertEquals(listOf(30, 0, 30, 0), alerts.map { it.reminder.minutesBefore })
    }

    @Test
    fun fallbackReminderFillsInWhenNoReminderBeforeTheDeadlineRemains() {
        val tonight = time("2026-11-29T23:59:00+09:00")
        // 오늘 마감: 하루 전은 이미 지났으므로 3시간 전을 더한다.
        assertEquals(180, DeadlineRules.fallbackReminder(tonight, emptyList(), now))
        // 직접 고른 알림이 아직 남아 있으면 더하지 않는다.
        assertNull(DeadlineRules.fallbackReminder(tonight, listOf(60), now))
        // 마감까지 2시간이면 1시간 전, 15분이면 10분 전.
        assertEquals(60, DeadlineRules.fallbackReminder(now + 120 * 60_000, emptyList(), now))
        assertEquals(10, DeadlineRules.fallbackReminder(now + 15 * 60_000, emptyList(), now))
        // 10분도 안 남았으면 정각 알림만 남는다.
        assertNull(DeadlineRules.fallbackReminder(now + 5 * 60_000, emptyList(), now))
        // 하루 전이 남아 있거나, 기한 미정·지난 마감이면 더하지 않는다.
        assertNull(DeadlineRules.fallbackReminder(time("2026-12-01T10:00:00+09:00"), emptyList(), now))
        assertNull(DeadlineRules.fallbackReminder(null, emptyList(), now))
        assertNull(DeadlineRules.fallbackReminder(now - 1, emptyList(), now))
    }

    @Test
    fun reminderLabelsCoverTheDueTime() {
        assertEquals("정각", DeadlineRules.reminderLabel(0))
        assertEquals("30분 전", DeadlineRules.reminderLabel(30))
        assertEquals("3시간 전", DeadlineRules.reminderLabel(180))
        assertEquals("1일 전", DeadlineRules.reminderLabel(1440))
    }

    @Test
    fun whenLabelUsesWordsForNearbyDays() {
        assertEquals("오늘 23:59", DeadlineRules.whenLabel(time("2026-11-29T23:59:00+09:00"), now, zone))
        assertEquals("내일 18:00", DeadlineRules.whenLabel(time("2026-11-30T18:00:00+09:00"), now, zone))
        assertEquals("어제 09:00", DeadlineRules.whenLabel(time("2026-11-28T09:00:00+09:00"), now, zone))
        assertEquals("12월 2일 (수) 09:00", DeadlineRules.whenLabel(time("2026-12-02T09:00:00+09:00"), now, zone))
        assertEquals("기한 미정", DeadlineRules.whenLabel(null, now, zone))
    }

    @Test
    fun urgencyMatchesTheWebMvpBadgeTones() {
        assertEquals(Urgency.TODAY, DeadlineRules.urgency(task(1, "2026-11-29T23:59:00+09:00"), now, zone))
        assertEquals(Urgency.SOON, DeadlineRules.urgency(task(2, "2026-12-02T23:59:00+09:00"), now, zone))
        assertEquals(Urgency.LATER, DeadlineRules.urgency(task(3, "2026-12-03T00:00:00+09:00"), now, zone))
        assertEquals(Urgency.OVERDUE, DeadlineRules.urgency(task(4, "2026-11-29T09:00:00+09:00"), now, zone))
        assertEquals(Urgency.UNDATED, DeadlineRules.urgency(task(5, null), now, zone))
        assertEquals(Urgency.DONE, DeadlineRules.urgency(task(6, null, "2026-11-29T08:00:00+09:00"), now, zone))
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
