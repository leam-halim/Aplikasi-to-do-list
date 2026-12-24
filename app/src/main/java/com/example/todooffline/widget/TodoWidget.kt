package com.example.todooffline.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.todooffline.data.Task
import com.example.todooffline.data.TaskDatabase
import com.example.todooffline.ui.localDayStart
import kotlinx.coroutines.flow.first

val taskIdParam = ActionParameters.Key<Int>("task_id")

class TodoWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = TaskDatabase.getInstance(context).taskDao()
        val todayStart = localDayStart()
        val tasks = dao.getAll()
            .first()
            .filter { !it.isDone && it.dueDate != null && it.dueDate!! <= todayStart }
            .sortedBy { it.dueDate }
            .take(6)

        provideContent {
            WidgetContent(tasks)
        }
    }
}

@Composable
private fun WidgetContent(tasks: List<Task>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF0B2B26))
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Text(
            text = if (tasks.isEmpty()) "Tidak ada tugas hari ini"
            else "Hari Ini (${tasks.size})",
            style = TextStyle(
                color = ColorProvider(Color(0xFF8EB69B)),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        )
        tasks.forEach { task ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clickable(
                        actionRunCallback<ToggleTaskAction>(
                            parameters = actionParametersOf(taskIdParam to task.id)
                        )
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CheckBox(
                    checked = false,
                    onCheckedChange = actionRunCallback<ToggleTaskAction>(
                        parameters = actionParametersOf(taskIdParam to task.id)
                    )
                )
                Text(
                    text = task.title,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFDAF1DE)),
                        fontSize = 13.sp
                    ),
                    modifier = GlanceModifier.padding(start = 6.dp)
                )
            }
        }
    }
}

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        params: ActionParameters
    ) {
        val taskId = params.get(taskIdParam) ?: return
        val dao = TaskDatabase.getInstance(context).taskDao()
        val task = dao.getAllOnce().find { it.id == taskId } ?: return
        dao.update(
            task.copy(
                isDone = true,
                completedAt = System.currentTimeMillis()
            )
        )
        com.example.todooffline.notification.ReminderScheduler(context).cancel(taskId)
        val prefs = context.getSharedPreferences("streak", Context.MODE_PRIVATE)
        com.example.todooffline.StreakTracker.onTaskCompleted(dao, prefs)
        TodoWidget().updateAll(context)
    }
}

class TodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodoWidget()
}
