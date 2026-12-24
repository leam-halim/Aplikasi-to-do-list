package com.example.todooffline.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.todooffline.MainActivity

class ReminderScheduler(private val context: Context) {

    fun schedule(taskId: Int, title: String, timeMillis: Long): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (!canExact) {
            val pendingIntent = buildPendingIntent(taskId, title)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent
            )
            return false
        }

        val showIntent = PendingIntent.getActivity(
            context,
            taskId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fireIntent = buildPendingIntent(taskId, title)
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(timeMillis, showIntent),
            fireIntent
        )
        return true
    }

    fun scheduleTest(delayMillis: Long): Boolean {
        val time = System.currentTimeMillis() + delayMillis
        return schedule(
            TEST_REQUEST_CODE,
            "Ini alarm uji. Jika muncul, pengingat berfungsi!",
            time
        )
    }

    fun cancel(taskId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun buildPendingIntent(taskId: Int, title: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("TASK_ID", taskId)
            putExtra("TASK_TITLE", title)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TEST_REQUEST_CODE = 999999
    }
}
