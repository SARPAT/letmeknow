package com.patel.letmeknow.util

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateTimeUtil {
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a")

    fun formatDate(dateTime: LocalDateTime): String = dateTime.format(dateFormatter)

    fun formatTime(dateTime: LocalDateTime): String = dateTime.format(timeFormatter)

    fun formatDateTime(dateTime: LocalDateTime): String = dateTime.format(dateTimeFormatter)

    fun isWithinScheduleWindow(scheduledTime: LocalDateTime, windowMinutes: Int = Constants.SCHEDULE_WINDOW_MINUTES): Boolean {
        val now = LocalDateTime.now()
        val minutesDiff = ChronoUnit.MINUTES.between(now, scheduledTime)
        return minutesDiff in -windowMinutes.toLong()..windowMinutes.toLong()
    }

    fun isExpired(scheduledTime: LocalDateTime): Boolean {
        val now = LocalDateTime.now()
        val minutesPast = ChronoUnit.MINUTES.between(scheduledTime, now)
        return minutesPast > Constants.SCHEDULE_WINDOW_MINUTES
    }
}
