package com.patel.letmeknow.util

object Constants {
    const val SARVAM_BASE_URL = "https://api.sarvam.ai/"
    const val SARVAM_TTS_ENDPOINT = "text-to-speech"

    const val MIN_RADIUS_METERS = 3f
    const val MAX_RADIUS_METERS = 50f
    const val DEFAULT_RADIUS_METERS = 10f

    const val MAX_MESSAGE_LENGTH = 2500
    const val MAX_TRANSLATE_LENGTH = 1000

    const val TTS_MODEL = "bulbul:v3"
    const val TTS_SPEAKER = "shubh"
    const val TTS_PACE = 1.0
    const val TTS_SAMPLE_RATE = 22050

    val VIBRATION_PATTERN = longArrayOf(0, 300, 200, 300)
    const val VIBRATION_DELAY_MS = 800L

    const val GEOFENCE_EXPIRATION_MS = -1L // Never expire
    const val GEOFENCE_LOITERING_DELAY_MS = 0
    const val SCHEDULE_WINDOW_MINUTES = 15

    const val NOTIFICATION_CHANNEL_ID = "letmeknow_service"
    const val NOTIFICATION_CHANNEL_NAME = "LetMeKnow Service"
    const val NOTIFICATION_ID = 1001

    const val DATABASE_NAME = "letmeknow_db"
}
