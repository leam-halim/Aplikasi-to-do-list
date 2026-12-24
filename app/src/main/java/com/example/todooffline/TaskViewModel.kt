package com.example.todooffline

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Subtask
import com.example.todooffline.data.Task
import com.example.todooffline.data.TaskDatabase
import com.example.todooffline.notification.ReminderScheduler
import com.example.todooffline.ui.SubtaskDraft
import com.example.todooffline.ui.localDayStart
import com.example.todooffline.widget.TodoWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AppEvent(
    val text: String,
    val undoTask: Task? = null,
    val long: Boolean = false
)

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = TaskDatabase.getInstance(application).taskDao()
    private val subtaskDao = TaskDatabase.getInstance(application).subtaskDao()
    private val scheduler = ReminderScheduler(application)
    private val prefs = application.getSharedPreferences("streak", Application.MODE_PRIVATE)

    val tasks = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subtasks = subtaskDao.getAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _streak = MutableStateFlow(prefs.getInt("currentStreak", 0))
    val streak = _streak.asStateFlow()

    private fun refreshWidgets() {
        viewModelScope.launch {
            try {
                TodoWidget().updateAll(getApplication())
            } catch (_: Exception) {
            }
        }
    }

    fun addTask(
        title: String,
        difficulty: Difficulty,
        dueDate: Long?,
        reminderTime: Long?,
        recurrence: Recurrence = Recurrence.NONE,
        notes: String = "",
        tags: String = "",
        subtaskDrafts: List<SubtaskDraft> = emptyList()
    ) {
        viewModelScope.launch {
            val id = dao.insert(
                Task(
                    title = title,
                    difficulty = difficulty,
                    dueDate = dueDate,
                    reminderTime = reminderTime,
                    recurrence = recurrence,
                    notes = notes,
                    tags = tags
                )
            ).toInt()
            replaceSubtasks(id, subtaskDrafts, existing = emptyList())
            if (reminderTime != null && reminderTime > System.currentTimeMillis()) {
                val exact = scheduler.schedule(id, title, reminderTime)
                _events.emit(
                    if (exact) AppEvent("Tugas disimpan. Pengingat: ${formatTime(reminderTime)}")
                    else AppEvent("Tugas disimpan. Pengingat (approx): ${formatTime(reminderTime)}")
                )
            } else {
                _events.emit(AppEvent("Tugas disimpan"))
            }
            refreshWidgets()
        }
    }

    fun updateTask(task: Task, subtaskDrafts: List<SubtaskDraft>? = null) {
        viewModelScope.launch {
            scheduler.cancel(task.id)
            dao.update(task)
            subtaskDrafts?.let { drafts ->
                val existing = subtaskDao.getAllOnce().filter { it.taskId == task.id }
                replaceSubtasks(task.id, drafts, existing)
            }
            val time = task.reminderTime
            if (time != null && time > System.currentTimeMillis() && !task.isDone) {
                scheduler.schedule(task.id, task.title, time)
                _events.emit(AppEvent("Tugas diperbarui. Pengingat: ${formatTime(time)}"))
            } else {
                _events.emit(AppEvent("Tugas diperbarui"))
            }
            refreshWidgets()
        }
    }

    private suspend fun replaceSubtasks(
        taskId: Int,
        drafts: List<SubtaskDraft>,
        existing: List<Subtask>
    ) {
        val existingById = existing.associateBy { it.id }
        val keptIds = drafts.filter { it.id != 0 }.map { it.id }.toSet()
        existing.filter { it.id !in keptIds }.forEach { subtaskDao.delete(it) }
        drafts.forEachIndexed { index, draft ->
            if (draft.id != 0 && existingById.containsKey(draft.id)) {
                val old = existingById.getValue(draft.id)
                if (old.title != draft.title || old.isDone != draft.isDone || old.position != index) {
                    subtaskDao.update(
                        old.copy(title = draft.title, isDone = draft.isDone, position = index)
                    )
                }
            } else {
                subtaskDao.insert(
                    Subtask(
                        taskId = taskId,
                        title = draft.title,
                        isDone = draft.isDone,
                        position = index
                    )
                )
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            scheduler.cancel(task.id)
            subtaskDao.deleteForTask(task.id)
            dao.delete(task)
            _events.emit(AppEvent("Tugas dihapus", undoTask = task))
            refreshWidgets()
        }
    }

    fun restoreTask(task: Task) {
        viewModelScope.launch {
            try {
                val restoredId = try {
                    dao.insert(task)
                    task.id
                } catch (e: Exception) {
                    dao.insert(task.copy(id = 0)).toInt()
                }
                val time = task.reminderTime
                if (time != null && time > System.currentTimeMillis() && !task.isDone) {
                    scheduler.schedule(restoredId, task.title, time)
                }
                _events.emit(AppEvent("Tugas dipulihkan"))
                refreshWidgets()
            } catch (e: Exception) {
                _events.emit(AppEvent("Tidak bisa memulihkan tugas"))
            }
        }
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            val updated = task.copy(
                isDone = !task.isDone,
                completedAt = if (!task.isDone) System.currentTimeMillis() else null
            )
            dao.update(updated)
            if (updated.isDone) {
                scheduler.cancel(updated.id)
                val newStreak = StreakTracker.onTaskCompleted(dao, prefs)
                _streak.value = newStreak
                val partOfToday =
                    updated.dueDate != null && updated.dueDate!! <= localDayStart()
                val dayComplete = partOfToday && isAllDueTodayDone()
                _events.emit(
                    when {
                        dayComplete -> AppEvent(
                            text = streakCelebrationText(),
                            long = true
                        )

                        updated.recurrence != Recurrence.NONE -> AppEvent(
                            "Tugas selesai. Akan muncul lagi ${updated.recurrence.label.lowercase()}"
                        )

                        else -> AppEvent("Tugas ditandai selesai")
                    }
                )
            } else {
                val time = updated.reminderTime
                if (time != null && time > System.currentTimeMillis()) {
                    scheduler.schedule(updated.id, updated.title, time)
                }
                _events.emit(AppEvent("Tugas dibuka kembali"))
            }
            refreshWidgets()
        }
    }

    fun toggleSubtask(subtask: Subtask) {
        viewModelScope.launch {
            subtaskDao.update(subtask.copy(isDone = !subtask.isDone))
            refreshWidgets()
        }
    }

    /** Reset recurring tasks whose dueDate has passed; reset streak if a day was missed. */
    fun onAppOpen() {
        viewModelScope.launch {
            val todayStart = localDayStart()
            rolloverRecurring(todayStart)
            refreshStreak(todayStart)
        }
    }

    private suspend fun rolloverRecurring(todayStart: Long) {
        val all = dao.getAllOnce()
        all.filter {
            it.recurrence != Recurrence.NONE &&
                it.dueDate != null &&
                it.dueDate!! < todayStart
        }.forEach { task ->
            val nextDue = advanceDueDate(task.dueDate!!, task.recurrence, todayStart)
            val delta = nextDue - task.dueDate!!
            val nextReminder = task.reminderTime?.let { it + delta }
            scheduler.cancel(task.id)
            val reset = task.copy(
                isDone = false,
                dueDate = nextDue,
                reminderTime = nextReminder,
                completedAt = null
            )
            dao.update(reset)
            val time = reset.reminderTime
            if (time != null && time > System.currentTimeMillis()) {
                scheduler.schedule(reset.id, reset.title, time)
            }
        }
    }

    private fun advanceDueDate(current: Long, recurrence: Recurrence, todayStart: Long): Long {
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

    private suspend fun isAllDueTodayDone(): Boolean {
        val todayStart = localDayStart()
        val all = dao.getAllOnce()
        val dueToday = all.filter { it.dueDate != null && it.dueDate!! == todayStart }
        return dueToday.isNotEmpty() && dueToday.all { it.isDone }
    }

    private fun streakCelebrationText(): String {
        val s = _streak.value
        return if (s > 0) {
            "Semua tugas hari ini selesai! Streak: $s hari"
        } else {
            "Semua tugas hari ini selesai!"
        }
    }

    private fun refreshStreak(todayStart: Long) {
        _streak.value = StreakTracker.refresh(prefs, todayStart)
    }

    fun testAlarm() {
        viewModelScope.launch {
            val exact = scheduler.scheduleTest(10_000)
            _events.emit(
                if (exact) AppEvent("Alarm uji berbunyi dalam 10 detik")
                else AppEvent("Alarm uji (approx) dalam 10 detik — izin alarm presisi belum aktif")
            )
        }
    }

    fun clearArchive() {
        viewModelScope.launch {
            val count = dao.deleteAllDone()
            _events.emit(AppEvent("Arsip dikosongkan ($count tugas)"))
            refreshWidgets()
        }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val tasks = dao.getAllOnce()
                val allSubtasks = subtaskDao.getAllOnce().groupBy { it.taskId }
                val root = JSONObject()
                root.put("app", "TodoOffline")
                root.put("version", 2)
                root.put("exportedAt", System.currentTimeMillis())
                val arr = JSONArray()
                tasks.forEach { t ->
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
                                    (allSubtasks[t.id] ?: emptyList())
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
                        put("current", prefs.getInt("currentStreak", 0))
                        put("lastCompletedDay", prefs.getLong("lastCompletedDay", 0L))
                    }
                )
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(root.toString().toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Tidak bisa menulis file")
                _events.emit(AppEvent("Data berhasil diekspor (${tasks.size} tugas)"))
            } catch (e: Exception) {
                _events.emit(AppEvent("Gagal mengekspor data"))
            }
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = getApplication<Application>().contentResolver
                    .openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: throw IllegalStateException("Tidak bisa membaca file")
                val count = applyImportJson(json)
                rootStreak(json)?.let { streakObj ->
                    prefs.edit()
                        .putInt("currentStreak", streakObj.first)
                        .putLong("lastCompletedDay", streakObj.second)
                        .apply()
                    _streak.value = streakObj.first
                }
                onAppOpen()
                _events.emit(AppEvent("Berhasil impor $count tugas"))
                refreshWidgets()
            } catch (e: Exception) {
                _events.emit(AppEvent("Gagal mengimpor file — format tidak dikenali"))
            }
        }
    }

    private suspend fun applyImportJson(json: String): Int {
        val root = JSONObject(json)
        val arr = root.getJSONArray("tasks")
        dao.getAllOnce().forEach { scheduler.cancel(it.id) }
        subtaskDao.deleteAll()
        dao.deleteAll()
        var count = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val task = Task(
                id = o.getInt("id"),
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
            val newId = dao.insert(task).toInt()
            if (o.has("subtasks")) {
                val subArr = o.getJSONArray("subtasks")
                val drafts = mutableListOf<SubtaskDraft>()
                for (j in 0 until subArr.length()) {
                    val s = subArr.getJSONObject(j)
                    drafts.add(
                        SubtaskDraft(
                            title = s.getString("title"),
                            isDone = s.optBoolean("isDone", false),
                            position = s.optInt("position", j)
                        )
                    )
                }
                replaceSubtasks(newId, drafts, existing = emptyList())
            }
            val time = task.reminderTime
            if (!task.isDone && time != null && time > System.currentTimeMillis()) {
                scheduler.schedule(newId, task.title, time)
            }
            count++
        }
        return count
    }

    private fun rootStreak(json: String): Pair<Int, Long>? {
        return try {
            val obj = JSONObject(json).getJSONObject("streak")
            obj.getInt("current") to obj.getLong("lastCompletedDay")
        } catch (e: Exception) {
            null
        }
    }

    private fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM, HH:mm", Locale("id"))
        return sdf.format(Date(millis))
    }
}
