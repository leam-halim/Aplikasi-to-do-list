@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.todooffline.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.todooffline.data.Task
import com.example.todooffline.ui.theme.GreenAccent
import com.example.todooffline.ui.theme.GreenDeep
import java.util.Calendar
import java.util.Locale

private val DAY_HEADERS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
private val MONTH_NAMES = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

@Composable
fun CalendarScreen(
    tasks: List<Task>,
    todayStart: Long,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    val now = remember { Calendar.getInstance() }
    var year by remember { mutableStateOf(now.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(now.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    val daysWithTasks = remember(tasks) {
        tasks.filter { it.dueDate != null }.groupBy { it.dueDate!! }
    }

    val firstDayCal = remember(year, month) {
        Calendar.getInstance().apply {
            set(year, month, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val daysInMonth = remember(year, month) {
        Calendar.getInstance().apply { set(year, month, 1) }
            .getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val leadingBlanks = remember(year, month) {
        val dow = firstDayCal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SUNDAY) 6 else dow - 2
    }

    val selectedDateStart = selectedDay?.let { day ->
        Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val tasksOnSelected = selectedDateStart?.let { start ->
        val end = start + 24L * 60 * 60 * 1000
        tasks.filter {
            it.dueDate != null && it.dueDate!! >= start && it.dueDate!! < end
        }
    } ?: emptyList()

    val upcomingByDay = remember(tasks, todayStart) {
        tasks.filter { it.dueDate != null && !it.isDone }
            .groupBy { it.dueDate!! }
            .toList()
            .sortedBy { it.first }
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(28.dp),
                alpha = 0.72f,
                elevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (month == 0) {
                                    month = 11
                                    year--
                                } else {
                                    month--
                                }
                                selectedDay = null
                            }
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowLeft,
                                contentDescription = "Bulan sebelumnya"
                            )
                        }
                        Text(
                            text = "${MONTH_NAMES[month]} $year",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        IconButton(
                            onClick = {
                                if (month == 11) {
                                    month = 0
                                    year++
                                } else {
                                    month++
                                }
                                selectedDay = null
                            }
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowRight,
                                contentDescription = "Bulan berikutnya"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        DAY_HEADERS.forEach { day ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val cells = leadingBlanks + daysInMonth
                    val rows = (cells + 6) / 7
                    for (row in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val index = row * 7 + col
                                val day = index - leadingBlanks + 1
                                if (day in 1..daysInMonth) {
                                    DayCell(
                                        day = day,
                                        isSelected = selectedDay == day,
                                        isToday = isToday(year, month, day, todayStart),
                                        hasTasks = hasTasksForDay(year, month, day, daysWithTasks),
                                        onClick = {
                                            selectedDay =
                                                if (selectedDay == day) null else day
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedDay != null) {
            item(key = "selected_header") {
                Text(
                    text = "${selectedDay!!} ${MONTH_NAMES[month]} $year",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            if (tasksOnSelected.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Tidak ada tugas di tanggal ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(tasksOnSelected, key = { "cal_${it.id}" }) { task ->
                    AnimatedVisibility(
                        visible = true,
                        enter = expandVertically(tween(350)) + fadeIn(tween(350)),
                        exit = shrinkVertically(tween(250)) + fadeOut(tween(250))
                    ) {
                        TaskRow(
                            task = task,
                            onToggle = { onToggle(task) },
                            onEdit = { onEdit(task) },
                            onDelete = { onDelete(task) },
                            isOverdue = task.dueDate != null &&
                                task.dueDate!! < todayStart && !task.isDone,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        } else {
            item(key = "hint") {
                Text(
                    text = "Ketuk tanggal yang bertanda titik untuk melihat tugasnya",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 12.dp)
                )
            }
        }

        if (upcomingByDay.isNotEmpty()) {
            item(key = "upcoming_card_header") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    alpha = 0.72f,
                    elevation = 10.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Jadwal Tugas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${upcomingByDay.sumOf { it.second.size }} tugas terjadwal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            upcomingByDay.forEach { (dayStart, dayTasks) ->
                item(key = "up_day_$dayStart") {
                    Text(
                        text = formatUpcomingDay(dayStart),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 24.dp, top = 10.dp, bottom = 2.dp)
                    )
                }
                items(dayTasks, key = { "up_${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        onToggle = { onToggle(task) },
                        onEdit = { onEdit(task) },
                        onDelete = { onDelete(task) },
                        isOverdue = task.dueDate != null && task.dueDate!! < todayStart && !task.isDone,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

private fun formatUpcomingDay(millis: Long): String {
    val sdf = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("id"))
    return sdf.format(java.util.Date(millis))
}

@Composable
private fun DayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    hasTasks: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    when {
                        isSelected -> Modifier.background(GreenAccent)
                        isToday -> Modifier.background(GreenAccent.copy(alpha = 0.18f))
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isSelected -> GreenDeep
                    isToday -> GreenAccent
                    else -> MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(
                    when {
                        hasTasks -> GreenAccent
                        else -> Color.Transparent
                    }
                )
        )
    }
}

private fun hasTasksForDay(
    year: Int,
    month: Int,
    day: Int,
    daysWithTasks: Map<Long, List<Task>>
): Boolean {
    val start = Calendar.getInstance().apply {
        set(year, month, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return daysWithTasks.containsKey(start)
}

private fun isToday(year: Int, month: Int, day: Int, todayStart: Long): Boolean {
    val start = Calendar.getInstance().apply {
        set(year, month, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return start == todayStart
}
