package com.japaneseenglishtravelhandbook.tts

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class SpeechSpeed(val rate: Float, val label: String) {
    NORMAL(1.0f, "1.0x"),
    SLOW(0.65f, "0.65x")
}

sealed interface TtsStatus {
    data object Initializing : TtsStatus
    data object Ready : TtsStatus
    data object MissingLanguageData : TtsStatus
    data object Unavailable : TtsStatus
}

class JapaneseTtsManager(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null

    private val _status = MutableStateFlow<TtsStatus>(TtsStatus.Initializing)
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private val _speed = MutableStateFlow(SpeechSpeed.NORMAL)
    val speed: StateFlow<SpeechSpeed> = _speed.asStateFlow()

    private val _speakingPhraseId = MutableStateFlow<Int?>(null)
    val speakingPhraseId: StateFlow<Int?> = _speakingPhraseId.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { initStatus ->
            if (initStatus != TextToSpeech.SUCCESS) {
                _status.value = TtsStatus.Unavailable
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            val result = engine.setLanguage(Locale.JAPAN)
            when (result) {
                TextToSpeech.LANG_MISSING_DATA -> _status.value = TtsStatus.MissingLanguageData
                TextToSpeech.LANG_NOT_SUPPORTED -> _status.value = TtsStatus.Unavailable
                else -> {
                    engine.setSpeechRate(_speed.value.rate)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speakingPhraseId.value = utteranceId?.toIntOrNull()
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_speakingPhraseId.value == utteranceId?.toIntOrNull()) {
                                _speakingPhraseId.value = null
                            }
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            if (_speakingPhraseId.value == utteranceId?.toIntOrNull()) {
                                _speakingPhraseId.value = null
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (_speakingPhraseId.value == utteranceId?.toIntOrNull()) {
                                _speakingPhraseId.value = null
                            }
                        }
                    })
                    _status.value = TtsStatus.Ready
                }
            }
        }
    }

    fun toggleSpeed() {
        val next = if (_speed.value == SpeechSpeed.NORMAL) SpeechSpeed.SLOW else SpeechSpeed.NORMAL
        _speed.value = next
        tts?.setSpeechRate(next.rate)
    }

    fun speak(phraseId: Int, text: String) {
        val engine = tts ?: return
        if (_status.value != TtsStatus.Ready) return

        if (_speakingPhraseId.value == phraseId) {
            stop()
            return
        }

        val cleanedText = text.replace(Regex("_+"), " ").trim()
        if (cleanedText.isEmpty()) return

        engine.setSpeechRate(_speed.value.rate)
        _speakingPhraseId.value = phraseId
        engine.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, null, phraseId.toString())
    }

    fun stop() {
        tts?.stop()
        _speakingPhraseId.value = null
    }

    fun createInstallVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _speakingPhraseId.value = null
    }
}
