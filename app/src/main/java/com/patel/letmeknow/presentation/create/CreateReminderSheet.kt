package com.patel.letmeknow.presentation.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patel.letmeknow.presentation.create.components.DateTimePicker
import com.patel.letmeknow.presentation.create.components.LanguageSelector
import com.patel.letmeknow.presentation.create.components.MessageInput
import com.patel.letmeknow.presentation.map.components.RadiusSlider
import com.patel.letmeknow.service.LocationForegroundService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReminderSheet(
    latitude: Double,
    longitude: Double,
    radius: Float,
    reminderId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit = onBack,
    onViewOnMap: ((Float) -> Unit)? = null,
    viewModel: CreateReminderViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var forceShowTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.initialize(latitude, longitude, radius, reminderId)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateReminderEvent.Saved -> {
                    LocationForegroundService.start(context)
                    onSaved()
                }
                is CreateReminderEvent.InvalidTime -> {
                    snackbarHostState.showSnackbar("Invalid time")
                    forceShowTimePicker = !forceShowTimePicker
                }
                is CreateReminderEvent.Error -> { /* shown in state */ }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.isEditing) "Edit Reminder" else "Create Reminder")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Location info
                Text(
                    text = "Location: ${String.format("%.4f", state.latitude)}, ${String.format("%.4f", state.longitude)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RadiusSlider(
                    radius = state.radius,
                    onRadiusChange = viewModel::onRadiusChange
                )
                onViewOnMap?.let { callback ->
                    TextButton(
                        onClick = { callback(state.radius) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("View on Map")
                    }
                }

                // Message input
                MessageInput(
                    message = state.message,
                    onMessageChange = viewModel::onMessageChange,
                    error = state.error
                )

                // Language selector
                LanguageSelector(
                    selectedLanguage = state.language,
                    onLanguageSelected = viewModel::onLanguageChange
                )

                // Date/Time picker
                DateTimePicker(
                    hasSchedule = state.hasSchedule,
                    scheduledDateTime = state.scheduledDateTime,
                    onScheduleToggle = viewModel::onScheduleToggle,
                    onDateTimeChange = viewModel::onDateTimeChange,
                    forceShowTimePicker = forceShowTimePicker
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = viewModel::save,
                        modifier = Modifier.weight(1f),
                        enabled = state.message.isNotBlank()
                    ) {
                        Text(if (state.isEditing) "Update" else "Save")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
