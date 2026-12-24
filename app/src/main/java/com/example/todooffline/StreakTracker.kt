package com.example.todooffline

import android.content.SharedPreferences
import com.example.todooffline.core.TaskLogic
import com.example.todooffline.data.TaskDao
import com.example.todooffline.ui.localDayStart

/**
 * Logika streak terpusat — dipanggil dari TaskViewModel dan ReminderReceiver
 * (saat tugas diselesaikan lewat notifikasi).
 *
 * Syarat streak: semua tugas yang jatuh tempo HARI INI (dueDate == todayStart)
 * harus selesai. Tugas terlambat tidak memblokir streak.
 */
object StreakTracker {

    /** Dipanggil setelah satu tugas ditandai selesai. Mengembalukkan streak terbaru. */
    suspend fun onTaskCompleted(dao: TaskDao, prefs: SharedPreferences): Int {
        val todayStart = localDayStart()
        val all = dao.getAllOnce()
        val dueToday = all.filter { it.dueDate != null && it.dueDate!! == todayStart }
        val next = TaskLogic.nextStreak(
            hasDueToday = dueToday.isNotEmpty(),
            allDueTodayDone = dueToday.isNotEmpty() && dueToday.all { it.isDone },
            lastCompletedDay = prefs.getLong("lastCompletedDay", 0L),
            todayStart = todayStart,
            currentStreak = prefs.getInt("currentStreak", 0)
        ) ?: return prefs.getInt("currentStreak", 0)

        prefs.edit()
            .putInt("currentStreak", next)
            .putLong("lastCompletedDay", todayStart)
            .apply()
        return next
    }

    /** Reset streak jika hari kemarin terlewat. Dipanggil saat app dibuka. */
    fun refresh(prefs: SharedPreferences, todayStart: Long): Int {
        if (TaskLogic.shouldResetStreak(prefs.getLong("lastCompletedDay", 0L), todayStart)) {
            prefs.edit().putInt("currentStreak", 0).apply()
            return 0
        }
        return prefs.getInt("currentStreak", 0)
    }
}
