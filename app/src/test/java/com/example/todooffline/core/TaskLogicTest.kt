package com.example.todooffline.core

import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Subtask
import com.example.todooffline.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TaskLogicTest {

    private fun day(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `localDayStart strips time`() {
        val now = System.currentTimeMillis()
        val start = TaskLogic.localDayStart(now)
        val cal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
        assertTrue(start <= now)
    }

    @Test
    fun `advanceDueDate daily moves to next day when overdue`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val yesterday = day(2026, Calendar.DECEMBER, 23)
        val next = TaskLogic.advanceDueDate(yesterday, Recurrence.DAILY, today)
        assertEquals(today, next)
    }

    @Test
    fun `advanceDueDate daily keeps future date`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val tomorrow = day(2026, Calendar.DECEMBER, 25)
        val next = TaskLogic.advanceDueDate(tomorrow, Recurrence.DAILY, today)
        assertEquals(tomorrow, next)
    }

    @Test
    fun `advanceDueDate weekly jumps by weeks past today`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val twoWeeksAgo = day(2026, Calendar.DECEMBER, 10)
        val next = TaskLogic.advanceDueDate(twoWeeksAgo, Recurrence.WEEKLY, today)
        assertTrue(next >= today)
        val diffDays = (next - twoWeeksAgo) / (24L * 60 * 60 * 1000)
        assertEquals(0L, diffDays % 7)
    }

    @Test
    fun `parseTags splits trims and dedupes`() {
        assertEquals(listOf("kerja", "pribadi"), TaskLogic.parseTags(" kerja , pribadi ,kerja"))
        assertEquals(emptyList<String>(), TaskLogic.parseTags("  ,  ,"))
        assertEquals(emptyList<String>(), TaskLogic.parseTags(""))
    }

    @Test
    fun `matchesQuery checks title and notes case-insensitive`() {
        val task = Task(id = 1, title = "Beli Susu", notes = "Organik saja")
        assertTrue(TaskLogic.matchesQuery(task, "susu"))
        assertTrue(TaskLogic.matchesQuery(task, "ORGANIK"))
        assertFalse(TaskLogic.matchesQuery(task, "sabun"))
        assertTrue(TaskLogic.matchesQuery(task, "  "))
    }

    @Test
    fun `nextStreak null when not all due today done`() {
        assertNull(
            TaskLogic.nextStreak(
                hasDueToday = true,
                allDueTodayDone = false,
                lastCompletedDay = 0L,
                todayStart = day(2026, Calendar.DECEMBER, 24),
                currentStreak = 3
            )
        )
    }

    @Test
    fun `nextStreak null when nothing due today`() {
        assertNull(
            TaskLogic.nextStreak(
                hasDueToday = false,
                allDueTodayDone = true,
                lastCompletedDay = 0L,
                todayStart = day(2026, Calendar.DECEMBER, 24),
                currentStreak = 3
            )
        )
    }

    @Test
    fun `nextStreak continues from yesterday`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val yesterday = TaskLogic.localDayStart(today - 1)
        assertEquals(
            4,
            TaskLogic.nextStreak(
                hasDueToday = true,
                allDueTodayDone = true,
                lastCompletedDay = yesterday,
                todayStart = today,
                currentStreak = 3
            )
        )
    }

    @Test
    fun `nextStreak starts at 1 after gap`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val weekAgo = TaskLogic.localDayStart(today - 7 * 24 * 60 * 60 * 1000L)
        assertEquals(
            1,
            TaskLogic.nextStreak(
                hasDueToday = true,
                allDueTodayDone = true,
                lastCompletedDay = weekAgo,
                todayStart = today,
                currentStreak = 5
            )
        )
    }

    @Test
    fun `nextStreak null if already counted today`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        assertNull(
            TaskLogic.nextStreak(
                hasDueToday = true,
                allDueTodayDone = true,
                lastCompletedDay = today,
                todayStart = today,
                currentStreak = 3
            )
        )
    }

    @Test
    fun `shouldResetStreak true when last completion before yesterday`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val threeDaysAgo = TaskLogic.localDayStart(today - 3 * 24 * 60 * 60 * 1000L)
        assertTrue(TaskLogic.shouldResetStreak(threeDaysAgo, today))
    }

    @Test
    fun `shouldResetStreak false for yesterday or today`() {
        val today = day(2026, Calendar.DECEMBER, 24)
        val yesterday = TaskLogic.localDayStart(today - 1)
        assertFalse(TaskLogic.shouldResetStreak(yesterday, today))
        assertFalse(TaskLogic.shouldResetStreak(today, today))
        assertFalse(TaskLogic.shouldResetStreak(0L, today))
    }
}
