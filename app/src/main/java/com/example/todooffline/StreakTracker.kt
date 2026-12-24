package com.example.todooffline

import android.content.SharedPreferences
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
        if (dueToday.isEmpty()) return prefs.getInt("currentStreak", 0)
        if (dueToday.any { !it.isDone }) return prefs.getInt("currentStreak", 0)

        val lastCompleted = prefs.getLong("lastCompletedDay", 0L)
        if (lastCompleted == todayStart) return prefs.getInt("currentStreak", 0)

        val yesterday = localDayStart(todayStart - 1)
        val current = prefs.getInt("currentStreak", 0)
        val newStreak = if (lastCompleted == yesterday) current + 1 else 1
        prefs.edit()
            .putInt("currentStreak", newStreak)
            .putLong("lastCompletedDay", todayStart)
            .apply()
        return newStreak
    }

    /** Reset streak jika hari kemarin terlewat. Dipanggil saat app dibuka. */
    fun refresh(prefs: SharedPreferences, todayStart: Long): Int {
        val lastCompleted = prefs.getLong("lastCompletedDay", 0L)
        if (lastCompleted == 0L) return prefs.getInt("currentStreak", 0)
        val yesterday = localDayStart(todayStart - 1)
        if (lastCompleted < yesterday) {
            prefs.edit().putInt("currentStreak", 0).apply()
            return 0
        }
        return prefs.getInt("currentStreak", 0)
    }
}
