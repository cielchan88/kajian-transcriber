package com.kajian.transcriber.recorder

/**
 * Buffers a stream of 16 kHz mono PCM samples and emits fixed-length windows
 * with a configurable overlap. Designed for streaming ASR: each window starts
 * `STRIDE_SAMPLES` after the previous one and the trailing `OVERLAP_SAMPLES`
 * are reused as the leading samples of the next window.
 *
 * The chunker is purely buffer arithmetic — no audio I/O — so it is fully
 * unit-testable on the JVM.
 */
class Chunker(
    private val windowSamples: Int = AudioConfig.WINDOW_SAMPLES,
    private val strideSamples: Int = AudioConfig.STRIDE_SAMPLES,
) {
    init {
        require(windowSamples > 0) { "windowSamples must be positive" }
        require(strideSamples in 1..windowSamples) {
            "strideSamples must be in 1..windowSamples"
        }
    }

    private val buffer: ArrayDeque<Short> = ArrayDeque()
    private var samplesEmittedToWindowStart: Long = 0L

    /** Total samples appended since construction. */
    var totalAppended: Long = 0L
        private set

    /** Append samples and return any windows that became complete. */
    fun append(samples: ShortArray, length: Int = samples.size): List<Window> {
        require(length in 0..samples.size)
        for (i in 0 until length) buffer.addLast(samples[i])
        totalAppended += length
        return drainWindows()
    }

    /**
     * Force-emit a final window with whatever samples remain (zero-padded to
     * `windowSamples`). Returns null if the buffer is empty.
     */
    fun flushTrailing(): Window? {
        if (buffer.isEmpty()) return null
        val out = ShortArray(windowSamples)
        val n = minOf(buffer.size, windowSamples)
        for (i in 0 until n) out[i] = buffer.elementAt(i)
        val startSample = samplesEmittedToWindowStart
        val endSample = startSample + n
        buffer.clear()
        return Window(out, startSample, endSample)
    }

    private fun drainWindows(): List<Window> {
        val out = mutableListOf<Window>()
        while (buffer.size >= windowSamples) {
            val window = ShortArray(windowSamples)
            for (i in 0 until windowSamples) window[i] = buffer.elementAt(i)
            val startSample = samplesEmittedToWindowStart
            val endSample = startSample + windowSamples
            out.add(Window(window, startSample, endSample))

            // Advance: drop `strideSamples` from the front, keep overlap.
            repeat(strideSamples) { buffer.removeFirst() }
            samplesEmittedToWindowStart += strideSamples
        }
        return out
    }

    data class Window(
        val samples: ShortArray,
        val startSample: Long,
        val endSample: Long,
    ) {
        val startMs: Long get() = startSample * 1000L / AudioConfig.SAMPLE_RATE_HZ
        val endMs: Long get() = endSample * 1000L / AudioConfig.SAMPLE_RATE_HZ

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Window) return false
            return startSample == other.startSample &&
                endSample == other.endSample &&
                samples.contentEquals(other.samples)
        }

        override fun hashCode(): Int {
            var r = samples.contentHashCode()
            r = 31 * r + startSample.hashCode()
            r = 31 * r + endSample.hashCode()
            return r
        }
    }
}
