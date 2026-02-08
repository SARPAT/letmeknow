package com.patel.letmeknow.data.repository

import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import com.patel.letmeknow.data.remote.SarvamApiService
import com.patel.letmeknow.data.remote.dto.SarvamErrorResponse
import com.patel.letmeknow.data.remote.dto.TranslateRequest
import com.patel.letmeknow.data.remote.dto.TtsRequest
import com.patel.letmeknow.domain.model.Language
import com.patel.letmeknow.util.Constants
import retrofit2.HttpException
import javax.inject.Inject

open class SarvamApiException(
    val httpCode: Int,
    val apiMessage: String?,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class TranslationException(
    httpCode: Int,
    apiMessage: String?,
    message: String,
    cause: Throwable? = null
) : SarvamApiException(httpCode, apiMessage, message, cause)

class TtsException(
    httpCode: Int,
    apiMessage: String?,
    message: String,
    cause: Throwable? = null
) : SarvamApiException(httpCode, apiMessage, message, cause)

class TtsRepositoryImpl @Inject constructor(
    private val sarvamApiService: SarvamApiService
) : TtsRepository {

    override suspend fun synthesizeSpeech(text: String, language: Language): ByteArray {
        val ttsText = if (language != Language.ENGLISH) {
            try {
                val inputText = if (text.length > Constants.MAX_TRANSLATE_LENGTH) {
                    Log.w(TAG, "Truncating text from ${text.length} to ${Constants.MAX_TRANSLATE_LENGTH} chars for translation")
                    text.take(Constants.MAX_TRANSLATE_LENGTH)
                } else {
                    text
                }
                sarvamApiService.translate(
                    TranslateRequest(
                        input = inputText,
                        source_language_code = "auto",
                        target_language_code = language.code
                    )
                ).translated_text
            } catch (e: HttpException) {
                val (code, apiMsg) = extractApiError(e)
                throw TranslationException(
                    httpCode = code,
                    apiMessage = apiMsg,
                    message = "Translation to ${language.displayName} failed: HTTP $code — $apiMsg",
                    cause = e
                )
            } catch (e: SarvamApiException) {
                throw e
            } catch (e: Exception) {
                throw TranslationException(
                    httpCode = 0,
                    apiMessage = e.message,
                    message = "Translation to ${language.displayName} failed: ${e.message}",
                    cause = e
                )
            }
        } else {
            text
        }

        try {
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
        } catch (e: HttpException) {
            val (code, apiMsg) = extractApiError(e)
            throw TtsException(
                httpCode = code,
                apiMessage = apiMsg,
                message = "TTS failed: HTTP $code — $apiMsg",
                cause = e
            )
        } catch (e: SarvamApiException) {
            throw e
        } catch (e: Exception) {
            throw TtsException(
                httpCode = 0,
                apiMessage = e.message,
                message = "TTS failed: ${e.message}",
                cause = e
            )
        }
    }

    private fun extractApiError(e: HttpException): Pair<Int, String?> {
        val code = e.code()
        val errorBody = try {
            e.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        Log.e(TAG, "HTTP $code error body: $errorBody")

        val apiMessage = try {
            errorBody?.let { Gson().fromJson(it, SarvamErrorResponse::class.java)?.message }
        } catch (_: Exception) {
            errorBody
        }
        return Pair(code, apiMessage)
    }

    companion object {
        private const val TAG = "TtsRepository"
    }
}
