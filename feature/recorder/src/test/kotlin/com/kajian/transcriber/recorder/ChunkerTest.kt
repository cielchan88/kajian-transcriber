package com.kajian.transcriber.recorder

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ChunkerTest {

    @Test
    fun `emits no window before reaching window size`() {
        val chunker = Chunker(windowSamples = 100, strideSamples = 80)
        val out = chunker.append(ShortArray(50) { it.toShort() })
        assertThat(out).isEmpty()
    }

    @Test
    fun `emits a single window when buffer exactly fills`() {
        val chunker = Chunker(windowSamples = 10, strideSamples = 8)
        val out = chunker.append(ShortArray(10) { it.toShort() })
        assertThat(out).hasSize(1)
        assertThat(out[0].samples.toList()).isEqualTo((0..9).map { it.toShort() })
        assertThat(out[0].startSample).isEqualTo(0L)
        assertThat(out[0].endSample).isEqualTo(10L)
    }

    @Test
    fun `consecutive windows overlap by overlap_samples`() {
        val chunker = Chunker(windowSamples = 10, strideSamples = 8)
        // First append fills exactly one window (10 samples).
        val out = chunker.append(ShortArray(10) { it.toShort() })
        assertThat(out).hasSize(1)
        assertThat(out[0].samples.first()).isEqualTo(0.toShort())
        assertThat(out[0].samples.last()).isEqualTo(9.toShort())

        // After emission the chunker keeps `overlap = window - stride = 2` samples
        // from the previous window. Push 8 more so we have stride+overlap=10 again.
        val out2 = chunker.append(ShortArray(8) { (10 + it).toShort() })
        assertThat(out2).hasSize(1)
        // Second window starts at sample 8 (stride), ends at sample 18.
        assertThat(out2[0].samples.first()).isEqualTo(8.toShort())
        assertThat(out2[0].samples.last()).isEqualTo(17.toShort())
        assertThat(out2[0].startSample).isEqualTo(8L)
        assertThat(out2[0].endSample).isEqualTo(18L)
    }

    @Test
    fun `production config produces 5s windows on 16kHz audio`() {
        assertThat(AudioConfig.WINDOW_SAMPLES).isEqualTo(80_000)
        assertThat(AudioConfig.OVERLAP_SAMPLES).isEqualTo(16_000)
        assertThat(AudioConfig.STRIDE_SAMPLES).isEqualTo(64_000)

        val chunker = Chunker()
        // Feed 6 seconds of audio; expect exactly one window (we cross 80k at 5s, then stride needs 64k more).
        val out = chunker.append(ShortArray(96_000))
        assertThat(out).hasSize(1)
        assertThat(out[0].startMs).isEqualTo(0L)
        assertThat(out[0].endMs).isEqualTo(5_000L)
    }

    @Test
    fun `flushTrailing zero-pads the residual`() {
        val chunker = Chunker(windowSamples = 10, strideSamples = 8)
        chunker.append(ShortArray(5) { (it + 1).toShort() })
        val tail = chunker.flushTrailing()
        assertThat(tail).isNotNull()
        assertThat(tail!!.samples.size).isEqualTo(10)
        assertThat(tail.samples.toList().subList(0, 5)).isEqualTo(listOf<Short>(1, 2, 3, 4, 5))
        assertThat(tail.samples.toList().subList(5, 10)).isEqualTo(List(5) { 0.toShort() })
    }

    @Test
    fun `rejects invalid configurations`() {
        try { Chunker(windowSamples = 0, strideSamples = 1); error("expected") }
        catch (_: IllegalArgumentException) {}
        try { Chunker(windowSamples = 10, strideSamples = 0); error("expected") }
        catch (_: IllegalArgumentException) {}
        try { Chunker(windowSamples = 10, strideSamples = 11); error("expected") }
        catch (_: IllegalArgumentException) {}
    }
}
