package com.kajian.transcriber.asr

/**
 * Single transcription segment emitted by the ASR pipeline.
 *
 * @param language one of "id", "ar", "mix" — assigned by [LanguageDetector]
 *                 from the rendered text after Whisper's `language=auto` pass.
 * @param isFinal  true once the segment has stabilised across the
 *                 sliding-window overlap and won't be revised.
 */
data class AsrSegment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val language: String,
    val isFinal: Boolean,
)
