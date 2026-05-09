package com.kajian.transcriber.asr.cloud

import com.kajian.transcriber.asr.AsrEngine
import com.kajian.transcriber.asr.AsrSegment
import com.kajian.transcriber.asr.LanguageDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OpenAI Whisper API fallback. Uploads each window as 16 kHz mono WAV via
 * multipart/form-data and parses the JSON response. The API key is read
 * from [com.kajian.transcriber.core.data.prefs.UserPrefs] by the DI module.
 *
 * Network failures degrade gracefully to an empty result — the UI keeps
 * functioning and the capture pipeline keeps buffering for the next window.
 */
@Singleton
class WhisperCloudEngine @Inject constructor(
    private val apiKeyProvider: ApiKeyProvider,
) : AsrEngine {

    fun interface ApiKeyProvider { suspend fun key(): String }

    override suspend fun transcribe(
        samples: ShortArray,
        windowStartMs: Long,
    ): List<AsrSegment> = withContext(Dispatchers.IO) {
        val key = apiKeyProvider.key().ifBlank { return@withContext emptyList() }
        val wav = encodeWav(samples)
        val body = multipartBody(wav, "audio.wav")

        val conn = (URL("https://api.openai.com/v1/audio/transcriptions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$BOUNDARY")
            connectTimeout = 5_000
            readTimeout = 15_000
        }
        try {
            DataOutputStream(conn.outputStream).use { it.write(body); it.flush() }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val transcript = extractTextField(text) ?: return@withContext emptyList()
            listOf(
                AsrSegment(
                    startMs = windowStartMs,
                    endMs = windowStartMs + (samples.size * 1000L / 16_000),
                    text = transcript.trim(),
                    language = LanguageDetector.detect(transcript),
                    isFinal = true,
                )
            )
        } catch (_: Throwable) {
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    private fun multipartBody(wav: ByteArray, filename: String): ByteArray {
        val out = ByteArrayOutputStream()
        fun line(s: String) { out.write(s.toByteArray()); out.write("\r\n".toByteArray()) }
        line("--$BOUNDARY")
        line("Content-Disposition: form-data; name=\"model\"")
        line("")
        line("whisper-1")
        line("--$BOUNDARY")
        line("Content-Disposition: form-data; name=\"response_format\"")
        line("")
        line("json")
        line("--$BOUNDARY")
        line("Content-Disposition: form-data; name=\"file\"; filename=\"$filename\"")
        line("Content-Type: audio/wav")
        line("")
        out.write(wav); out.write("\r\n".toByteArray())
        line("--$BOUNDARY--")
        return out.toByteArray()
    }

    private fun encodeWav(samples: ShortArray): ByteArray {
        val byteCount = samples.size * 2
        val out = ByteArrayOutputStream(byteCount + 44)
        fun w(s: String) = out.write(s.toByteArray())
        fun le32(v: Int) { out.write(v and 0xFF); out.write((v ushr 8) and 0xFF); out.write((v ushr 16) and 0xFF); out.write((v ushr 24) and 0xFF) }
        fun le16(v: Int) { out.write(v and 0xFF); out.write((v ushr 8) and 0xFF) }
        w("RIFF"); le32(36 + byteCount); w("WAVE")
        w("fmt "); le32(16); le16(1); le16(1); le32(16_000); le32(32_000); le16(2); le16(16)
        w("data"); le32(byteCount)
        for (s in samples) { out.write(s.toInt() and 0xFF); out.write((s.toInt() ushr 8) and 0xFF) }
        return out.toByteArray()
    }

    private fun extractTextField(json: String): String? {
        // Tiny stringly-typed parse — the response is `{"text": "..."}`.
        val key = "\"text\""
        val i = json.indexOf(key).takeIf { it >= 0 } ?: return null
        val colon = json.indexOf(':', i + key.length)
        val q1 = json.indexOf('"', colon + 1).takeIf { it >= 0 } ?: return null
        val sb = StringBuilder()
        var j = q1 + 1
        while (j < json.length) {
            val c = json[j]
            if (c == '\\' && j + 1 < json.length) {
                when (val n = json[j + 1]) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    else -> sb.append(n)
                }
                j += 2
            } else if (c == '"') {
                return sb.toString()
            } else {
                sb.append(c); j++
            }
        }
        return null
    }

    companion object {
        private const val BOUNDARY = "----KajianTranscriberBoundary"
    }
}
