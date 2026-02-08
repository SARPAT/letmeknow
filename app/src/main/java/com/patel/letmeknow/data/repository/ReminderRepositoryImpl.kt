package com.patel.letmeknow.data.repository

import com.patel.letmeknow.data.local.ReminderDao
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.domain.model.ReminderStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao
) : ReminderRepository {

    override fun getAllReminders(): Flow<List<Reminder>> =
        reminderDao.getAllReminders()

    override fun getActiveReminders(): Flow<List<Reminder>> =
        reminderDao.getActiveReminders()

    override fun getActiveReminderCount(): Flow<Int> =
        reminderDao.getActiveReminderCount()

    override suspend fun getReminderById(id: Long): Reminder? =
        reminderDao.getReminderById(id)

    override suspend fun insertReminder(reminder: Reminder): Long =
        reminderDao.insertReminder(reminder)

    override suspend fun updateReminder(reminder: Reminder) =
        reminderDao.updateReminder(reminder)

    override suspend fun deleteReminder(reminder: Reminder) =
        reminderDao.deleteReminder(reminder)

    override suspend fun updateStatus(id: Long, status: ReminderStatus) =
        reminderDao.updateStatus(id, status)

    override suspend fun markTriggered(id: Long) {
        val now = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        reminderDao.markTriggered(id, ReminderStatus.TRIGGERED, now)
    }

    override suspend fun markActivated(id: Long) {
        val now = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        reminderDao.updateStatusAndActivation(id, ReminderStatus.ACTIVE, now)
    }

    override suspend fun getScheduledActiveReminders(): List<Reminder> =
        reminderDao.getScheduledActiveReminders()

    override suspend fun updateError(id: Long, error: String?) =
        reminderDao.updateError(id, error)

    override fun getReminderLogs(): Flow<List<Reminder>> =
        reminderDao.getReminderLogs()
}
