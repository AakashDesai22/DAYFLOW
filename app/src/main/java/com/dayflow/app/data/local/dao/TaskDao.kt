package com.dayflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dayflow.app.data.local.entity.TaskEntity
import com.dayflow.app.domain.model.TaskStatus
import com.dayflow.app.domain.model.TaskWithDetails
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY scheduledDate ASC, startTime ASC, createdAt DESC")
    fun observeAllTasksWithDetails(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY startTime ASC, priority DESC, createdAt DESC")
    fun observeTasksForDate(date: LocalDate): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate BETWEEN :startDate AND :endDate ORDER BY scheduledDate ASC, startTime ASC")
    fun observeTasksInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTaskById(taskId: Long): Flow<TaskWithDetails?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskWithDetailsById(taskId: Long): TaskWithDetails?

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks ORDER BY scheduledDate ASC, startTime ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY startTime ASC, priority DESC")
    suspend fun getTasksForDateSync(date: LocalDate): List<TaskWithDetails>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate > :date AND status IN ('PENDING', 'ONGOING') ORDER BY scheduledDate ASC, startTime ASC")
    suspend fun getUpcomingTasksSync(date: LocalDate): List<TaskWithDetails>

    @Query("SELECT * FROM tasks WHERE scheduledDate < :today AND status IN ('PENDING', 'ONGOING', 'OVERDUE')")
    suspend fun getPastIncompleteTasks(today: LocalDate): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :today AND status IN ('PENDING', 'ONGOING')")
    suspend fun getTodayPendingTasks(today: LocalDate): List<TaskEntity>

    @Query("UPDATE tasks SET status = :newStatus, updatedAt = :updatedAt WHERE id IN (:taskIds)")
    suspend fun updateStatusForIds(taskIds: List<Long>, newStatus: TaskStatus, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long>

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}
