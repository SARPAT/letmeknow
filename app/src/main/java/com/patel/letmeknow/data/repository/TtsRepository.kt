package com.patel.letmeknow.data.repository

import com.patel.letmeknow.domain.model.Language

interface TtsRepository {
    suspend fun synthesizeSpeech(text: String, language: Language): ByteArray
}
