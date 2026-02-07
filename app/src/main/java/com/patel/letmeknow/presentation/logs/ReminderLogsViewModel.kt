package com.patel.letmeknow.presentation.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.domain.model.Reminder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ReminderLogsViewModel @Inject constructor(
    reminderRepository: ReminderRepository
) : ViewModel() {

    val logs: StateFlow<List<Reminder>> = reminderRepository
        .getReminderLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
