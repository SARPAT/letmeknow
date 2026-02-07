package com.patel.letmeknow.domain.model

enum class Language(
    val code: String,
    val displayName: String,
    val nativeName: String
) {
    ENGLISH("en-IN", "English", "English"),
    HINDI("hi-IN", "Hindi", "\u0939\u093F\u0928\u094D\u0926\u0940"),
    BENGALI("bn-IN", "Bengali", "\u09AC\u09BE\u0982\u09B2\u09BE"),
    TAMIL("ta-IN", "Tamil", "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD"),
    TELUGU("te-IN", "Telugu", "\u0C24\u0C46\u0C32\u0C41\u0C17\u0C41"),
    GUJARATI("gu-IN", "Gujarati", "\u0A97\u0AC1\u0A9C\u0AB0\u0ABE\u0AA4\u0AC0"),
    KANNADA("kn-IN", "Kannada", "\u0C95\u0CA8\u0CCD\u0CA8\u0CA1"),
    MALAYALAM("ml-IN", "Malayalam", "\u0D2E\u0D32\u0D2F\u0D3E\u0D33\u0D02"),
    MARATHI("mr-IN", "Marathi", "\u092E\u0930\u093E\u0920\u0940"),
    PUNJABI("pa-IN", "Punjabi", "\u0A2A\u0A70\u0A1C\u0A3E\u0A2C\u0A40"),
    ODIA("od-IN", "Odia", "\u0B13\u0B21\u0B3F\u0B06");

    companion object {
        fun fromCode(code: String): Language =
            entries.find { it.code == code } ?: ENGLISH
    }
}
