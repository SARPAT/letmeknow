package com.patel.letmeknow.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.patel.letmeknow.domain.model.Reminder
import com.patel.letmeknow.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    suspend fun registerGeofence(reminder: Reminder, useInitialTrigger: Boolean = true) {
        if (!hasLocationPermission()) {
            Log.w(TAG, "Missing location permission, cannot register geofence")
            return
        }

        val geofence = Geofence.Builder()
            .setRequestId(reminder.id.toString())
            .setCircularRegion(
                reminder.latitude,
                reminder.longitude,
                reminder.radiusMeters
            )
            .setExpirationDuration(Constants.GEOFENCE_EXPIRATION_MS)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setLoiteringDelay(Constants.GEOFENCE_LOITERING_DELAY_MS)
            .build()

        val initialTrigger = if (useInitialTrigger) GeofencingRequest.INITIAL_TRIGGER_ENTER else 0
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(initialTrigger)
            .addGeofence(geofence)
            .build()

        try {
            geofencingClient.addGeofences(request, geofencePendingIntent).await()
            Log.d(TAG, "Geofence registered for reminder ${reminder.id} (initialTrigger=$useInitialTrigger)")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException registering geofence", e)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register geofence for reminder ${reminder.id}", e)
        }
    }

    suspend fun registerAll(reminders: List<Reminder>) {
        if (!hasLocationPermission() || reminders.isEmpty()) return

        val (scheduled, nonScheduled) = reminders.partition { it.scheduledDateTime != null }

        registerBatch(nonScheduled, useInitialTrigger = true)
        registerBatch(scheduled, useInitialTrigger = false)
    }

    private suspend fun registerBatch(reminders: List<Reminder>, useInitialTrigger: Boolean) {
        if (reminders.isEmpty()) return

        reminders.chunked(100).forEach { batch ->
            val geofences = batch.map { reminder ->
                Geofence.Builder()
                    .setRequestId(reminder.id.toString())
                    .setCircularRegion(
                        reminder.latitude,
                        reminder.longitude,
                        reminder.radiusMeters
                    )
                    .setExpirationDuration(Constants.GEOFENCE_EXPIRATION_MS)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                    .setLoiteringDelay(Constants.GEOFENCE_LOITERING_DELAY_MS)
                    .build()
            }

            val initialTrigger = if (useInitialTrigger) GeofencingRequest.INITIAL_TRIGGER_ENTER else 0
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(initialTrigger)
                .addGeofences(geofences)
                .build()

            try {
                geofencingClient.addGeofences(request, geofencePendingIntent).await()
                Log.d(TAG, "Registered ${batch.size} geofences (initialTrigger=$useInitialTrigger)")
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException registering geofences", e)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to register geofences batch", e)
            }
        }
    }

    suspend fun removeGeofence(reminderId: Long) {
        try {
            geofencingClient.removeGeofences(listOf(reminderId.toString())).await()
            Log.d(TAG, "Geofence removed for reminder $reminderId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove geofence for reminder $reminderId", e)
        }
    }

    suspend fun removeAll() {
        try {
            geofencingClient.removeGeofences(geofencePendingIntent).await()
            Log.d(TAG, "All geofences removed")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove all geofences", e)
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val TAG = "GeofenceManager"
    }
}
