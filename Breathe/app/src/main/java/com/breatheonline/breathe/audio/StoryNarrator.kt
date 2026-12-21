package com.breatheonline.breathe.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Reads a bedtime story aloud, slowly and in a slightly lower voice. */
internal class StoryNarrator(private val context: Context) {

    private var tts: TextToSpeech? = null

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    fun speak(text: String, languageTag: String, speed: Float) {
        stop()
        _speaking.value = true
        val engine = tts
        if (engine != null) {
            start(engine, text, languageTag, speed)
        } else {
            tts = TextToSpeech(context) { status ->
                val ready = tts
                // Stop may have been tapped while the engine was starting
                if (status == TextToSpeech.SUCCESS && ready != null && _speaking.value) {
                    start(ready, text, languageTag, speed)
                } else {
                    _speaking.value = false
                }
            }
        }
    }

    private fun start(engine: TextToSpeech, text: String, languageTag: String, speed: Float) {
        engine.language = Locale.forLanguageTag(languageTag)
        engine.setSpeechRate(speed)
        engine.setPitch(0.9f)
        val parts = splitForSpeech(text, TextToSpeech.getMaxSpeechInputLength())
        val lastId = "part-${parts.lastIndex}"
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) { if (id == lastId) _speaking.value = false }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { _speaking.value = false }
        })
        parts.forEachIndexed { i, part ->
            engine.speak(part, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "part-$i")
        }
    }

    fun stop() {
        tts?.stop()
        _speaking.value = false
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        /** The engine rejects long texts, so cut at the end of a sentence where possible. */
        internal fun splitForSpeech(text: String, max: Int): List<String> {
            val parts = mutableListOf<String>()
            var rest = text.trim()
            while (rest.length > max) {
                val window = rest.substring(0, max)
                val sentence = window.lastIndexOfAny(charArrayOf('.', '!', '?', '\n'))
                val space = window.lastIndexOf(' ')
                val cut = when {
                    sentence > 0 -> sentence + 1
                    space > 0    -> space
                    else         -> max
                }
                parts += rest.substring(0, cut).trim()
                rest = rest.substring(cut).trim()
            }
            if (rest.isNotEmpty()) parts += rest
            return parts.filter { it.isNotEmpty() }
        }
    }
}
