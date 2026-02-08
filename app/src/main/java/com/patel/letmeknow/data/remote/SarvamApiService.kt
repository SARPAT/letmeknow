package com.patel.letmeknow.data.remote

import com.patel.letmeknow.data.remote.dto.TranslateRequest
import com.patel.letmeknow.data.remote.dto.TranslateResponse
import com.patel.letmeknow.data.remote.dto.TtsRequest
import com.patel.letmeknow.data.remote.dto.TtsResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface SarvamApiService {
    @POST("text-to-speech")
    suspend fun textToSpeech(@Body request: TtsRequest): TtsResponse

    @POST("translate")
    suspend fun translate(@Body request: TranslateRequest): TranslateResponse
}
