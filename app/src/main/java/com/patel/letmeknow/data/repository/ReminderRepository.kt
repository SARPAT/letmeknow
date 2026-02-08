package com.patel.letmeknow.data.repository

import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.domain.model.ReminderStatus
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun getAllReminders(): Flow<List<Reminder>>
    fun getActiveReminders(): Flow<List<Reminder>>
    fun getActiveReminderCount(): Flow<Int>
    suspend fun getReminderById(id: Long): Reminder?
    suspend fun insertReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun deleteReminder(reminder: Reminder)
    suspend fun updateStatus(id: Long, status: ReminderStatus)
    suspend fun markTriggered(id: Long)
    suspend fun markActivated(id: Long)
    suspend fun getScheduledActiveReminders(): List<Reminder>
    suspend fun updateError(id: Long, error: String?)
    fun getReminderLogs(): Flow<List<Reminder>>
}
