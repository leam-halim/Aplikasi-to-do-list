package com.example.todooffline.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import androidx.glance.appwidget.updateAll
import com.example.todooffline.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra("TASK_ID", -1)
        if (taskId == -1) return

        when (intent.action) {
            ACTION_COMPLETE -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = TaskDatabase.getInstance(context).taskDao()
                        val task = dao.getAllOnce().find { it.id == taskId }
                        if (task != null && !task.isDone) {
                            dao.update(
                                task.copy(
                                    isDone = true,
                                    completedAt = System.currentTimeMillis()
                                )
                            )
                            ReminderScheduler(context).cancel(taskId)
                            val prefs =
                                context.getSharedPreferences("streak", Context.MODE_PRIVATE)
                            com.example.todooffline.StreakTracker.onTaskCompleted(dao, prefs)
                        }
                        val manager =
                            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        manager.cancel(taskId)
                        refreshWidget(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SNOOZE -> {
                val title = intent.getStringExtra("TASK_TITLE") ?: "Tugas"
                val snoozeAt = intent.getLongExtra(
                    "SNOOZE_AT",
                    System.currentTimeMillis() + SNOOZE_DELAY_MS
                )
                ReminderScheduler(context).schedule(taskId, title, snoozeAt)
                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(taskId)
            }

            else -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = TaskDatabase.getInstance(context).taskDao()
                        val task = dao.getAllOnce().find { it.id == taskId }
                        if (task != null && !task.isDone) {
                            val title = intent.getStringExtra("TASK_TITLE") ?: task.title
                            NotificationHelper.showNotification(context, taskId, title)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun refreshWidget(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                com.example.todooffline.widget.TodoWidget()
                    .updateAll(context.applicationContext)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "com.example.todooffline.ACTION_COMPLETE"
        const val ACTION_SNOOZE = "com.example.todooffline.ACTION_SNOOZE"
        const val SNOOZE_DELAY_MS = 15 * 60 * 1000L
    }
}
