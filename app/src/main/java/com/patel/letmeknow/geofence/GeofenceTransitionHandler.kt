package com.patel.letmeknow.geofence

import android.util.Log
import com.patel.letmeknow.audio.TtsAudioPlayer
import com.patel.letmeknow.audio.VibrationHelper
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.data.repository.SarvamApiException
import com.patel.letmeknow.data.repository.TtsRepository
import com.patel.letmeknow.domain.model.ReminderStatus
import com.patel.letmeknow.util.Constants
import com.patel.letmeknow.util.DateTimeUtil
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceTransitionHandler @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val ttsRepository: TtsRepository,
    private val ttsAudioPlayer: TtsAudioPlayer,
    private val vibrationHelper: VibrationHelper,
    private val geofenceManager: GeofenceManager
) {
    private val processingLocks = ConcurrentHashMap<Long, Mutex>()

    suspend fun handleTransition(geofenceRequestId: String) {
        val reminderId = geofenceRequestId.toLongOrNull() ?: run {
            Log.w(TAG, "Invalid geofence request ID: $geofenceRequestId")
            return
        }

        val mutex = processingLocks.getOrPut(reminderId) { Mutex() }
        if (!mutex.tryLock()) {
            Log.d(TAG, "Reminder $reminderId already being processed, skipping")
            return
        }

        try {
            // Re-read status under lock to avoid race with concurrent callers
            val reminder = reminderRepository.getReminderById(reminderId) ?: run {
                Log.w(TAG, "Reminder not found for ID: $reminderId")
                return
            }

            if (reminder.status != ReminderStatus.PENDING && reminder.status != ReminderStatus.ACTIVE) {
                Log.d(TAG, "Skipping reminder $reminderId - status is ${reminder.status}")
                return
            }

            // Check scheduled date/time if set
            reminder.scheduledDateTime?.let { scheduledTime ->
                if (DateTimeUtil.isExpired(scheduledTime)) {
                    Log.d(TAG, "Reminder $reminderId has expired")
                    reminderRepository.updateStatus(reminderId, ReminderStatus.EXPIRED)
                    geofenceManager.removeGeofence(reminderId)
                    ttsAudioPlayer.clearCache(reminderId)
                    return
                }
                if (!DateTimeUtil.hasTimeArrived(scheduledTime)) {
                    // Scheduled time is still in the future — mark ACTIVE (user is in zone)
                    // and let the schedule checker trigger when the time actually arrives
                    if (reminder.status == ReminderStatus.PENDING) {
                        Log.d(TAG, "Reminder $reminderId in zone before scheduled time, marking ACTIVE")
                        reminderRepository.markActivated(reminderId)
                    }
                    return
                }
                Log.d(TAG, "Reminder $reminderId scheduled time arrived, triggering")
                // Fall through to trigger
            }

            // Get or synthesize audio (can fail on network error)
            val audioData = ttsAudioPlayer.getCachedAudio(reminderId)
                ?: ttsRepository.synthesizeSpeech(reminder.message, reminder.language).also {
                    ttsAudioPlayer.cacheAudio(reminderId, it)
                }

            // TTS succeeded — clear any previous error and mark triggered before side effects
            reminderRepository.updateError(reminderId, null)
            reminderRepository.markTriggered(reminderId)

            // Once triggered, vibration + audio must complete even if parent coroutine
            // is cancelled (e.g. service stopping because active reminder count dropped to 0)
            withContext(NonCancellable) {
                vibrationHelper.vibrateTwice()
                delay(Constants.VIBRATION_DELAY_MS)
                ttsAudioPlayer.playAudio(audioData)
            }

            Log.d(TAG, "Reminder $reminderId triggered successfully")
        } catch (e: SarvamApiException) {
            Log.e(TAG, "${e.javaClass.simpleName} for reminder $reminderId: HTTP ${e.httpCode} — ${e.apiMessage}", e)
            val label = when {
                e.httpCode == 403 -> "Invalid API Key"
                e.httpCode == 422 -> "Validation Error"
                e.httpCode == 429 -> "Rate Limited"
                e.httpCode in 500..599 -> "Server Error"
                else -> "Network Error"
            }
            reminderRepository.updateError(reminderId, label)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to handle transition for reminder $reminderId", e)
            val label = when (e) {
                is SocketTimeoutException -> "Timeout"
                is IOException -> "Network Error"
                else -> "Error: ${e.message?.take(30) ?: "Unknown"}"
            }
            reminderRepository.updateError(reminderId, label)
        } finally {
            mutex.unlock()
            processingLocks.remove(reminderId)
        }
    }

    companion object {
        private const val TAG = "GeofenceTransition"
    }
}
