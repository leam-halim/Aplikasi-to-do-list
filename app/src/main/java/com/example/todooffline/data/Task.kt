package com.example.todooffline.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Difficulty(val label: String) {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Sulit")
}

enum class Recurrence(val label: String) {
    NONE("Tidak"),
    DAILY("Harian"),
    WEEKLY("Mingguan")
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val dueDate: Long? = null,
    val reminderTime: Long? = null,
    val isDone: Boolean = false,
    val recurrence: Recurrence = Recurrence.NONE,
    val notes: String = "",
    val completedAt: Long? = null,
    val tags: String = ""
) {
    fun tagList(): List<String> =
        tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class Subtask(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val taskId: Int,
    val title: String,
    val isDone: Boolean = false,
    val position: Int = 0
)
