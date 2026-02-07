package com.patel.letmeknow.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TtsRequest(
    @SerializedName("text")
    val text: String,
    @SerializedName("target_language_code")
    val targetLanguageCode: String,
    @SerializedName("speaker")
    val speaker: String,
    @SerializedName("model")
    val model: String,
    @SerializedName("pace")
    val pace: Double,
    @SerializedName("speech_sample_rate")
    val speechSampleRate: Int
)
