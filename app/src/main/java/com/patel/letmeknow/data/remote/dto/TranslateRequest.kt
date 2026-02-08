package com.patel.letmeknow.data.remote.dto

data class TranslateRequest(
    val input: String,
    val source_language_code: String,
    val target_language_code: String,
    val model: String = "mayura:v1"
)
