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
import androidx.glance.action.actionStartActivity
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
import com.example.todooffline.MainActivity
import com.example.todooffline.data.Task
import com.example.todooffline.data.TaskDatabase
import com.example.todooffline.ui.localDayStart
import kotlinx.coroutines.flow.first

val taskIdParam = ActionParameters.Key<Int>("task_id")

private data class WidgetPalette(
    val bg: ColorProvider,
    val header: ColorProvider,
    val text: ColorProvider,
    val overdue: ColorProvider,
    val muted: ColorProvider
)

private fun widgetPalette(context: Context): WidgetPalette {
    val mode = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        .getString("theme_mode", "system") ?: "system"
    val nightMask = android.content.res.Configuration.UI_MODE_NIGHT_MASK
    val systemDark =
        (context.resources.configuration.uiMode and nightMask) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    val darkTheme = when (mode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    return if (darkTheme) {
        WidgetPalette(
            bg = ColorProvider(Color(0xFF0B2B26)),
            header = ColorProvider(Color(0xFF8EB69B)),
            text = ColorProvider(Color(0xFFDAF1DE)),
            overdue = ColorProvider(Color(0xFFFF8A80)),
            muted = ColorProvider(Color(0xFF8EB69B))
        )
    } else {
        WidgetPalette(
            bg = ColorProvider(Color(0xFFDAF1DE)),
            header = ColorProvider(Color(0xFF163832)),
            text = ColorProvider(Color(0xFF0B2B26)),
            overdue = ColorProvider(Color(0xFFD9605A)),
            muted = ColorProvider(Color(0xFF5A6B63))
        )
    }
}

class TodoWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = TaskDatabase.getInstance(context)
        val dao = db.taskDao()
        val todayStart = localDayStart()
        val all = dao.getAll().first()
        val active = all.filter { !it.isDone && it.dueDate != null && it.dueDate!! <= todayStart }
        val overdueCount = active.count { it.dueDate!! < todayStart }
        val todayCount = active.count { it.dueDate!! == todayStart }
        val tasks = active.sortedBy { it.dueDate }.take(6)
        val subtasksByTask = db.subtaskDao().getAll().first().groupBy { it.taskId }
        val palette = widgetPalette(context)

        provideContent {
            WidgetContent(
                tasks = tasks,
                overdueCount = overdueCount,
                todayCount = todayCount,
                subtasksByTask = subtasksByTask,
                palette = palette
            )
        }
    }
}

@Composable
private fun WidgetContent(
    tasks: List<Task>,
    overdueCount: Int,
    todayCount: Int,
    subtasksByTask: Map<Int, List<com.example.todooffline.data.Subtask>>,
    palette: WidgetPalette
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.bg)
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        val headerText = when {
            tasks.isEmpty() -> "Tidak ada tugas hari ini"
            overdueCount > 0 && todayCount > 0 ->
                "Terlambat ($overdueCount) · Hari Ini ($todayCount)"
            overdueCount > 0 -> "Terlambat ($overdueCount)"
            else -> "Hari Ini ($todayCount)"
        }
        Text(
            text = headerText,
            style = TextStyle(
                color = palette.header,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>())
        )
        tasks.forEach { task ->
            val isOverdue = task.dueDate != null && task.dueDate!! < localDayStart()
            val subs = subtasksByTask[task.id].orEmpty()
            val subLabel = if (subs.isNotEmpty()) {
                " (${subs.count { it.isDone }}/${subs.size})"
            } else {
                ""
            }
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
                    text = task.title + subLabel,
                    style = TextStyle(
                        color = if (isOverdue) palette.overdue else palette.text,
                        fontSize = 13.sp
                    ),
                    modifier = GlanceModifier.padding(start = 6.dp)
                )
            }
        }
        if (tasks.isEmpty()) {
            Text(
                text = "Centang tugas di aplikasi untuk mulai",
                style = TextStyle(
                    color = palette.muted,
                    fontSize = 12.sp
                ),
                modifier = GlanceModifier.padding(top = 6.dp)
            )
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
