package com.patel.letmeknow.data.local

import androidx.room.TypeConverter
import com.patel.letmeknow.domain.model.Language
import com.patel.letmeknow.domain.model.ReminderStatus
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class Converters {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.format(formatter)

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? =
        value?.let { LocalDateTime.parse(it, formatter) }

    @TypeConverter
    fun fromReminderStatus(status: ReminderStatus): String = status.name

    @TypeConverter
    fun toReminderStatus(value: String): ReminderStatus = ReminderStatus.valueOf(value)

    @TypeConverter
    fun fromLanguage(language: Language): String = language.code

    @TypeConverter
    fun toLanguage(value: String): Language = Language.fromCode(value)
}
