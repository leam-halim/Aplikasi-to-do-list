@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.todooffline.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.todooffline.data.Difficulty
import com.example.todooffline.data.Recurrence
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun TaskDialog(
    title: String,
    initialTitle: String,
    initialDifficulty: Difficulty,
    initialDueDate: Long?,
    initialReminderTime: Long?,
    initialRecurrence: Recurrence = Recurrence.NONE,
    initialNotes: String = "",
    onConfirm: (
        String,
        Difficulty,
        dueDate: Long?,
        reminderTime: Long?,
        Recurrence,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var taskTitle by remember { mutableStateOf(initialTitle) }
    var difficulty by remember { mutableStateOf(initialDifficulty) }
    var recurrence by remember { mutableStateOf(initialRecurrence) }
    var notes by remember { mutableStateOf(initialNotes) }
    var error by remember { mutableStateOf<String?>(null) }

    var dueDate by remember { mutableStateOf(initialDueDate) }

    var pickedHour by remember {
        mutableStateOf(
            initialReminderTime?.let {
                Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.HOUR_OF_DAY)
            } ?: 9
        )
    }
    var pickedMinute by remember {
        mutableStateOf(
            initialReminderTime?.let {
                Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.MINUTE)
            } ?: 0
        )
    }
    var timeConfirmed by remember { mutableStateOf(initialReminderTime != null) }
    var reminderEdited by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val levels = listOf(Difficulty.LOW, Difficulty.MEDIUM, Difficulty.HIGH)
    val selectedLevelIndex = levels.indexOf(difficulty)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = {
                        taskTitle = it
                        error = null
                    },
                    label = { Text("Judul tugas") },
                    singleLine = true,
                    isError = taskTitle.isBlank() && error != null,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Kesulitan", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    levels.forEachIndexed { index, level ->
                        SegmentedButton(
                            selected = index == selectedLevelIndex,
                            onClick = { difficulty = level },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = levels.size
                            )
                        ) {
                            Text(level.label)
                        }
                    }
                }

                Text("Pengulangan", style = MaterialTheme.typography.labelMedium)
                val recurrences = listOf(Recurrence.NONE, Recurrence.DAILY, Recurrence.WEEKLY)
                val selectedRecIndex = recurrences.indexOf(recurrence)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    recurrences.forEachIndexed { index, rec ->
                        SegmentedButton(
                            selected = index == selectedRecIndex,
                            onClick = { recurrence = rec },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = recurrences.size
                            )
                        ) {
                            Text(rec.label)
                        }
                    }
                }

                Text("Tanggal tugas (opsional)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            dueDate?.let { formatDate(it) } ?: "Pilih tanggal"
                        )
                    }
                    if (dueDate != null) {
                        TextButton(onClick = {
                            dueDate = null
                            timeConfirmed = false
                            error = null
                        }) {
                            Text("Hapus")
                        }
                    }
                }

                if (dueDate != null) {
                    Text("Jam pengingat (opsional)", style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (timeConfirmed) {
                                String.format(
                                    Locale("id"),
                                    "Jam: %02d:%02d",
                                    pickedHour,
                                    pickedMinute
                                )
                            } else {
                                "Atur jam pengingat (opsional)"
                            }
                        )
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
                    confirmButton = {
                    TextButton(
                        onClick = {
                            when {
                                taskTitle.isBlank() -> {
                                    error = "Judul tugas wajib diisi"
                                }
                                recurrence != Recurrence.NONE && dueDate == null -> {
                                    error = "Tugas berulang wajib punya tanggal"
                                }
                                else -> {
                                    val reminder: Long? = if (dueDate != null && timeConfirmed) {
                                        buildReminder(dueDate!!, pickedHour, pickedMinute)
                                    } else {
                                        null
                                    }
                                    if (reminder != null && reminderEdited &&
                                        reminder <= System.currentTimeMillis()
                                    ) {
                                        error = "Jam sudah lewat. Pilih jam di masa depan."
                                    } else {
                                        onConfirm(
                                            taskTitle.trim(),
                                            difficulty,
                                            dueDate,
                                            reminder,
                                            recurrence,
                                            notes.trim()
                                        )
                                    }
                                }
                            }
                        }
                    ) { Text("Simpan") }
                },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        if (selected != null) {
                            dueDate = utcMidnightToLocalDayStart(selected)
                            timeConfirmed = false
                            error = null
                            showTimePicker = true
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = pickedHour,
            initialMinute = pickedMinute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = timePickerState) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pickedHour = timePickerState.hour
                                pickedMinute = timePickerState.minute
                                timeConfirmed = true
                                reminderEdited = true
                                error = null
                                showTimePicker = false
                            }
                        ) { Text("OK") }
                    },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }
}

private fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("d MMM yyyy", Locale("id"))
    return sdf.format(Date(millis))
}

fun utcMidnightToLocalDayStart(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun localDayStart(millis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun buildReminder(dueDate: Long, hour: Int, minute: Int): Long {
    return Calendar.getInstance().apply {
        timeInMillis = dueDate
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
