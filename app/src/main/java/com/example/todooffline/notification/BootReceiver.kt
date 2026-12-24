package com.example.todooffline.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.todooffline.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TaskDatabase.getInstance(context).taskDao()
                val tasks = dao.getUpcomingReminders(System.currentTimeMillis())
                val scheduler = ReminderScheduler(context)
                tasks.forEach { task ->
                    task.reminderTime?.let { time ->
                        scheduler.schedule(task.id, task.title, time)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
