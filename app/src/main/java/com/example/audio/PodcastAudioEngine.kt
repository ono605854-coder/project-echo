package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.model.ScriptTurn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class AudioPlaybackState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTurnIndex: Int = 0,
    val activeSpeaker: String = "HOST_A",
    val playbackSpeed: Float = 1.0f,
    val hostAVoiceLabel: String = "Warm Educator Voice",
    val hostBVoiceLabel: String = "Curious Explorer Voice",
    val error: String? = null,
    val exportedFilePath: String? = null
)

class PodcastAudioEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var turns: List<ScriptTurn> = emptyList()
    private var hostAVoice: Voice? = null
    private var hostBVoice: Voice? = null
    private var currentLocale: Locale = Locale.US

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureVoicesForLanguage("English")
                attachListener()
                _state.value = _state.value.copy(isReady = true, error = null)
            } else {
                _state.value = _state.value.copy(
                    isReady = false,
                    error = "Device text-to-speech engine is unavailable. You can still read the synchronized transcript."
                )
            }
        }
    }

    private fun attachListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val idx = utteranceId?.removePrefix("turn_")?.toIntOrNull() ?: return
                val speaker = turns.getOrNull(idx)?.speaker ?: "HOST_A"
                _state.value = _state.value.copy(
                    isPlaying = true,
                    currentTurnIndex = idx,
                    activeSpeaker = speaker
                )
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == "export_full") {
                    return
                }
                val idx = utteranceId?.removePrefix("turn_")?.toIntOrNull() ?: return
                val next = idx + 1
                if (_state.value.isPlaying && next < turns.size) {
                    speakTurn(next)
                } else if (next >= turns.size) {
                    _state.value = _state.value.copy(isPlaying = false, currentTurnIndex = 0)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    error = "Speech synthesis encountered an audio error on this device."
                )
            }
        })
    }

    fun configureVoicesForLanguage(languageName: String) {
        val engine = tts ?: return
        val locale = when (languageName.lowercase()) {
            "hindi" -> Locale.forLanguageTag("hi-IN")
            "marathi" -> Locale.forLanguageTag("mr-IN")
            "spanish" -> Locale.forLanguageTag("es-ES")
            "french" -> Locale.forLanguageTag("fr-FR")
            "arabic" -> Locale.forLanguageTag("ar-SA")
            "german" -> Locale.forLanguageTag("de-DE")
            else -> Locale.US
        }
        currentLocale = locale
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
            currentLocale = Locale.US
        }

        val matchingVoices = try {
            engine.voices
                ?.filter { it.locale.language == currentLocale.language && !it.isNetworkConnectionRequired }
                ?.sortedBy { it.name }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        hostAVoice = matchingVoices.firstOrNull()
        hostBVoice = matchingVoices.getOrNull(1) ?: matchingVoices.firstOrNull()

        _state.value = _state.value.copy(
            hostAVoiceLabel = hostAVoice?.name?.substringAfterLast('-')?.replace('_', ' ')
                ?.replaceFirstChar { it.uppercase() } ?: "Educator (Pitch 0.94x)",
            hostBVoiceLabel = hostBVoice?.name?.substringAfterLast('-')?.replace('_', ' ')
                ?.replaceFirstChar { it.uppercase() } ?: "Explorer (Pitch 1.14x)"
        )
    }

    fun loadScript(scriptTurns: List<ScriptTurn>, languageName: String) {
        if (turns != scriptTurns) {
            stop()
            turns = scriptTurns
            _state.value = _state.value.copy(
                currentTurnIndex = 0,
                activeSpeaker = scriptTurns.firstOrNull()?.speaker ?: "HOST_A",
                error = null
            )
        }
        if (_state.value.isReady) {
            configureVoicesForLanguage(languageName)
        }
    }

    fun playFrom(index: Int = _state.value.currentTurnIndex) {
        if (turns.isEmpty()) return
        if (!_state.value.isReady) {
            _state.value = _state.value.copy(error = "Audio engine is still initializing.")
            return
        }
        val safeIdx = index.coerceIn(0, turns.lastIndex)
        _state.value = _state.value.copy(isPlaying = true, currentTurnIndex = safeIdx, error = null)
        speakTurn(safeIdx)
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) {
            pause()
        } else {
            playFrom(_state.value.currentTurnIndex)
        }
    }

    fun pause() {
        tts?.stop()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun stop() {
        tts?.stop()
        _state.value = _state.value.copy(isPlaying = false, currentTurnIndex = 0)
    }

    fun skipNext() {
        if (turns.isEmpty()) return
        val next = (_state.value.currentTurnIndex + 1).coerceAtMost(turns.lastIndex)
        if (_state.value.isPlaying) playFrom(next)
        else _state.value = _state.value.copy(
            currentTurnIndex = next,
            activeSpeaker = turns[next].speaker
        )
    }

    fun skipPrevious() {
        if (turns.isEmpty()) return
        val prev = (_state.value.currentTurnIndex - 1).coerceAtLeast(0)
        if (_state.value.isPlaying) playFrom(prev)
        else _state.value = _state.value.copy(
            currentTurnIndex = prev,
            activeSpeaker = turns[prev].speaker
        )
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = safe)
        if (_state.value.isPlaying) {
            speakTurn(_state.value.currentTurnIndex)
        }
    }

    private fun speakTurn(index: Int) {
        val engine = tts ?: return
        val turn = turns.getOrNull(index) ?: return
        val isHostA = turn.speaker != "HOST_B"
        val voice = if (isHostA) hostAVoice else hostBVoice
        if (voice != null) {
            try { engine.voice = voice } catch (_: Exception) { /* keep default */ }
        }
        val basePitch = if (isHostA) 0.94f else 1.14f
        val baseRate = (if (isHostA) 0.98f else 1.05f) * _state.value.playbackSpeed
        engine.setPitch(basePitch)
        engine.setSpeechRate(baseRate.coerceIn(0.6f, 2.2f))

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "turn_$index")
        }
        engine.speak(turn.text, TextToSpeech.QUEUE_FLUSH, params, "turn_$index")
    }

    fun synthesizeScriptToFile(episodeTitle: String): File? {
        val engine = tts ?: return null
        if (turns.isEmpty() || !_state.value.isReady) return null
        val safeName = episodeTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "echo_episode" }
        val file = File(context.cacheDir, "${safeName}_podcast.wav")
        val combined = turns.joinToString("\n\n") { t ->
            "${if (t.speaker == "HOST_B") "Kai" else "Dr. Nova"}: ${t.text}"
        }
        val params = Bundle()
        val result = engine.synthesizeToFile(combined.take(3900), params, file, "export_full")
        return if (result == TextToSpeech.SUCCESS) {
            _state.value = _state.value.copy(exportedFilePath = file.absolutePath)
            file
        } else null
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
