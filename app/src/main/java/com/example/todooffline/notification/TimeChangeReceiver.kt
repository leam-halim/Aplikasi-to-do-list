package com.example.todooffline.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.todooffline.data.TaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TimeChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        rescheduleAll(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        suspend fun rescheduleAll(context: Context) {
            val dao = TaskDatabase.getInstance(context).taskDao()
            val scheduler = ReminderScheduler(context)
            val now = System.currentTimeMillis()
            dao.getAllOnce().forEach { task ->
                val time = task.reminderTime
                if (!task.isDone && time != null && time > now) {
                    scheduler.schedule(task.id, task.title, time)
                } else {
                    scheduler.cancel(task.id)
                }
            }
        }
    }
}
