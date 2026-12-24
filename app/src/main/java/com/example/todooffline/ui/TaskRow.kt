package com.example.todooffline.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import com.example.todooffline.data.Subtask
import com.example.todooffline.data.Task
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.GreenDeep
import com.example.todooffline.ui.theme.SoftGreen
import com.example.todooffline.ui.theme.SoftOrange
import com.example.todooffline.ui.theme.SoftRed
import com.example.todooffline.ui.theme.StatusError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun TaskRow(
    task: Task,
    subtasks: List<Subtask> = emptyList(),
    onToggle: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onToggleSubtask: (Subtask) -> Unit = {},
    isOverdue: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggle()
                    false
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    false
                }

                SwipeToDismissBoxValue.Settled -> false
            }
        },
        positionalThreshold = { total -> total * 0.3f }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = { SwipeBackground(dismissState.dismissDirection) },
        modifier = modifier.fillMaxWidth()
    ) {
        TaskRowContent(
            task = task,
            subtasks = subtasks,
            onToggle = onToggle,
            onEdit = onEdit,
            onToggleSubtask = onToggleSubtask,
            isOverdue = isOverdue
        )
    }
}

@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue) {
    val bg = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> GreenAccent
        SwipeToDismissBoxValue.EndToStart -> StatusError
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg, RoundedCornerShape(20.dp))
            .padding(horizontal = 24.dp),
        contentAlignment = when (direction) {
            SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
            SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
            SwipeToDismissBoxValue.Settled -> Alignment.Center
        }
    ) {
        when (direction) {
            SwipeToDismissBoxValue.StartToEnd -> Icon(
                Icons.Filled.Check,
                contentDescription = "Tandai selesai",
                tint = GreenDeep
            )

            SwipeToDismissBoxValue.EndToStart -> Icon(
                Icons.Filled.Delete,
                contentDescription = "Hapus",
                tint = Color.White
            )

            SwipeToDismissBoxValue.Settled -> Unit
        }
    }
}

@Composable
private fun TaskRowContent(
    task: Task,
    subtasks: List<Subtask>,
    onToggle: () -> Unit,
    onEdit: (() -> Unit)?,
    onToggleSubtask: (Subtask) -> Unit,
    isOverdue: Boolean
) {
    val checkedScale by animateFloatAsState(
        targetValue = if (task.isDone) 0.92f else 1f,
        animationSpec = tween(durationMillis = 250),
        label = "checkedScale"
    )
    val view = androidx.compose.ui.platform.LocalView.current
    val sortedSubtasks = remember(subtasks) { subtasks.sortedBy { it.position } }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .graphicsLayer {
                scaleX = checkedScale
                scaleY = checkedScale
                alpha = if (task.isDone) 0.65f else 1f
            },
        shape = RoundedCornerShape(20.dp),
        alpha = 0.72f,
        elevation = 8.dp,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = {
                    view.performHapticFeedback(
                        android.view.HapticFeedbackConstants.CONFIRM
                    )
                    onToggle()
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    color = if (task.isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = if (task.isDone) FontWeight.Normal else FontWeight.Medium
                )
                val infoParts = buildList {
                    add(
                        InfoPart(
                            text = task.difficulty.label,
                            color = difficultyColor(task.difficulty),
                            bold = true
                        )
                    )
                    if (sortedSubtasks.isNotEmpty()) {
                        val done = sortedSubtasks.count { it.isDone }
                        add(
                            InfoPart(
                                text = "$done/${sortedSubtasks.size} langkah",
                                color = if (done == sortedSubtasks.size) {
                                    SoftGreen
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                bold = true
                            )
                        )
                    }
                    if (task.notes.isNotBlank()) {
                        add(
                            InfoPart(
                                text = "Catatan",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                icon = { NoteIcon() }
                            )
                        )
                    }
                    task.tagList().forEach { tag ->
                        add(
                            InfoPart(
                                text = tag,
                                color = MaterialTheme.colorScheme.primary,
                                icon = { TagIcon() }
                            )
                        )
                    }
                    if (isOverdue && !task.isDone) {
                        add(
                            InfoPart(
                                text = "Terlambat${overdueSuffix(task.dueDate)}",
                                color = StatusError,
                                bold = true
                            )
                        )
                    }
                    if (task.recurrence != Recurrence.NONE) {
                        add(
                            InfoPart(
                                text = task.recurrence.label,
                                color = MaterialTheme.colorScheme.primary,
                                icon = { RecurrenceIcon() }
                            )
                        )
                    }
                    task.dueDate?.let {
                        add(
                            InfoPart(
                                text = formatDay(it),
                                color = if (isOverdue && !task.isDone) {
                                    StatusError
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                icon = { DateIcon() }
                            )
                        )
                    }
                    task.reminderTime?.let {
                        add(
                            InfoPart(
                                text = formatClock(it),
                                color = MaterialTheme.colorScheme.primary,
                                icon = { ReminderIcon() }
                            )
                        )
                    }
                }
                if (infoParts.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer(alpha = if (task.isDone) 0.7f else 1f)
                    ) {
                        infoParts.forEach { part ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                part.icon?.invoke()
                                Text(
                                    text = part.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = part.color,
                                    fontWeight = if (part.bold) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (sortedSubtasks.isNotEmpty() && !task.isDone) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        sortedSubtasks.forEach { sub ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleSubtask(sub) }
                            ) {
                                Checkbox(
                                    checked = sub.isDone,
                                    onCheckedChange = { onToggleSubtask(sub) },
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = 0.8f
                                        scaleY = 0.8f
                                    }
                                )
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (sub.isDone) {
                                        TextDecoration.LineThrough
                                    } else {
                                        null
                                    },
                                    color = if (sub.isDone) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class InfoPart(
    val text: String,
    val color: Color,
    val bold: Boolean = false,
    val icon: (@Composable () -> Unit)? = null
)

@Composable
private fun RecurrenceIcon() {
    Icon(
        Icons.Outlined.Repeat,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
    )
}

@Composable
private fun DateIcon() {
    Icon(
        Icons.Filled.DateRange,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
    )
}

@Composable
private fun ReminderIcon() {
    Icon(
        Icons.Outlined.Notifications,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
    )
}

@Composable
private fun NoteIcon() {
    Icon(
        Icons.Outlined.Notes,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
    )
}

@Composable
private fun TagIcon() {
    Icon(
        Icons.Outlined.Label,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
    )
}

private fun difficultyColor(difficulty: Difficulty): Color = when (difficulty) {
    Difficulty.LOW -> SoftGreen
    Difficulty.MEDIUM -> SoftOrange
    Difficulty.HIGH -> SoftRed
}

private fun overdueSuffix(dueDate: Long?): String {
    if (dueDate == null) return ""
    val days = TimeUnit.MILLISECONDS.toDays(localDayStart() - dueDate).toInt()
    return if (days <= 1) "" else " $days hari"
}

fun formatDay(millis: Long): String {
    val sdf = SimpleDateFormat("d MMM", Locale("id"))
    return sdf.format(Date(millis))
}

fun formatClock(millis: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale("id"))
    return sdf.format(Date(millis))
}
