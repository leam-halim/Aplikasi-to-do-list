package com.example.todooffline.core

import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Subtask
import com.example.todooffline.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupLogicTest {

    private fun sampleTask() = Task(
        id = 42,
        title = "Rencana trip",
        difficulty = Difficulty.HIGH,
        dueDate = 1_700_000_000_000L,
        reminderTime = 1_700_000_600_000L,
        isDone = false,
        recurrence = Recurrence.WEEKLY,
        notes = "Bawa charger",
        completedAt = null,
        tags = "liburan,kerja"
    )

    private fun sampleSubtasks() = listOf(
        Subtask(id = 1, taskId = 42, title = "Booking hotel", isDone = true, position = 0),
        Subtask(id = 2, taskId = 42, title = "Beli tiket", isDone = false, position = 1)
    )

    @Test
    fun `round trip preserves tasks and subtasks`() {
        val json = BackupLogic.toJson(
            BackupLogic.Snapshot(
                tasks = listOf(sampleTask()),
                subtasksByTask = mapOf(42 to sampleSubtasks()),
                streakCurrent = 7,
                streakLastCompletedDay = 1_700_000_000_000L
            )
        )
        val parsed = BackupLogic.fromJson(json)

        assertEquals(1, parsed.tasks.size)
        val t = parsed.tasks.first()
        assertEquals(42, t.id)
        assertEquals("Rencana trip", t.title)
        assertEquals(Difficulty.HIGH, t.difficulty)
        assertEquals(Recurrence.WEEKLY, t.recurrence)
        assertEquals("Bawa charger", t.notes)
        assertEquals("liburan,kerja", t.tags)
        assertEquals(1_700_000_000_000L, t.dueDate)
        assertEquals(1_700_000_600_000L, t.reminderTime)

        val subs = parsed.subtasksByTask[42]!!
        assertEquals(2, subs.size)
        assertEquals("Booking hotel", subs[0].title)
        assertTrue(subs[0].isDone)
        assertEquals("Beli tiket", subs[1].title)
        assertEquals(42, subs[1].taskId)

        assertEquals(7 to 1_700_000_000_000L, parsed.streak)
    }

    @Test
    fun `import version 1 without tags and subtasks`() {
        val v1 = """
            {"app":"TodoOffline","version":1,
             "tasks":[{"id":1,"title":"Lama","difficulty":"MEDIUM",
                       "dueDate":null,"reminderTime":null,"isDone":true,
                       "recurrence":"NONE","notes":"n","completedAt":123}],
             "streak":{"current":2,"lastCompletedDay":111}}
        """.trimIndent()
        val parsed = BackupLogic.fromJson(v1)
        assertEquals(1, parsed.tasks.size)
        assertEquals("", parsed.tasks[0].tags)
        assertTrue(parsed.subtasksByTask.isEmpty())
        assertEquals(2 to 111L, parsed.streak)
    }

    @Test
    fun `missing streak yields null`() {
        val json = """{"app":"TodoOffline","version":2,"tasks":[]}"""
        val parsed = BackupLogic.fromJson(json)
        assertTrue(parsed.tasks.isEmpty())
        assertNull(parsed.streak)
    }

    @Test
    fun `null dates stay null after round trip`() {
        val task = Task(id = 9, title = "Tanpa tanggal")
        val json = BackupLogic.toJson(
            BackupLogic.Snapshot(
                tasks = listOf(task),
                subtasksByTask = emptyMap(),
                streakCurrent = 0,
                streakLastCompletedDay = 0L
            )
        )
        val parsed = BackupLogic.fromJson(json)
        assertNull(parsed.tasks[0].dueDate)
        assertNull(parsed.tasks[0].reminderTime)
        assertNull(parsed.tasks[0].completedAt)
    }
}
