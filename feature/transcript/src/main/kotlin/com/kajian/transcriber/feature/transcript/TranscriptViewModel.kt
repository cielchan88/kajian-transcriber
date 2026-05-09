package com.kajian.transcriber.feature.transcript

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kajian.transcriber.asr.AsrSegment
import com.kajian.transcriber.core.data.db.SegmentEntity
import com.kajian.transcriber.core.data.prefs.UserPrefs
import com.kajian.transcriber.core.data.repo.SessionRepository
import com.kajian.transcriber.recorder.RecorderEngine
import com.kajian.transcriber.recorder.RecorderState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds transcript UI state. Survives process death via [SavedStateHandle]
 * (only `sessionId` and `liveDraft` are restored — finalized segments come
 * back from Room).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TranscriptViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val recorder: RecorderEngine,
    private val repo: SessionRepository,
    prefs: UserPrefs,
) : ViewModel() {

    private val sessionIdFlow = MutableStateFlow(
        savedState.get<Long>(KEY_SESSION_ID)
            ?: savedState.get<String>(NAV_ARG_SESSION_ID)?.toLongOrNull()
    )

    val recorderState: StateFlow<RecorderState> = recorder.state

    val finalizedSegments: StateFlow<List<SegmentEntity>> =
        sessionIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeSegments(id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _liveDraft = MutableStateFlow(savedState.get<String>(KEY_LIVE_DRAFT) ?: "")
    val liveDraft: StateFlow<String> = _liveDraft.asStateFlow()

    private val _liveLanguage = MutableStateFlow(savedState.get<String>(KEY_LIVE_LANG) ?: "id")
    val liveLanguage: StateFlow<String> = _liveLanguage.asStateFlow()

    val fontSizeSp: StateFlow<Float> =
        prefs.fontSizeSp.stateIn(viewModelScope, SharingStarted.Eagerly, 18f)

    init {
        viewModelScope.launch {
            recorder.segments.collect(::onSegment)
        }
    }

    private fun onSegment(seg: AsrSegment) {
        if (seg.isFinal) {
            _liveDraft.value = ""
        } else {
            _liveDraft.value = seg.text
        }
        _liveLanguage.value = seg.language
        savedState[KEY_LIVE_DRAFT] = _liveDraft.value
        savedState[KEY_LIVE_LANG] = _liveLanguage.value
    }

    fun start(title: String) = viewModelScope.launch {
        val id = recorder.start(title)
        sessionIdFlow.value = id
        savedState[KEY_SESSION_ID] = id
    }

    fun pause() = recorder.pause()
    fun resume() = recorder.resume()
    fun stop(finalTitle: String?) = viewModelScope.launch { recorder.stop(finalTitle) }

    private companion object {
        const val KEY_SESSION_ID = "internalSessionId"
        const val NAV_ARG_SESSION_ID = "sessionId"
        const val KEY_LIVE_DRAFT = "liveDraft"
        const val KEY_LIVE_LANG = "liveLang"
    }
}
