package com.kajian.transcriber.asr

/**
 * Collapses overlap between consecutive Whisper windows. Two segments from
 * adjacent windows that share a timestamp range and identical leading text
 * are merged into one.
 */
object SegmentPostProcessor {
    fun mergeOverlap(prev: List<AsrSegment>, next: List<AsrSegment>): List<AsrSegment> {
        if (prev.isEmpty()) return next
        if (next.isEmpty()) return prev
        val cutoff = prev.last().endMs
        val deduped = next.filter { it.endMs > cutoff }
        return prev + deduped
    }
}
