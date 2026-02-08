package com.patel.letmeknow.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.domain.model.ReminderStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY createdAt DESC")
    fun getAllReminders(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE status IN (:statuses) ORDER BY createdAt DESC")
    fun getRemindersByStatus(statuses: List<ReminderStatus>): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE status IN ('PENDING', 'ACTIVE')")
    fun getActiveReminders(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getReminderById(id: Long): Reminder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: Reminder): Long

    @Update
    suspend fun updateReminder(reminder: Reminder)

    @Delete
    suspend fun deleteReminder(reminder: Reminder)

    @Query("UPDATE reminders SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: ReminderStatus)

    @Query("UPDATE reminders SET status = :status, triggeredAt = :triggeredAt WHERE id = :id")
    suspend fun markTriggered(id: Long, status: ReminderStatus, triggeredAt: String)

    @Query("SELECT COUNT(*) FROM reminders WHERE status IN ('PENDING', 'ACTIVE')")
    fun getActiveReminderCount(): Flow<Int>

    @Query("SELECT * FROM reminders WHERE status IN ('PENDING', 'ACTIVE') AND scheduledDateTime IS NOT NULL ORDER BY scheduledDateTime ASC")
    suspend fun getScheduledActiveReminders(): List<Reminder>

    @Query("UPDATE reminders SET status = :status, activatedAt = :activatedAt WHERE id = :id")
    suspend fun updateStatusAndActivation(id: Long, status: ReminderStatus, activatedAt: String)

    @Query("UPDATE reminders SET lastError = :error WHERE id = :id")
    suspend fun updateError(id: Long, error: String?)

    @Query("SELECT * FROM reminders WHERE status IN ('EXPIRED', 'TRIGGERED') ORDER BY COALESCE(triggeredAt, scheduledDateTime, createdAt) DESC")
    fun getReminderLogs(): Flow<List<Reminder>>
}
