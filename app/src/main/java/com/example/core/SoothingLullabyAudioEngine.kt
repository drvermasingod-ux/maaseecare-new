package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoothingTrack(val code: String) {
    SOFT_RAIN("SOFT_RAIN"),
    WOMB_HEARTBEAT("WOMB_HEARTBEAT"),
    GENTLE_LORI("GENTLE_LORI")
}

/**
 * Pure offline low-volume PCM synthesizer for newborn soothing audio:
 * - SOFT_RAIN: warm low-pass pink noise (gentle shush)
 * - WOMB_HEARTBEAT: soft 64 BPM warm low-frequency heartbeat + gentle hush
 * - GENTLE_LORI: soft pentatonic lullaby chime/hum loop
 */
class SoothingLullabyAudioEngine {

    private var playJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null

    fun start(trackKind: SoothingTrack, scope: CoroutineScope) {
        stop()
        playJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return@launch

            activeTrack = track
            val chunk = ShortArray(1024)
            var lp = 0.0
            var sampleIdx = 0L

            // Gentle pentatonic lullaby notes (Hz): C4, E4, G4, E4, A4, G4, E4, D4
            val loriNotes = doubleArrayOf(261.63, 329.63, 392.00, 329.63, 440.00, 392.00, 329.63, 293.66)
            val samplesPerBeat = (sampleRate * 0.95).toInt()

            try {
                track.play()
                while (isActive) {
                    for (i in chunk.indices) {
                        val t = sampleIdx.toDouble() / sampleRate.toDouble()
                        val rawSample = when (trackKind) {
                            SoothingTrack.SOFT_RAIN -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                lp = lp * 0.92 + white * 0.08
                                lp * 0.35
                            }
                            SoothingTrack.WOMB_HEARTBEAT -> {
                                val white = Random.nextDouble(-1.0, 1.0)
                                lp = lp * 0.94 + white * 0.06
                                val beatPhase = (sampleIdx % (sampleRate * 60 / 64)) / sampleRate.toDouble()
                                val lub = if (beatPhase in 0.0..0.11) sin(2.0 * PI * 58.0 * beatPhase) * (1.0 - beatPhase / 0.11) else 0.0
                                val dubStart = 0.18
                                val dub = if (beatPhase in dubStart..(dubStart + 0.09)) {
                                    val dt = beatPhase - dubStart
                                    sin(2.0 * PI * 48.0 * dt) * (1.0 - dt / 0.09) * 0.7
                                } else 0.0
                                (lp * 0.22 + (lub + dub) * 0.28).coerceIn(-0.45, 0.45)
                            }
                            SoothingTrack.GENTLE_LORI -> {
                                val beatIndex = ((sampleIdx / samplesPerBeat) % loriNotes.size).toInt()
                                val noteOffset = (sampleIdx % samplesPerBeat).toDouble() / samplesPerBeat.toDouble()
                                val env = when {
                                    noteOffset < 0.08 -> noteOffset / 0.08
                                    noteOffset > 0.72 -> ((1.0 - noteOffset) / 0.28).coerceAtLeast(0.0)
                                    else -> 1.0
                                }
                                val freq = loriNotes[beatIndex]
                                val tone = sin(2.0 * PI * freq * t) * 0.65 + sin(2.0 * PI * (freq * 0.5) * t) * 0.35
                                (tone * env * 0.22)
                            }
                        }
                        chunk[i] = (rawSample * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                        sampleIdx++
                    }
                    if (!isActive) break
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Exception) {
                }
                if (activeTrack === track) activeTrack = null
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        val t = activeTrack
        activeTrack = null
        if (t != null) {
            try {
                t.pause()
                t.flush()
                t.release()
            } catch (_: Exception) {
            }
        }
    }
}
