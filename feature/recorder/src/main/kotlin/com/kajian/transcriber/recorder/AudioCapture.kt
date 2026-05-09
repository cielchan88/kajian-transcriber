package com.kajian.transcriber.recorder

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin wrapper over [AudioRecord] that emits 16 kHz mono 16-bit PCM frames
 * as a cold [Flow]. Cancelling the collector tears the recorder down.
 */
@Singleton
class AudioCapture @Inject constructor() {

    @SuppressLint("MissingPermission")
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun pcmStream(): Flow<ShortArray> = callbackFlow {
        val minBuf = AudioRecord.getMinBufferSize(
            AudioConfig.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(AudioConfig.SAMPLE_RATE_HZ * 2 / 5) // ~200ms

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            AudioConfig.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2,
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            close(IllegalStateException("AudioRecord failed to initialize"))
            return@callbackFlow
        }

        recorder.startRecording()
        val readBuf = ShortArray(minBuf / 2)
        val job = launch(Dispatchers.IO) {
            try {
                while (isActive) {
                    val n = recorder.read(readBuf, 0, readBuf.size)
                    if (n > 0) {
                        val out = ShortArray(n)
                        System.arraycopy(readBuf, 0, out, 0, n)
                        trySend(out)
                    }
                }
            } catch (_: Throwable) {
                // recorder torn down on cancel
            }
        }

        awaitClose {
            job.cancel()
            try { recorder.stop() } catch (_: Throwable) {}
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)
}
