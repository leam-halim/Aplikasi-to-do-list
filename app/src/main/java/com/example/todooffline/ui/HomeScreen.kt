package com.example.todooffline.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.todooffline.data.Task
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.StatusError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    tasks: List<Task>,
    todayStart: Long,
    streak: Int,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = tasks.filter { !it.isDone }

    val overdue = active.filter {
        it.dueDate != null && it.dueDate!! < todayStart
    }.sortedBy { it.dueDate }
    val todayTasks = active.filter {
        it.dueDate != null && it.dueDate!! == todayStart
    }
    val upcoming = active.filter {
        it.dueDate != null && it.dueDate!! > todayStart
    }.sortedBy { it.dueDate }
    val noDate = active.filter { it.dueDate == null }

    // Progress ring scope: tugas hari ini (selesai atau belum) + tugas terlambat yang belum selesai
    val progressScope = tasks.filter {
        it.dueDate != null && (
            it.dueDate!! == todayStart ||
                (it.dueDate!! < todayStart && !it.isDone)
            )
    }
    val doneCount = progressScope.count { it.isDone }
    val total = progressScope.size
    val progress = if (total == 0) 0f else doneCount.toFloat() / total

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (todayTasks.isNotEmpty() || overdue.isNotEmpty() || total > 0) {
            item(key = "today_card") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    alpha = 0.75f,
                    elevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Hari Ini",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (streak > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "$streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    total == 0 -> "Tidak ada tugas jatuh tempo"
                                    doneCount == total -> "Semua tugas selesai"
                                    else -> "$doneCount/$total selesai"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ProgressRing(progress = progress, done = doneCount, total = total)
                    }
                }
            }
        }

        if (overdue.isNotEmpty()) {
            item(key = "overdue_header") {
                SectionHeader("Terlambat", overdue.size, StatusError)
            }
            items(overdue, key = { "od_${it.id}" }) { task ->
                TaskRowAnimated(
                    task = task,
                    appeared = appeared,
                    isOverdue = true,
                    onToggle = onToggle,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (todayTasks.isNotEmpty()) {
            items(todayTasks, key = { "today_${it.id}" }) { task ->
                TaskRowAnimated(
                    task = task,
                    appeared = appeared,
                    onToggle = onToggle,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (upcoming.isNotEmpty()) {
            item(key = "upcoming_header") {
                SectionHeader("Mendatang", upcoming.size, MaterialTheme.colorScheme.primary)
            }
            items(upcoming, key = { "up_${it.id}" }) { task ->
                TaskRowAnimated(
                    task = task,
                    appeared = appeared,
                    onToggle = onToggle,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (noDate.isNotEmpty()) {
            item(key = "nodate_header") {
                SectionHeader(
                    "Tanpa Tanggal",
                    noDate.size,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(noDate, key = { "nod_${it.id}" }) { task ->
                TaskRowAnimated(
                    task = task,
                    appeared = appeared,
                    onToggle = onToggle,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (active.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp, start = 32.dp, end = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Belum ada tugas aktif",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tekan tombol + untuk menambah tugas. Tugas yang dicentang pindah ke Arsip.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$count tugas",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TaskRowAnimated(
    task: Task,
    appeared: Boolean,
    isOverdue: Boolean = false,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = appeared,
        enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 4 },
        exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
        modifier = modifier
    ) {
        TaskRow(
            task = task,
            onToggle = { onToggle(task) },
            onEdit = { onEdit(task) },
            onDelete = { onDelete(task) },
            isOverdue = isOverdue
        )
    }
}

@Composable
private fun ProgressRing(progress: Float, done: Int, total: Int) {
    val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val arcColor = GreenAccent
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(56.dp)) {
            val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )
            if (progress > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
            }
        }
        Text(
            text = if (total == 0) "—" else "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
