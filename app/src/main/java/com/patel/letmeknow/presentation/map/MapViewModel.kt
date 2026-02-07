package com.patel.letmeknow.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.util.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository
) : ViewModel() {

    val activeReminders: StateFlow<List<Reminder>> = reminderRepository
        .getActiveReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedLocation = MutableStateFlow<LatLng?>(null)
    val selectedLocation: StateFlow<LatLng?> = _selectedLocation.asStateFlow()

    private val _radius = MutableStateFlow(Constants.DEFAULT_RADIUS_METERS)
    val radius: StateFlow<Float> = _radius.asStateFlow()

    fun onMapLongPress(latLng: LatLng) {
        _selectedLocation.value = latLng
    }

    fun onRadiusChange(radius: Float) {
        _radius.value = radius.coerceIn(Constants.MIN_RADIUS_METERS, Constants.MAX_RADIUS_METERS)
    }

    fun clearSelection() {
        _selectedLocation.value = null
        _radius.value = Constants.DEFAULT_RADIUS_METERS
    }
}
