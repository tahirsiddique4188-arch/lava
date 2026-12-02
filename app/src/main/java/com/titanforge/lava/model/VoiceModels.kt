package com.titanforge.lava.model

enum class VoiceLanguage(
    val code: String,
    val bcp47Tag: String,
    val displayName: String,
    val shortLabel: String
) {
    ENGLISH(
        code = "en",
        bcp47Tag = "en-US",
        displayName = "English",
        shortLabel = "EN"
    ),
    BENGALI(
        code = "bn",
        bcp47Tag = "bn-BD",
        displayName = "Bengali (বাংলা)",
        shortLabel = "BN"
    )
}

enum class LivePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED,
    ERROR
}

enum class SpeakerRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class TranscriptEntry(
    val id: String,
    val speaker: SpeakerRole,
    val text: String,
    val language: VoiceLanguage,
    val timestampLabel: String,
    val isPartial: Boolean = false
)

data class VoiceSettings(
    val pitch: Float = 1.0f,
    val speechRate: Float = 1.0f,
    val language: VoiceLanguage = VoiceLanguage.ENGLISH
)
