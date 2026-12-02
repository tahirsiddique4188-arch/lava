package com.titanforge.lava.prefs

import android.content.Context
import android.content.SharedPreferences
import com.titanforge.lava.model.VoiceLanguage
import com.titanforge.lava.model.VoiceSettings

class VoicePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): VoiceSettings {
        val pitch = prefs.getFloat(KEY_PITCH, DEFAULT_PITCH).coerceIn(0.5f, 2.0f)
        val rate = prefs.getFloat(KEY_SPEECH_RATE, DEFAULT_SPEECH_RATE).coerceIn(0.5f, 2.0f)
        val langCode = prefs.getString(KEY_LANGUAGE, VoiceLanguage.ENGLISH.code)
        val language = VoiceLanguage.entries.firstOrNull { it.code == langCode } ?: VoiceLanguage.ENGLISH
        return VoiceSettings(
            pitch = pitch,
            speechRate = rate,
            language = language
        )
    }

    fun saveSettings(settings: VoiceSettings) {
        prefs.edit()
            .putFloat(KEY_PITCH, settings.pitch.coerceIn(0.5f, 2.0f))
            .putFloat(KEY_SPEECH_RATE, settings.speechRate.coerceIn(0.5f, 2.0f))
            .putString(KEY_LANGUAGE, settings.language.code)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "lava_voice_prefs"
        private const val KEY_PITCH = "voice_pitch"
        private const val KEY_SPEECH_RATE = "voice_speech_rate"
        private const val KEY_LANGUAGE = "voice_language"
        private const val DEFAULT_PITCH = 1.0f
        private const val DEFAULT_SPEECH_RATE = 1.0f
    }
}
