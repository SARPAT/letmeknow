package com.patel.letmeknow.presentation.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.domain.model.Language
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.domain.model.ReminderStatus
import com.patel.letmeknow.geofence.GeofenceManager
import com.patel.letmeknow.util.Constants
import com.patel.letmeknow.util.DateTimeUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

data class CreateReminderState(
    val message: String = "",
    val language: Language = Language.ENGLISH,
    val hasSchedule: Boolean = false,
    val scheduledDateTime: LocalDateTime? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = Constants.DEFAULT_RADIUS_METERS,
    val isEditing: Boolean = false,
    val editingReminderId: Long? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed class CreateReminderEvent {
    data object Saved : CreateReminderEvent()
    data object InvalidTime : CreateReminderEvent()
    data class Error(val message: String) : CreateReminderEvent()
}

@HiltViewModel
class CreateReminderViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val geofenceManager: GeofenceManager
) : ViewModel() {

    private val _state = MutableStateFlow(CreateReminderState())
    val state: StateFlow<CreateReminderState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<CreateReminderEvent>()
    val events: SharedFlow<CreateReminderEvent> = _events.asSharedFlow()

    fun initialize(latitude: Double, longitude: Double, radius: Float, reminderId: Long?) {
        if (reminderId != null) {
            loadReminder(reminderId)
        } else {
            _state.value = _state.value.copy(
                latitude = latitude,
                longitude = longitude,
                radius = radius
            )
        }
    }

    private fun loadReminder(reminderId: Long) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val reminder = reminderRepository.getReminderById(reminderId)
            if (reminder != null) {
                _state.value = _state.value.copy(
                    message = reminder.message,
                    language = reminder.language,
                    hasSchedule = reminder.scheduledDateTime != null,
                    scheduledDateTime = reminder.scheduledDateTime,
                    latitude = reminder.latitude,
                    longitude = reminder.longitude,
                    radius = reminder.radiusMeters,
                    isEditing = true,
                    editingReminderId = reminder.id,
                    isLoading = false
                )
            } else {
                _state.value = _state.value.copy(isLoading = false)
                _events.emit(CreateReminderEvent.Error("Reminder not found"))
            }
        }
    }

    fun onMessageChange(message: String) {
        if (message.length <= Constants.MAX_MESSAGE_LENGTH) {
            _state.value = _state.value.copy(message = message, error = null)
        }
    }

    fun onLanguageChange(language: Language) {
        _state.value = _state.value.copy(language = language)
    }

    fun onScheduleToggle(enabled: Boolean) {
        _state.value = _state.value.copy(
            hasSchedule = enabled,
            scheduledDateTime = if (enabled) LocalDateTime.now().plusHours(1) else null
        )
    }

    fun onDateTimeChange(dateTime: LocalDateTime) {
        _state.value = _state.value.copy(scheduledDateTime = dateTime)
    }

    fun onRadiusChange(radius: Float) {
        _state.value = _state.value.copy(
            radius = radius.coerceIn(Constants.MIN_RADIUS_METERS, Constants.MAX_RADIUS_METERS)
        )
    }

    fun save() {
        val currentState = _state.value
        if (currentState.message.isBlank()) {
            _state.value = currentState.copy(error = "Message cannot be empty")
            return
        }

        val scheduledDateTime = if (currentState.hasSchedule) currentState.scheduledDateTime else null
        if (scheduledDateTime != null && DateTimeUtil.isPastTime(scheduledDateTime)) {
            viewModelScope.launch {
                _events.emit(CreateReminderEvent.InvalidTime)
            }
            return
        }

        viewModelScope.launch {
            _state.value = currentState.copy(isLoading = true)
            try {
                val useInitialTrigger = scheduledDateTime == null

                val reminder = Reminder(
                    id = currentState.editingReminderId ?: 0,
                    message = currentState.message.trim(),
                    latitude = currentState.latitude,
                    longitude = currentState.longitude,
                    radiusMeters = currentState.radius,
                    language = currentState.language,
                    status = ReminderStatus.PENDING,
                    scheduledDateTime = scheduledDateTime
                )

                if (currentState.isEditing) {
                    geofenceManager.removeGeofence(reminder.id)
                    reminderRepository.updateReminder(reminder)
                    geofenceManager.registerGeofence(reminder, useInitialTrigger)
                } else {
                    val id = reminderRepository.insertReminder(reminder)
                    geofenceManager.registerGeofence(reminder.copy(id = id), useInitialTrigger)
                }

                _events.emit(CreateReminderEvent.Saved)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to save reminder"
                )
            }
        }
    }
}
