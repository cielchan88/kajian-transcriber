package com.kajian.transcriber.recorder

import com.kajian.transcriber.asr.AsrEngine
import com.kajian.transcriber.asr.AsrSegment
import com.kajian.transcriber.core.data.db.SegmentEntity
import com.kajian.transcriber.core.data.repo.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class RecorderState { Idle, Recording, Paused, Stopped }

/**
 * Orchestrates the live capture pipeline:
 *   AudioCapture -> Chunker -> VAD gate -> AsrEngine -> SessionRepository
 *
 * Emits [AsrSegment] events for the UI in real time and persists finalized
 * segments to Room. State machine is simple: idle -> recording <-> paused -> stopped.
 */
@Singleton
class RecorderEngine @Inject constructor(
    private val capture: AudioCapture,
    private val asr: AsrEngine,
    private val vad: VoiceActivityDetector,
    private val repo: SessionRepository,
) {
    private val _state = MutableStateFlow(RecorderState.Idle)
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private val _segments = MutableSharedFlow<AsrSegment>(replay = 0, extraBufferCapacity = 64)
    val segments: Flow<AsrSegment> = _segments.asSharedFlow()

    private var scope: CoroutineScope? = null
    private var job: Job? = null
    private var sessionId: Long = -1L
    private var startedAtMs: Long = 0L
    private var pausedAtMs: Long = 0L

    suspend fun start(title: String): Long {
        check(_state.value == RecorderState.Idle || _state.value == RecorderState.Stopped) {
            "Cannot start while ${_state.value}"
        }
        sessionId = repo.createSession(title, System.currentTimeMillis())
        startedAtMs = System.currentTimeMillis()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        _state.value = RecorderState.Recording
        job = scope!!.launch { runPipeline() }
        return sessionId
    }

    fun pause() {
        if (_state.value == RecorderState.Recording) {
            pausedAtMs = System.currentTimeMillis()
            _state.value = RecorderState.Paused
        }
    }

    fun resume() {
        if (_state.value == RecorderState.Paused) {
            _state.value = RecorderState.Recording
        }
    }

    suspend fun stop(finalTitle: String? = null) {
        if (_state.value == RecorderState.Idle) return
        job?.cancel()
        scope?.cancel()
        scope = null
        job = null
        val duration = System.currentTimeMillis() - startedAtMs
        repo.finalizeSession(sessionId, duration)
        finalTitle?.let { repo.renameSession(sessionId, it) }
        _state.value = RecorderState.Stopped
    }

    private suspend fun runPipeline() {
        val chunker = Chunker()
        capture.pcmStream().collect { frame ->
            if (_state.value != RecorderState.Recording) return@collect
            for (window in chunker.append(frame)) {
                if (!vad.hasSpeech(window.samples)) continue
                val segs = asr.transcribe(window.samples, window.startMs)
                for (s in segs) {
                    _segments.emit(s)
                    if (s.isFinal) {
                        repo.insertSegment(
                            SegmentEntity(
                                sessionId = sessionId,
                                startMs = s.startMs,
                                endMs = s.endMs,
                                text = s.text,
                                language = s.language,
                                isFinal = true,
                            )
                        )
                    }
                }
            }
        }
    }
}
