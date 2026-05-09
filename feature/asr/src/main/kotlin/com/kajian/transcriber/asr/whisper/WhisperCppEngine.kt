package com.kajian.transcriber.asr.whisper

import android.content.Context
import android.util.Log
import com.kajian.transcriber.asr.AsrEngine
import com.kajian.transcriber.asr.AsrSegment
import com.kajian.transcriber.asr.LanguageDetector
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device Whisper engine. Loads `ggml-medium.bin` (or large-v3) from
 * the app's external files dir and invokes whisper.cpp with `language=auto`
 * so the model itself routes ID/AR code-switching.
 *
 * If either the .so or model file is unavailable, [transcribe] returns
 * empty and the recorder pipeline keeps capturing — the user just sees
 * an empty transcript with a banner from the UI layer.
 */
@Singleton
class WhisperCppEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : AsrEngine {

    @Volatile private var handle: Long = 0L
    private var lastFinalEndMs: Long = 0L

    private fun ensureContext(): Boolean {
        if (handle != 0L) return true
        if (!WhisperBridge.ensureLoaded()) {
            warnOnce("whisperjni native library is not present — see README")
            return false
        }
        val model = File(context.getExternalFilesDir(null), "models/ggml-medium.bin")
        if (!model.exists()) {
            warnOnce("Whisper model missing at ${model.absolutePath}")
            return false
        }
        handle = WhisperBridge.nativeInit(model.absolutePath)
        return handle != 0L
    }

    override suspend fun transcribe(
        samples: ShortArray,
        windowStartMs: Long,
    ): List<AsrSegment> = withContext(Dispatchers.Default) {
        if (!ensureContext()) return@withContext emptyList()

        val pcm = FloatArray(samples.size) { samples[it] / 32768f }
        val n = WhisperBridge.nativeTranscribe(handle, pcm, "auto")
        if (n <= 0) return@withContext emptyList()

        val out = ArrayList<AsrSegment>(n)
        for (i in 0 until n) {
            val text = WhisperBridge.nativeText(handle, i).trim()
            if (text.isEmpty()) continue
            val absStart = windowStartMs + WhisperBridge.nativeStartMs(handle, i)
            val absEnd = windowStartMs + WhisperBridge.nativeEndMs(handle, i)
            // Mark final once the segment fully precedes the trailing overlap window.
            val isFinal = absEnd >= lastFinalEndMs
            if (isFinal) lastFinalEndMs = absEnd
            out += AsrSegment(
                startMs = absStart,
                endMs = absEnd,
                text = text,
                language = LanguageDetector.detect(text),
                isFinal = isFinal,
            )
        }
        out
    }

    private var warned = false
    private fun warnOnce(msg: String) {
        if (!warned) { Log.w("WhisperCppEngine", msg); warned = true }
    }
}
