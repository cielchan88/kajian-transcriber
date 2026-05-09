package com.kajian.transcriber.asr.whisper

/**
 * JNI bridge into whisper.cpp. The native side is compiled separately
 * (see README §"Building the native library") and packaged as
 * `libwhisperjni.so` per ABI.
 *
 * The Kotlin layer treats every function as best-effort: if the .so is
 * missing we keep the app usable by returning empty results and logging
 * a one-time warning. This lets the project ship as a runnable scaffold
 * before the native artefact is wired up.
 */
internal object WhisperBridge {
    @Volatile private var loaded: Boolean = false

    fun ensureLoaded(): Boolean {
        if (loaded) return true
        return try {
            System.loadLibrary("whisperjni")
            loaded = true
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Initialise a whisper.cpp context from a ggml model file. Returns native handle, or 0 on failure. */
    external fun nativeInit(modelPath: String): Long

    /** Free a context. */
    external fun nativeFree(handle: Long)

    /**
     * Run inference on a single window of float32 PCM (-1.0..1.0).
     * Returns a flat array of triples encoded as [startMs, endMs, textHash, ...]
     * is intentionally not used; instead Kotlin pulls strings via [nativeText].
     */
    external fun nativeTranscribe(handle: Long, pcm: FloatArray, language: String): Int

    /** Return the text for the i-th segment from the most recent transcribe call. */
    external fun nativeText(handle: Long, segmentIndex: Int): String

    external fun nativeStartMs(handle: Long, segmentIndex: Int): Long
    external fun nativeEndMs(handle: Long, segmentIndex: Int): Long
}
