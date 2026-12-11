package com.dayflow.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayflow.app.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE taskId = :taskId ORDER BY reminderDateTime ASC")
    fun observeRemindersForTask(taskId: Long): Flow<List<ReminderEntity>>

    @Query("SELECT COUNT(*) FROM reminders WHERE isEnabled = 1 AND hasFired = 0 AND reminderDateTime > :minTimeMillis")
    fun observePendingReminderCount(minTimeMillis: Long): Flow<Int>

    @Query("SELECT MAX(notificationId) FROM reminders")
    suspend fun getMaxNotificationId(): Int?

    @Query("SELECT * FROM reminders WHERE taskId = :taskId ORDER BY reminderDateTime ASC")
    suspend fun getRemindersForTask(taskId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 AND hasFired = 0 AND reminderDateTime > :nowMillis")
    suspend fun getPendingFutureReminders(nowMillis: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders")
    suspend fun getAllReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderEntity>): List<Long>

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET hasFired = 1 WHERE id = :reminderId")
    suspend fun markReminderFired(reminderId: Long)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE taskId = :taskId")
    suspend fun deleteRemindersForTask(taskId: Long)
}
