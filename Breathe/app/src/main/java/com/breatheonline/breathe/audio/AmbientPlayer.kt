package com.breatheonline.breathe.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.VolumeShaper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Loops one ambient sound. A singleton, so it keeps playing while the user changes screens. */
@Singleton
class AmbientPlayer @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(AudioManager::class.java)

    private val _active = MutableStateFlow<AmbientSound?>(null)
    val active: StateFlow<AmbientSound?> = _active.asStateFlow()

    private var track: AudioTrack? = null
    private var loading: Job? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    // A phone call or another player takes over: stop instead of playing on top of it
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stop()
        }
        .build()

    fun toggle(sound: AmbientSound) {
        if (_active.value == sound) stop() else play(sound)
    }

    private fun play(sound: AmbientSound) {
        stop()
        if (audioManager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        _active.value = sound
        loading = scope.launch {
            val samples = withContext(Dispatchers.Default) { AmbientSynth.generate(sound) }
            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(AmbientSynth.SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
                .build()
                .apply {
                    write(samples, 0, samples.size)
                    setLoopPoints(0, samples.size, -1)
                    setVolume(VOLUME)
                    createVolumeShaper(FADE_IN).apply(VolumeShaper.Operation.PLAY)
                    play()
                }
        }
    }

    fun stop() {
        loading?.cancel()
        track?.release()
        track = null
        if (_active.value != null) audioManager.abandonAudioFocusRequest(focus)
        _active.value = null
    }

    private companion object {
        /** Quiet enough to sit under the voice guidance. */
        const val VOLUME = 0.35f

        val FADE_IN: VolumeShaper.Configuration = VolumeShaper.Configuration.Builder()
            .setDuration(1_200)
            .setCurve(floatArrayOf(0f, 1f), floatArrayOf(0f, 1f))
            .build()
    }
}
