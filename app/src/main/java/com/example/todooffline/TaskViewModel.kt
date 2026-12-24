package com.example.todooffline

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Task
import com.example.todooffline.data.TaskDatabase
import com.example.todooffline.notification.ReminderScheduler
import com.example.todooffline.ui.localDayStart
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = TaskDatabase.getInstance(application).taskDao()
    private val scheduler = ReminderScheduler(application)
    private val prefs = application.getSharedPreferences("streak", Application.MODE_PRIVATE)
    private val settingsPrefs =
        application.getSharedPreferences("settings", Application.MODE_PRIVATE)

    val tasks = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _streak = MutableStateFlow(prefs.getInt("currentStreak", 0))
    val streak = _streak.asStateFlow()

    private val _darkMode = MutableStateFlow(settingsPrefs.getBoolean("dark_mode", false))
    val darkMode = _darkMode.asStateFlow()

    fun setDarkMode(enabled: Boolean) {
        settingsPrefs.edit().putBoolean("dark_mode", enabled).apply()
        _darkMode.value = enabled
    }

    fun addTask(
        title: String,
        difficulty: Difficulty,
        dueDate: Long?,
        reminderTime: Long?,
        recurrence: Recurrence = Recurrence.NONE
    ) {
        viewModelScope.launch {
            val id = dao.insert(
                Task(
                    title = title,
                    difficulty = difficulty,
                    dueDate = dueDate,
                    reminderTime = reminderTime,
                    recurrence = recurrence
                )
            )
            if (reminderTime != null && reminderTime > System.currentTimeMillis()) {
                val exact = scheduler.schedule(id.toInt(), title, reminderTime)
                _events.emit(
                    if (exact) "Tugas disimpan. Pengingat: ${formatTime(reminderTime)}"
                    else "Tugas disimpan. Pengingat (approx): ${formatTime(reminderTime)}"
                )
            } else {
                _events.emit("Tugas disimpan")
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            scheduler.cancel(task.id)
            dao.update(task)
            val time = task.reminderTime
            if (time != null && time > System.currentTimeMillis() && !task.isDone) {
                scheduler.schedule(task.id, task.title, time)
                _events.emit("Tugas diperbarui. Pengingat: ${formatTime(time)}")
            } else {
                _events.emit("Tugas diperbarui")
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            scheduler.cancel(task.id)
            dao.delete(task)
            _events.emit("Tugas dihapus")
        }
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch {
            val updated = task.copy(isDone = !task.isDone)
            dao.update(updated)
            if (updated.isDone) {
                scheduler.cancel(updated.id)
                updateStreakOnCompletion()
                _events.emit(
                    if (updated.recurrence != Recurrence.NONE) {
                        "Tugas selesai. Akan muncul lagi ${updated.recurrence.label.lowercase()}"
                    } else {
                        "Tugas ditandai selesai"
                    }
                )
            } else {
                val time = updated.reminderTime
                if (time != null && time > System.currentTimeMillis()) {
                    scheduler.schedule(updated.id, updated.title, time)
                }
                _events.emit("Tugas dibuka kembali")
            }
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
                reminderTime = nextReminder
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

    private suspend fun updateStreakOnCompletion() {
        val todayStart = localDayStart()
        val all = dao.getAllOnce()
        val relevant = all.filter { it.dueDate != null && it.dueDate!! <= todayStart }
        if (relevant.isEmpty()) return
        if (relevant.any { !it.isDone }) return

        val lastCompleted = prefs.getLong("lastCompletedDay", 0L)
        if (lastCompleted == todayStart) return

        val yesterday = localDayStart(todayStart - 1)
        val current = prefs.getInt("currentStreak", 0)
        val newStreak = if (lastCompleted == yesterday) current + 1 else 1
        prefs.edit()
            .putInt("currentStreak", newStreak)
            .putLong("lastCompletedDay", todayStart)
            .apply()
        _streak.value = newStreak
    }

    private fun refreshStreak(todayStart: Long) {
        val lastCompleted = prefs.getLong("lastCompletedDay", 0L)
        if (lastCompleted == 0L) return
        val yesterday = localDayStart(todayStart - 1)
        if (lastCompleted < yesterday) {
            prefs.edit().putInt("currentStreak", 0).apply()
            _streak.value = 0
        }
    }

    fun testAlarm() {
        viewModelScope.launch {
            val exact = scheduler.scheduleTest(10_000)
            _events.emit(
                if (exact) "Alarm uji berbunyi dalam 10 detik"
                else "Alarm uji (approx) dalam 10 detik — izin alarm presisi belum aktif"
            )
        }
    }

    private fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM, HH:mm", Locale("id"))
        return sdf.format(Date(millis))
    }
}
