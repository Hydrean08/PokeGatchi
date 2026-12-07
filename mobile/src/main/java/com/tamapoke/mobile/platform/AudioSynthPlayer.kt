package com.tamapoke.mobile.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors

class AudioSynthPlayer {
    private val executor = Executors.newSingleThreadExecutor()
    private var track: AudioTrack? = null

    fun play(samples: ShortArray?) {
        if (executor.isShutdown || samples == null || samples.isEmpty()) return
        executor.execute {
            if (track == null) {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                val bufBytes = maxOf(minBuf, 2048, SAMPLE_RATE)
                val candidate = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                if (candidate.state != AudioTrack.STATE_INITIALIZED) {
                    candidate.release()
                    return@execute
                }
                track = candidate
                candidate.play()
            }
            track?.write(samples, 0, samples.size)
        }
    }

    fun release() {
        executor.shutdownNow()
        try {
            track?.release()
        } catch (_: IllegalStateException) {
        }
        track = null
    }

    companion object {
        private const val SAMPLE_RATE = 16000
    }
}
