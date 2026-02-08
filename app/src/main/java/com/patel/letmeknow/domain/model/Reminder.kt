package com.patel.letmeknow.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val message: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val language: Language,
    val status: ReminderStatus = ReminderStatus.PENDING,
    val scheduledDateTime: LocalDateTime? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val triggeredAt: LocalDateTime? = null,
    val activatedAt: LocalDateTime? = null,
    val lastError: String? = null
)
