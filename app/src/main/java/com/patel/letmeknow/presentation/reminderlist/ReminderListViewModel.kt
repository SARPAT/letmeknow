package com.patel.letmeknow.presentation.reminderlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patel.letmeknow.audio.TtsAudioPlayer
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.geofence.GeofenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderListViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val geofenceManager: GeofenceManager,
    private val ttsAudioPlayer: TtsAudioPlayer
) : ViewModel() {

    val reminders: StateFlow<List<Reminder>> = reminderRepository
        .getActiveReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            geofenceManager.removeGeofence(reminder.id)
            ttsAudioPlayer.clearCache(reminder.id)
            reminderRepository.deleteReminder(reminder)
        }
    }
}
