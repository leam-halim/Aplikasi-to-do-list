package com.example.todooffline.core

import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Subtask
import com.example.todooffline.data.Task
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object TaskLogic {

    fun localDayStart(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun advanceDueDate(current: Long, recurrence: Recurrence, todayStart: Long): Long {
        val step =
            if (recurrence == Recurrence.WEEKLY) Calendar.WEEK_OF_YEAR else Calendar.DAY_OF_MONTH
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        var next = current
        while (next < todayStart) {
            cal.add(step, 1)
            next = cal.timeInMillis
        }
        return localDayStart(next)
    }

    fun parseTags(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun joinTags(tags: List<String>): String = tags.joinToString(",")

    fun matchesQuery(task: Task, query: String): Boolean {
        if (query.isBlank()) return true
        return task.title.contains(query, ignoreCase = true) ||
            task.notes.contains(query, ignoreCase = true)
    }

    /**
     * Hitung streak baru setelah satu tugas selesai.
     * @return null jika streak tidak berubah.
     */
    fun nextStreak(
        hasDueToday: Boolean,
        allDueTodayDone: Boolean,
        lastCompletedDay: Long,
        todayStart: Long,
        currentStreak: Int
    ): Int? {
        if (!hasDueToday || !allDueTodayDone) return null
        if (lastCompletedDay == todayStart) return null
        val yesterday = localDayStart(todayStart - 1)
        return if (lastCompletedDay == yesterday) currentStreak + 1 else 1
    }

    /** @return true jika streak harus direset (kemarin terlewat). */
    fun shouldResetStreak(lastCompletedDay: Long, todayStart: Long): Boolean {
        if (lastCompletedDay == 0L) return false
        val yesterday = localDayStart(todayStart - 1)
        return lastCompletedDay < yesterday
    }
}

object BackupLogic {

    data class Snapshot(
        val tasks: List<Task>,
        val subtasksByTask: Map<Int, List<Subtask>>,
        val streakCurrent: Int,
        val streakLastCompletedDay: Long
    )

    data class Parsed(
        val tasks: List<Task>,
        val subtasksByTask: Map<Int, List<Subtask>>,
        val streak: Pair<Int, Long>?
    )

    fun toJson(snapshot: Snapshot): String {
        val root = JSONObject()
        root.put("app", "TodoOffline")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        snapshot.tasks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("difficulty", t.difficulty.name)
                    put("dueDate", t.dueDate ?: JSONObject.NULL)
                    put("reminderTime", t.reminderTime ?: JSONObject.NULL)
                    put("isDone", t.isDone)
                    put("recurrence", t.recurrence.name)
                    put("notes", t.notes)
                    put("completedAt", t.completedAt ?: JSONObject.NULL)
                    put("tags", t.tags)
                    put(
                        "subtasks",
                        JSONArray().apply {
                            (snapshot.subtasksByTask[t.id] ?: emptyList())
                                .sortedBy { it.position }
                                .forEach { s ->
                                    put(
                                        JSONObject().apply {
                                            put("title", s.title)
                                            put("isDone", s.isDone)
                                            put("position", s.position)
                                        }
                                    )
                                }
                        }
                    )
                }
            )
        }
        root.put("tasks", arr)
        root.put(
            "streak",
            JSONObject().apply {
                put("current", snapshot.streakCurrent)
                put("lastCompletedDay", snapshot.streakLastCompletedDay)
            }
        )
        return root.toString()
    }

    fun fromJson(json: String): Parsed {
        val root = JSONObject(json)
        val arr = root.getJSONArray("tasks")
        val tasks = mutableListOf<Task>()
        val subtasksByTask = mutableMapOf<Int, List<Subtask>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getInt("id")
            val task = Task(
                id = id,
                title = o.getString("title"),
                difficulty = runCatching {
                    Difficulty.valueOf(o.getString("difficulty"))
                }.getOrDefault(Difficulty.MEDIUM),
                dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate"),
                reminderTime = if (o.isNull("reminderTime")) null else o.getLong("reminderTime"),
                isDone = o.optBoolean("isDone", false),
                recurrence = runCatching {
                    Recurrence.valueOf(o.getString("recurrence"))
                }.getOrDefault(Recurrence.NONE),
                notes = o.optString("notes", ""),
                completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                tags = o.optString("tags", "")
            )
            tasks.add(task)
            if (o.has("subtasks")) {
                val subArr = o.getJSONArray("subtasks")
                val subs = mutableListOf<Subtask>()
                for (j in 0 until subArr.length()) {
                    val s = subArr.getJSONObject(j)
                    subs.add(
                        Subtask(
                            taskId = id,
                            title = s.getString("title"),
                            isDone = s.optBoolean("isDone", false),
                            position = s.optInt("position", j)
                        )
                    )
                }
                subtasksByTask[id] = subs
            }
        }
        val streak = try {
            val obj = root.getJSONObject("streak")
            obj.getInt("current") to obj.getLong("lastCompletedDay")
        } catch (e: Exception) {
            null
        }
        return Parsed(tasks, subtasksByTask, streak)
    }
}
