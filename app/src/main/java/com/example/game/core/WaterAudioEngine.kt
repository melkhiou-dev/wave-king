package com.example.game.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural PCM synthesizer for Stage 1:
 * - Crisp tactile "tick" sound when pressing start
 * - Dynamic RPM-modulated jet ski engine + turbine whine
 * - Speed & carve-linked water rushing hiss
 * - Splashdown boom & spray burst on landing
 * - Gentle buoy/wall bump thud
 */
class WaterAudioEngine {
    private val sampleRate = 22050
    @Volatile private var running = false
    @Volatile private var muted = false
    @Volatile private var sfxVolume = 0.85f
    @Volatile private var engineRpm = 0f // 0..1
    @Volatile private var waterSpeed = 0f // 0..1
    @Volatile private var carveLevel = 0f // 0..1
    @Volatile private var active = false

    @Volatile private var pendingTick = false
    @Volatile private var pendingSplash = 0f
    @Volatile private var pendingBump = 0f
    @Volatile private var pendingBeepFreq = 0f
    @Volatile private var nitroActive = false

    private var thread: Thread? = null
    private var track: AudioTrack? = null

    fun setMuted(value: Boolean) {
        muted = value
    }

    fun setSfxVolume(value: Float) {
        sfxVolume = value.coerceIn(0f, 1f)
    }

    fun isMuted(): Boolean = muted

    fun updateTelemetry(
        throttle: Float,
        speedNorm: Float,
        carveNorm: Float,
        isAirborne: Boolean,
        isPlaying: Boolean,
        isNitro: Boolean = false
    ) {
        active = isPlaying
        nitroActive = isNitro && isPlaying
        val baseTarget = when {
            !isPlaying -> 0.08f
            isAirborne -> (0.55f + throttle * 0.45f)
            else -> (0.14f + throttle * 0.56f + speedNorm * 0.30f)
        }
        val targetRpm = if (nitroActive) (baseTarget + 0.42f).coerceAtMost(1.38f) else baseTarget
        engineRpm = engineRpm * 0.85f + targetRpm * 0.15f
        waterSpeed = if (isAirborne || !isPlaying) 0.05f else (speedNorm + if (nitroActive) 0.35f else 0f)
        carveLevel = if (isAirborne || !isPlaying) 0f else carveNorm
    }

    fun playStartBeep(isGo: Boolean) {
        pendingBeepFreq = if (isGo) 980f else 460f
    }

    fun playTick() {
        pendingTick = true
    }

    fun playSplash(intensity: Float) {
        pendingSplash = maxOf(pendingSplash, intensity.coerceIn(0.2f, 1f))
    }

    fun playBump(intensity: Float) {
        pendingBump = maxOf(pendingBump, intensity.coerceIn(0.2f, 1f))
    }

    fun start() {
        if (running) return
        running = true
        thread = Thread({
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(1024)
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track = audioTrack
                audioTrack.play()

                val bufSize = 512
                val pcm = ShortArray(bufSize)
                val rng = Random(303)
                var engPhase = 0.0
                var subPhase = 0.0
                var lpWater = 0f
                var splashEnv = 0f
                var splashPower = 0f
                var tickEnv = 0f
                var tickPhase = 0.0
                var beepEnv = 0f
                var beepPhase = 0.0
                var beepFreq = 460.0
                var bumpEnv = 0f
                var bumpPhase = 0.0

                while (running) {
                    if (pendingTick) {
                        pendingTick = false
                        tickEnv = 1f
                        tickPhase = 0.0
                    }
                    val bf = pendingBeepFreq
                    if (bf > 0f) {
                        pendingBeepFreq = 0f
                        beepFreq = bf.toDouble()
                        beepEnv = 1f
                        beepPhase = 0.0
                    }
                    val sp = pendingSplash
                    if (sp > 0f) {
                        pendingSplash = 0f
                        splashEnv = 1f
                        splashPower = sp
                    }
                    val bp = pendingBump
                    if (bp > 0f) {
                        pendingBump = 0f
                        bumpEnv = bp
                        bumpPhase = 0.0
                    }

                    val rpm = engineRpm
                    val spd = waterSpeed
                    val crv = carveLevel
                    val isAct = active
                    val isNitro = nitroActive
                    val isMuted = muted
                    val baseFreq = 58.0 + rpm * 138.0
                    val twoPi = 2.0 * PI

                    for (i in 0 until bufSize) {
                        var sample = 0f

                        if (!isMuted) {
                            // Crisp UI "tick" click (high-Q damped wood/metal ping)
                            if (tickEnv > 0.004f) {
                                tickPhase += twoPi * 1650.0 / sampleRate
                                sample += (sin(tickPhase) * 0.42 + sin(tickPhase * 2.3) * 0.16).toFloat() * tickEnv
                                tickEnv *= 0.968f
                            }

                            // Classic Formula 1 start light tone (460 Hz red / 980 Hz GO!)
                            if (beepEnv > 0.006f) {
                                beepPhase += twoPi * beepFreq / sampleRate
                                sample += (sin(beepPhase) * 0.36 + sin(beepPhase * 2.0) * 0.08).toFloat() * beepEnv
                                beepEnv *= if (beepFreq > 700.0) 0.9988f else 0.9972f
                            }

                            // Engine hum + subtle 2nd harmonic + gentle jet turbine whine
                            if (isAct) {
                                engPhase += twoPi * baseFreq / sampleRate
                                subPhase += twoPi * (baseFreq * 2.02) / sampleRate
                                val eng = (sin(engPhase) * 0.14 + sin(subPhase) * 0.07 +
                                        sin(engPhase * 3.0) * (0.02 + rpm * 0.04)).toFloat()
                                sample += eng * (0.35f + rpm * 0.45f)
                            }

                            // Filtered water rush & carving spray hiss (+ roaring Nitro jet!)
                            val white = rng.nextFloat() * 2f - 1f
                            val cut = 0.08f + spd * 0.20f + crv * 0.14f + (if (isNitro) 0.18f else 0f)
                            lpWater += (white - lpWater) * cut.coerceAtMost(0.65f)
                            val waterVol = if (isAct) (0.03f + spd * 0.16f + crv * 0.12f + (if (isNitro) 0.16f else 0f)) else 0.025f
                            sample += lpWater * waterVol

                            // Splashdown boom + frothy hiss burst
                            if (splashEnv > 0.005f) {
                                sample += (white * 0.38f + lpWater * 0.45f) * splashEnv * splashPower
                                splashEnv *= 0.9992f
                            }

                            // Wooden buoy / canal wall thud
                            if (bumpEnv > 0.005f) {
                                bumpPhase += twoPi * (88.0 + bumpEnv * 28.0) / sampleRate
                                sample += sin(bumpPhase).toFloat() * 0.35f * bumpEnv
                                bumpEnv *= 0.994f
                            }
                        }

                        pcm[i] = (sample * sfxVolume).coerceIn(-0.95f, 0.95f).let { (it * 28000f).toInt().toShort() }
                    }
                    audioTrack.write(pcm, 0, bufSize)
                }
                audioTrack.stop()
                audioTrack.release()
                track = null
            } catch (_: Throwable) {
                // Safe fallback if audio hardware is unavailable on headless environment
            }
        }, "LagoonAudioThread").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        try {
            thread?.join(250)
        } catch (_: InterruptedException) {
        }
        thread = null
    }
}
