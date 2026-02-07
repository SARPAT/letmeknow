package com.patel.letmeknow.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TtsResponse(
    @SerializedName("request_id")
    val requestId: String,
    @SerializedName("audios")
    val audios: List<String>
)
