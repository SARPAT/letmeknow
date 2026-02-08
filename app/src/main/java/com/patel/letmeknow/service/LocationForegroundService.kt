package com.patel.letmeknow.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.patel.letmeknow.MainActivity
import com.patel.letmeknow.R
import com.patel.letmeknow.audio.TtsAudioPlayer
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.domain.model.ReminderStatus
import com.patel.letmeknow.geofence.GeofenceManager
import com.patel.letmeknow.geofence.GeofenceTransitionHandler
import com.patel.letmeknow.util.Constants
import com.patel.letmeknow.util.DateTimeUtil
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@AndroidEntryPoint
class LocationForegroundService : Service() {

    @Inject
    lateinit var reminderRepository: ReminderRepository

    @Inject
    lateinit var geofenceManager: GeofenceManager

    @Inject
    lateinit var geofenceTransitionHandler: GeofenceTransitionHandler

    @Inject
    lateinit var ttsAudioPlayer: TtsAudioPlayer

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var scheduleCheckerJob: Job? = null
    private var monitorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }

        // Cancel previous jobs to avoid duplicate loops on re-onStartCommand
        monitorJob?.cancel()
        scheduleCheckerJob?.cancel()

        monitorJob = serviceScope.launch {
            val activeReminders = reminderRepository.getActiveReminders().first()

            if (activeReminders.isEmpty()) {
                Log.d(TAG, "No active reminders, stopping service")
                stopSelf()
                return@launch
            }

            startForeground(Constants.NOTIFICATION_ID, createNotification(activeReminders.size))
            geofenceManager.registerAll(activeReminders)
            Log.d(TAG, "Monitoring ${activeReminders.size} reminder(s)")

            // Start periodic schedule checker
            startScheduleChecker()

            // Keep monitoring count updated
            reminderRepository.getActiveReminderCount().collect { count ->
                if (count == 0) {
                    Log.d(TAG, "No more active reminders, stopping service")
                    scheduleCheckerJob?.cancel()
                    stopSelf()
                } else {
                    val notification = createNotification(count)
                    val nm = getSystemService(NotificationManager::class.java)
                    nm.notify(Constants.NOTIFICATION_ID, notification)
                }
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startScheduleChecker() {
        scheduleCheckerJob?.cancel()
        scheduleCheckerJob = serviceScope.launch {
            while (true) {
                delay(SCHEDULE_CHECK_INTERVAL_MS)
                val hasScheduled = checkScheduledReminders()
                if (!hasScheduled) {
                    Log.d(TAG, "No scheduled reminders remaining, stopping checker")
                    break
                }
            }
        }
    }

    /** @return true if there are still scheduled reminders to monitor */
    @SuppressLint("MissingPermission")
    private suspend fun checkScheduledReminders(): Boolean {
        try {
            val scheduledReminders = reminderRepository.getScheduledActiveReminders()
            if (scheduledReminders.isEmpty()) return false

            val location: Location? = try {
                fusedLocationClient.lastLocation.await()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to get last location", e)
                null
            }

            if (location == null) {
                Log.d(TAG, "Location unavailable, skipping proximity checks")
            }

            for (reminder in scheduledReminders) {
                val scheduledTime = reminder.scheduledDateTime ?: continue

                if (DateTimeUtil.isExpired(scheduledTime)) {
                    Log.d(TAG, "Reminder ${reminder.id} expired, marking EXPIRED")
                    reminderRepository.updateStatus(reminder.id, ReminderStatus.EXPIRED)
                    geofenceManager.removeGeofence(reminder.id)
                    ttsAudioPlayer.clearCache(reminder.id)
                    continue
                }

                // ACTIVE reminders already had proximity confirmed at entry time.
                // Trigger based on time alone — no fresh location check needed.
                if (reminder.status == ReminderStatus.ACTIVE && DateTimeUtil.hasTimeArrived(scheduledTime)) {
                    Log.d(TAG, "Reminder ${reminder.id} ACTIVE and time arrived, triggering")
                    geofenceTransitionHandler.handleTransition(reminder.id.toString())
                    continue
                }

                // PENDING reminders need a proximity check to confirm they're in zone
                if (location != null) {
                    val results = FloatArray(1)
                    Location.distanceBetween(
                        location.latitude, location.longitude,
                        reminder.latitude, reminder.longitude,
                        results
                    )
                    val distanceMeters = results[0]

                    if (distanceMeters <= reminder.radiusMeters) {
                        if (reminder.status == ReminderStatus.PENDING) {
                            Log.d(TAG, "Reminder ${reminder.id} in proximity, marking ACTIVE")
                            reminderRepository.markActivated(reminder.id)
                        }

                        if (DateTimeUtil.hasTimeArrived(scheduledTime)) {
                            Log.d(TAG, "Reminder ${reminder.id} in range and time arrived, triggering")
                            geofenceTransitionHandler.handleTransition(reminder.id.toString())
                        }
                    }
                }
            }
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Schedule check failed", e)
            return true
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            Constants.NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Location monitoring for reminders"
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun createNotification(reminderCount: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LocationForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setContentTitle("LetMeKnow Active")
            .setContentText("Monitoring $reminderCount location reminder(s)")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    companion object {
        private const val TAG = "LocationService"
        private const val ACTION_STOP = "com.patel.letmeknow.STOP_SERVICE"
        private const val SCHEDULE_CHECK_INTERVAL_MS = 30_000L

        fun start(context: Context) {
            val intent = Intent(context, LocationForegroundService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
