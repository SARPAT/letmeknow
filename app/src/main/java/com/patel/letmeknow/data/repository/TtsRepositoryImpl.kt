package com.patel.letmeknow.data.repository

import android.util.Base64
import com.patel.letmeknow.data.remote.SarvamApiService
import com.patel.letmeknow.data.remote.dto.TranslateRequest
import com.patel.letmeknow.data.remote.dto.TtsRequest
import com.patel.letmeknow.domain.model.Language
import com.patel.letmeknow.util.Constants
import javax.inject.Inject

class TranslationException(message: String, cause: Throwable) : Exception(message, cause)

class TtsRepositoryImpl @Inject constructor(
    private val sarvamApiService: SarvamApiService
) : TtsRepository {

    override suspend fun synthesizeSpeech(text: String, language: Language): ByteArray {
        val ttsText = if (language != Language.ENGLISH) {
            try {
                sarvamApiService.translate(
                    TranslateRequest(
                        input = text,
                        source_language_code = "auto",
                        target_language_code = language.code
                    )
                ).translated_text
            } catch (e: Exception) {
                throw TranslationException("Translation to ${language.displayName} failed", e)
            }
        } else {
            text
        }

        val request = TtsRequest(
            text = ttsText,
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
