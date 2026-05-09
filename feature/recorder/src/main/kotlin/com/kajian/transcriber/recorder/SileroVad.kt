package com.kajian.transcriber.recorder

import kotlin.math.abs

/**
 * Voice-activity detector contract. The default [EnergyVad] uses RMS as a
 * lightweight on-device gate so we don't feed silence to Whisper.
 *
 * Drop-in replacement: ship a Silero ONNX model at
 * `feature/recorder/src/main/assets/silero_vad.onnx` and wire an
 * onnxruntime-based implementation here. The contract intentionally
 * mirrors a frame-by-frame probability so swapping is mechanical.
 */
interface VoiceActivityDetector {
    /** Returns true if the window likely contains speech. */
    fun hasSpeech(samples: ShortArray): Boolean
}

class EnergyVad @javax.inject.Inject constructor() : VoiceActivityDetector {
    private val rmsThreshold: Double = 350.0

    override fun hasSpeech(samples: ShortArray): Boolean {
        if (samples.isEmpty()) return false
        var sum = 0.0
        for (s in samples) {
            val v = abs(s.toInt()).toDouble()
            sum += v * v
        }
        val rms = Math.sqrt(sum / samples.size)
        return rms >= rmsThreshold
    }
}
