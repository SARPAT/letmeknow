package com.patel.letmeknow.geofence

import android.util.Log
import com.patel.letmeknow.audio.TtsAudioPlayer
import com.patel.letmeknow.audio.VibrationHelper
import com.patel.letmeknow.data.repository.ReminderRepository
import com.patel.letmeknow.data.repository.TtsRepository
import com.patel.letmeknow.domain.model.ReminderStatus
import com.patel.letmeknow.util.Constants
import com.patel.letmeknow.util.DateTimeUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceTransitionHandler @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val ttsRepository: TtsRepository,
    private val ttsAudioPlayer: TtsAudioPlayer,
    private val vibrationHelper: VibrationHelper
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
                    return
                }
                if (!DateTimeUtil.isWithinScheduleWindow(scheduledTime)) {
                    Log.d(TAG, "Reminder $reminderId not within schedule window, stays active")
                    reminderRepository.updateStatus(reminderId, ReminderStatus.ACTIVE)
                    return
                }
            }

            // Get or synthesize audio
            val audioData = ttsAudioPlayer.getCachedAudio(reminderId)
                ?: ttsRepository.synthesizeSpeech(reminder.message, reminder.language).also {
                    ttsAudioPlayer.cacheAudio(reminderId, it)
                }

            // Vibrate twice
            vibrationHelper.vibrateTwice()

            // Wait for vibration to finish
            delay(Constants.VIBRATION_DELAY_MS)

            // Play audio
            ttsAudioPlayer.playAudio(audioData)

            // Mark as triggered
            reminderRepository.markTriggered(reminderId)
            Log.d(TAG, "Reminder $reminderId triggered successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to handle transition for reminder $reminderId", e)
            reminderRepository.updateStatus(reminderId, ReminderStatus.ACTIVE)
        } finally {
            mutex.unlock()
            processingLocks.remove(reminderId)
        }
    }

    companion object {
        private const val TAG = "GeofenceTransition"
    }
}
