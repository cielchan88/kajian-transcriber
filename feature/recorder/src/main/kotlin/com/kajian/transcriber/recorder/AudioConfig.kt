package com.kajian.transcriber.recorder

object AudioConfig {
    const val SAMPLE_RATE_HZ = 16_000
    const val CHANNELS = 1
    const val BYTES_PER_SAMPLE = 2 // 16-bit PCM

    const val WINDOW_MS = 5_000L
    const val OVERLAP_MS = 1_000L

    val WINDOW_SAMPLES: Int = (SAMPLE_RATE_HZ * WINDOW_MS / 1000L).toInt()
    val OVERLAP_SAMPLES: Int = (SAMPLE_RATE_HZ * OVERLAP_MS / 1000L).toInt()
    val STRIDE_SAMPLES: Int = WINDOW_SAMPLES - OVERLAP_SAMPLES
}
