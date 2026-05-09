package com.kajian.transcriber.asr

/**
 * Engine-agnostic transcription contract. Each call processes a single
 * audio window and returns zero or more segments.
 *
 * Two implementations are bundled:
 *  - [com.kajian.transcriber.asr.whisper.WhisperCppEngine]   on-device, JNI
 *  - [com.kajian.transcriber.asr.cloud.WhisperCloudEngine]   OpenAI API
 *
 * The active engine is chosen by [com.kajian.transcriber.asr.di.AsrModule]
 * based on the `cloudMode` user preference.
 */
interface AsrEngine {
    /**
     * Transcribe a 16 kHz mono PCM window. Implementations are responsible
     * for collapsing overlap with the previous window and emitting `isFinal=true`
     * only once a segment has stabilised.
     */
    suspend fun transcribe(samples: ShortArray, windowStartMs: Long): List<AsrSegment>
}
