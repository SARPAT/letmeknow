package com.patel.letmeknow.data.repository

import android.util.Base64
import com.patel.letmeknow.data.remote.SarvamApiService
import com.patel.letmeknow.data.remote.dto.TtsRequest
import com.patel.letmeknow.domain.model.Language
import com.patel.letmeknow.util.Constants
import javax.inject.Inject

class TtsRepositoryImpl @Inject constructor(
    private val sarvamApiService: SarvamApiService
) : TtsRepository {

    override suspend fun synthesizeSpeech(text: String, language: Language): ByteArray {
        val request = TtsRequest(
            text = text,
            targetLanguageCode = language.code,
            speaker = Constants.TTS_SPEAKER,
            model = Constants.TTS_MODEL,
            pace = Constants.TTS_PACE,
            speechSampleRate = Constants.TTS_SAMPLE_RATE
        )
        val response = sarvamApiService.textToSpeech(request)
        val base64Audio = response.audios.firstOrNull()
            ?: throw IllegalStateException("No audio in TTS response")
        return Base64.decode(base64Audio, Base64.DEFAULT)
    }
}
