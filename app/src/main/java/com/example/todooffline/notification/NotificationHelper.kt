package com.example.todooffline.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.todooffline.MainActivity
import java.util.Calendar

object NotificationHelper {

    private const val CHANNEL_ID = "task_reminder_channel"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Tugas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi pengingat untuk tugas"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun showNotification(context: Context, id: Int, title: String) {
        createChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_COMPLETE
                putExtra("TASK_ID", id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snooze15 = snoozeIntent(context, id, 500_000, 15 * 60 * 1000L, title)
        val snooze60 = snoozeIntent(context, id, 500_001, 60 * 60 * 1000L, title)
        val snoozeTomorrow = snoozeIntent(
            context, id, 500_002,
            millisUntilTomorrowMorning(), title
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.example.todooffline.R.drawable.ic_notification)
            .setContentTitle("Pengingat Tugas")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .addAction(
                com.example.todooffline.R.drawable.ic_notification,
                "Tandai selesai",
                completeIntent
            )
            .addAction(
                com.example.todooffline.R.drawable.ic_notification,
                "Tunda 15 mnt",
                snooze15
            )
            .addAction(
                com.example.todooffline.R.drawable.ic_notification,
                "Tunda 1 jam",
                snooze60
            )
            .addAction(
                com.example.todooffline.R.drawable.ic_notification,
                "Besok pagi",
                snoozeTomorrow
            )
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(id, notification)
    }

    private fun snoozeIntent(
        context: Context,
        taskId: Int,
        requestCode: Int,
        delayMs: Long,
        title: String
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_SNOOZE
                putExtra("TASK_ID", taskId)
                putExtra("TASK_TITLE", title)
                putExtra("SNOOZE_AT", System.currentTimeMillis() + delayMs)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun millisUntilTomorrowMorning(hour: Int = 9, minute: Int = 0): Long {
        val target = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return target - System.currentTimeMillis()
    }
}
