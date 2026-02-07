package com.patel.letmeknow.presentation.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.patel.letmeknow.presentation.map.components.RadiusSlider
import com.patel.letmeknow.presentation.theme.GeofenceGreen
import com.patel.letmeknow.presentation.theme.GeofenceStroke

@Composable
fun MapScreen(
    onSetReminder: (lat: Double, lng: Double, radius: Float) -> Unit,
    onViewReminders: () -> Unit,
    savedStateHandle: SavedStateHandle? = null,
    viewModel: MapViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val selectedLocation by viewModel.selectedLocation.collectAsStateWithLifecycle()
    val radius by viewModel.radius.collectAsStateWithLifecycle()
    val activeReminders by viewModel.activeReminders.collectAsStateWithLifecycle()

    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PermissionChecker.PERMISSION_GRANTED

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions granted or denied */ }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Handle returned radius from Create screen
    LaunchedEffect(Unit) {
        savedStateHandle?.getStateFlow("returned_radius", 0f)?.collect { r ->
            if (r > 0f) {
                viewModel.onRadiusChange(r)
                savedStateHandle.remove<Float>("returned_radius")
            }
        }
    }

    // Handle clear selection after reminder saved
    LaunchedEffect(Unit) {
        savedStateHandle?.getStateFlow("reminder_saved", false)?.collect { saved ->
            if (saved) {
                viewModel.clearSelection()
                savedStateHandle.remove<Boolean>("reminder_saved")
            }
        }
    }

    // Default to India center
    val defaultPosition = LatLng(20.5937, 78.9629)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultPosition, 5f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission
            ),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = hasLocationPermission,
                zoomControlsEnabled = true
            ),
            onMapLongClick = { latLng ->
                viewModel.onMapLongPress(latLng)
            }
        ) {
            // Show existing active reminders as green circles
            activeReminders.forEach { reminder ->
                Circle(
                    center = LatLng(reminder.latitude, reminder.longitude),
                    radius = reminder.radiusMeters.toDouble(),
                    fillColor = GeofenceGreen,
                    strokeColor = GeofenceStroke,
                    strokeWidth = 2f
                )
            }

            // Show selected location marker and circle
            selectedLocation?.let { location ->
                Marker(
                    state = MarkerState(position = location),
                    title = "Set Reminder Here"
                )
                Circle(
                    center = location,
                    radius = radius.toDouble(),
                    fillColor = Color(0x33FF9800),
                    strokeColor = Color(0xFFFF9800),
                    strokeWidth = 3f
                )
            }
        }

        // UI overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Radius slider at top when location is selected
            selectedLocation?.let {
                RadiusSlider(
                    radius = radius,
                    onRadiusChange = viewModel::onRadiusChange,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                // FABs at bottom right
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // View reminders FAB
                    FloatingActionButton(
                        onClick = onViewReminders,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = "My Reminders"
                        )
                    }

                    // Set reminder / Clear selection
                    selectedLocation?.let { location ->
                        SmallFloatingActionButton(
                            onClick = { viewModel.clearSelection() },
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear Selection"
                            )
                        }

                        ExtendedFloatingActionButton(
                            onClick = {
                                onSetReminder(location.latitude, location.longitude, radius)
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text("Set Reminder") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}
