package com.example.todooffline.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtaskDao {

    @Query("SELECT * FROM subtasks ORDER BY position ASC, id ASC")
    fun getAll(): Flow<List<Subtask>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllOnce(): List<Subtask>

    @Insert
    suspend fun insert(subtask: Subtask): Long

    @Insert
    suspend fun insertAll(subtasks: List<Subtask>)

    @Update
    suspend fun update(subtask: Subtask)

    @Delete
    suspend fun delete(subtask: Subtask)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Int)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}
