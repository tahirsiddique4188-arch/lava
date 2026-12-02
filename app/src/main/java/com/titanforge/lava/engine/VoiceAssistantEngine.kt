package com.titanforge.lava.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.titanforge.lava.model.LivePhase
import com.titanforge.lava.model.SpeakerRole
import com.titanforge.lava.model.TranscriptEntry
import com.titanforge.lava.model.VoiceLanguage
import com.titanforge.lava.model.VoiceSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class VoiceAssistantEngine(
    private val context: Context,
    initialSettings: VoiceSettings,
    private val onTranscriptUpdated: (List<TranscriptEntry>) -> Unit,
    private val onPhaseChanged: (LivePhase, String) -> Unit,
    private val onRmsChanged: (Float) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var settings: VoiceSettings = initialSettings
    private var isCallActive: Boolean = false
    private var isMuted: Boolean = false
    private var isTtsReady: Boolean = false
    private var isListeningActive: Boolean = false
    private var pendingGreeting: Boolean = false

    private val entries = mutableListOf<TranscriptEntry>()
    private var activePartialId: String? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    init {
        initTextToSpeech()
        seedWelcomeCard()
    }

    fun updateSettings(newSettings: VoiceSettings) {
        val languageChanged = settings.language != newSettings.language
        settings = newSettings.copy(
            pitch = newSettings.pitch.coerceIn(0.5f, 2.0f),
            speechRate = newSettings.speechRate.coerceIn(0.5f, 2.0f)
        )
        applyTtsVoiceParameters()

        if (languageChanged && isCallActive && !isMuted) {
            stopListeningInternal()
            startListeningInternal()
        }
    }

    fun startLiveCall() {
        if (isCallActive) return
        isCallActive = true
        isMuted = false
        clearPartialEntry()

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onPhaseChanged(LivePhase.ERROR, "Speech recognition unavailable on device")
            appendEntry(
                speaker = SpeakerRole.SYSTEM,
                text = if (settings.language == VoiceLanguage.BENGALI) {
                    "এই ডিভাইসে স্পিচ রিকগনিশন উপলব্ধ নেই। দয়া করে Google Voice Typing সক্রিয় করুন।"
                } else {
                    "SpeechRecognizer is not available on this device. Ensure a speech service is enabled."
                },
                language = settings.language
            )
            return
        }

        val greeting = if (settings.language == VoiceLanguage.BENGALI) {
            "লাভা লাইভ কানেক্ট হয়েছে। বলুন, আমি শুনছি।"
        } else {
            "Lava live session connected. Go ahead, I am listening."
        }

        appendEntry(
            speaker = SpeakerRole.ASSISTANT,
            text = greeting,
            language = settings.language
        )

        if (isTtsReady) {
            speakText(greeting, thenListen = true)
        } else {
            pendingGreeting = true
            onPhaseChanged(
                LivePhase.LISTENING,
                if (settings.language == VoiceLanguage.BENGALI) "Listening (বাংলা)..." else "Listening (English)..."
            )
            startListeningInternal()
        }
    }

    fun stopLiveCall() {
        isCallActive = false
        isMuted = false
        pendingGreeting = false
        clearPartialEntry()
        stopListeningInternal()
        stopSpeakingInternal()
        onRmsChanged(0f)
        onPhaseChanged(LivePhase.IDLE, "Ready for live voice")
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (!isCallActive) return

        if (muted) {
            pendingGreeting = false
            clearPartialEntry()
            stopListeningInternal()
            stopSpeakingInternal()
            onRmsChanged(0f)
            onPhaseChanged(LivePhase.MUTED, "Microphone muted")
        } else {
            onPhaseChanged(
                LivePhase.LISTENING,
                if (settings.language == VoiceLanguage.BENGALI) "Listening (বাংলা)..." else "Listening (English)..."
            )
            startListeningInternal()
        }
    }

    fun destroy() {
        isCallActive = false
        pendingGreeting = false
        mainHandler.removeCallbacksAndMessages(null)
        stopListeningInternal()
        speechRecognizer?.destroy()
        speechRecognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun seedWelcomeCard() {
        val welcomeText = "Tap Start Live to speak in English or বাংলা (Bengali). Adjust voice pitch and speed anytime in Settings."
        entries.add(
            TranscriptEntry(
                id = UUID.randomUUID().toString(),
                speaker = SpeakerRole.SYSTEM,
                text = welcomeText,
                language = settings.language,
                timestampLabel = timeFormat.format(Date())
            )
        )
        onTranscriptUpdated(entries.toList())
        onPhaseChanged(LivePhase.IDLE, "Ready for live voice")
    }

    private fun appendEntry(
        speaker: SpeakerRole,
        text: String,
        language: VoiceLanguage,
        isPartial: Boolean = false
    ) {
        if (text.isBlank()) return
        entries.add(
            TranscriptEntry(
                id = UUID.randomUUID().toString(),
                speaker = speaker,
                text = text.trim(),
                language = language,
                timestampLabel = timeFormat.format(Date()),
                isPartial = isPartial
            )
        )
        onTranscriptUpdated(entries.toList())
    }

    private fun upsertPartialEntry(text: String, language: VoiceLanguage) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val existingId = activePartialId
        val existingIndex = if (existingId != null) {
            entries.indexOfFirst { it.id == existingId }
        } else {
            -1
        }

        if (existingIndex >= 0) {
            entries[existingIndex] = entries[existingIndex].copy(
                text = trimmed,
                language = language,
                timestampLabel = timeFormat.format(Date()),
                isPartial = true
            )
        } else {
            val newId = UUID.randomUUID().toString()
            activePartialId = newId
            entries.add(
                TranscriptEntry(
                    id = newId,
                    speaker = SpeakerRole.USER,
                    text = trimmed,
                    language = language,
                    timestampLabel = timeFormat.format(Date()),
                    isPartial = true
                )
            )
        }
        onTranscriptUpdated(entries.toList())
    }

    private fun clearPartialEntry() {
        val existingId = activePartialId ?: return
        activePartialId = null
        val removed = entries.removeAll { it.id == existingId }
        if (removed) {
            onTranscriptUpdated(entries.toList())
        }
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                applyTtsVoiceParameters()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            if (isCallActive && !isMuted) {
                                onPhaseChanged(LivePhase.SPEAKING, "Lava is speaking...")
                                onRmsChanged(0.65f)
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            onRmsChanged(0f)
                            if (isCallActive && !isMuted) {
                                startListeningInternal()
                            } else if (isCallActive && isMuted) {
                                onPhaseChanged(LivePhase.MUTED, "Microphone muted")
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            onRmsChanged(0f)
                            if (isCallActive && !isMuted) {
                                startListeningInternal()
                            }
                        }
                    }
                })

                if (pendingGreeting && isCallActive && !isMuted) {
                    pendingGreeting = false
                    val lastAssistant = entries.lastOrNull { it.speaker == SpeakerRole.ASSISTANT }?.text
                    if (!lastAssistant.isNullOrBlank()) {
                        speakText(lastAssistant, thenListen = true)
                    }
                }
            }
        }
    }

    private fun applyTtsVoiceParameters() {
        val engine = tts ?: return
        val targetLocale = when (settings.language) {
            VoiceLanguage.BENGALI -> {
                val bnBd = Locale("bn", "BD")
                val bnIn = Locale("bn", "IN")
                val availability = engine.isLanguageAvailable(bnBd)
                if (availability == TextToSpeech.LANG_AVAILABLE || availability == TextToSpeech.LANG_COUNTRY_AVAILABLE) {
                    bnBd
                } else {
                    bnIn
                }
            }
            VoiceLanguage.ENGLISH -> Locale.US
        }
        engine.language = targetLocale
        engine.setPitch(settings.pitch.coerceIn(0.5f, 2.0f))
        engine.setSpeechRate(settings.speechRate.coerceIn(0.5f, 2.0f))
    }

    private fun speakText(text: String, thenListen: Boolean) {
        if (!isCallActive || isMuted) return
        stopListeningInternal()
        applyTtsVoiceParameters()

        val engine = tts
        if (engine != null && isTtsReady) {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val utteranceId = "lava_utt_${UUID.randomUUID()}"
            onPhaseChanged(LivePhase.SPEAKING, "Lava is speaking...")
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } else if (thenListen) {
            startListeningInternal()
        }
    }

    private fun stopSpeakingInternal() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    private fun ensureSpeechRecognizer() {
        if (speechRecognizer != null) return
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                mainHandler.post {
                    if (isCallActive && !isMuted) {
                        onPhaseChanged(
                            LivePhase.LISTENING,
                            if (settings.language == VoiceLanguage.BENGALI) "Listening (বাংলা)..." else "Listening (English)..."
                        )
                    }
                }
            }

            override fun onBeginningOfSpeech() {
                mainHandler.post {
                    if (isCallActive && !isMuted) {
                        onPhaseChanged(
                            LivePhase.LISTENING,
                            if (settings.language == VoiceLanguage.BENGALI) "Hearing you (বাংলা)..." else "Hearing you..."
                        )
                    }
                }
            }

            override fun onRmsChanged(rmsdB: Float) {
                mainHandler.post {
                    if (isCallActive && !isMuted) {
                        val normalized = ((rmsdB + 2f) / 10f).coerceIn(0f, 1f)
                        onRmsChanged(normalized)
                    }
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                mainHandler.post {
                    isListeningActive = false
                    onRmsChanged(0.15f)
                    if (isCallActive && !isMuted) {
                        onPhaseChanged(LivePhase.THINKING, "Processing...")
                    }
                }
            }

            override fun onError(error: Int) {
                mainHandler.post {
                    isListeningActive = false
                    clearPartialEntry()
                    onRmsChanged(0f)
                    if (!isCallActive || isMuted) return@post

                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            scheduleRestartListening(250L)
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            scheduleRestartListening(500L)
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            onPhaseChanged(LivePhase.ERROR, "Microphone permission required")
                        }
                        else -> {
                            scheduleRestartListening(600L)
                        }
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                mainHandler.post {
                    isListeningActive = false
                    clearPartialEntry()
                    onRmsChanged(0f)
                    if (!isCallActive || isMuted) return@post

                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                    if (spokenText.isEmpty()) {
                        scheduleRestartListening(250L)
                        return@post
                    }

                    appendEntry(
                        speaker = SpeakerRole.USER,
                        text = spokenText,
                        language = settings.language,
                        isPartial = false
                    )

                    onPhaseChanged(LivePhase.THINKING, "Thinking...")
                    val reply = generateAssistantReply(spokenText, settings.language)
                    appendEntry(
                        speaker = SpeakerRole.ASSISTANT,
                        text = reply,
                        language = settings.language,
                        isPartial = false
                    )
                    speakText(reply, thenListen = true)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                mainHandler.post {
                    if (!isCallActive || isMuted) return@post
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partialText = matches?.firstOrNull()?.trim().orEmpty()
                    if (partialText.isNotEmpty()) {
                        upsertPartialEntry(partialText, settings.language)
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        speechRecognizer = recognizer
    }

    private fun startListeningInternal() {
        if (!isCallActive || isMuted || isListeningActive) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onPhaseChanged(LivePhase.ERROR, "Speech recognition unavailable")
            return
        }

        ensureSpeechRecognizer()
        val recognizer = speechRecognizer ?: return

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settings.language.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, settings.language.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        try {
            isListeningActive = true
            onPhaseChanged(
                LivePhase.LISTENING,
                if (settings.language == VoiceLanguage.BENGALI) "Listening (বাংলা)..." else "Listening (English)..."
            )
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListeningActive = false
            scheduleRestartListening(500L)
        }
    }

    private fun stopListeningInternal() {
        isListeningActive = false
        mainHandler.removeCallbacksAndMessages(null)
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun scheduleRestartListening(delayMs: Long) {
        if (!isCallActive || isMuted) return
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (isCallActive && !isMuted) {
                startListeningInternal()
            }
        }, delayMs)
    }

    private fun generateAssistantReply(userText: String, language: VoiceLanguage): String {
        val lower = userText.lowercase(Locale.getDefault())
        return if (language == VoiceLanguage.BENGALI) {
            when {
                lower.contains("সময়") || lower.contains("time") -> {
                    "এখন সময় ${timeFormat.format(Date())}।"
                }
                lower.contains("নাম") || lower.contains("কে তুমি") || lower.contains("who are you") -> {
                    "আমি লাভা, আপনার লাইভ ভয়েস অ্যাসিস্ট্যান্ট।"
                }
                lower.contains("হ্যালো") || lower.contains("নমস্কার") || lower.contains("hi") || lower.contains("hello") -> {
                    "নমস্কার! আমি শুনছি, বলুন কীভাবে সাহায্য করতে পারি?"
                }
                else -> {
                    "আপনি বলেছেন: \"$userText\"। আমি ঠিক বুঝতে পেরেছি, আর কী জানতে চান?"
                }
            }
        } else {
            when {
                lower.contains("time") -> {
                    "The current time is ${timeFormat.format(Date())}."
                }
                lower.contains("who are you") || lower.contains("your name") -> {
                    "I am Lava, your live voice assistant."
                }
                lower.contains("hello") || lower.contains("hi") || lower.contains("hey") -> {
                    "Hey there! I am listening—what would you like to talk about?"
                }
                else -> {
                    "I heard you say: \"$userText\". What else would you like to explore?"
                }
            }
        }
    }
}
