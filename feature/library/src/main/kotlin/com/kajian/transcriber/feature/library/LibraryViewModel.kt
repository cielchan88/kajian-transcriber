package com.kajian.transcriber.feature.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kajian.transcriber.core.data.db.SegmentEntity
import com.kajian.transcriber.core.data.db.SessionEntity
import com.kajian.transcriber.core.data.repo.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: SessionRepository,
) : ViewModel() {

    val sessions: StateFlow<List<SessionEntity>> =
        repo.observeSessions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchResults = MutableStateFlow<List<SegmentEntity>>(emptyList())
    val searchResults: StateFlow<List<SegmentEntity>> = _searchResults.asStateFlow()

    fun search(query: String) = viewModelScope.launch {
        _searchResults.value = repo.search(query)
    }

    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }

    fun exportTxt(sessionId: Long, onResult: (File?) -> Unit) = viewModelScope.launch {
        val session = repo.getSession(sessionId) ?: return@launch onResult(null)
        val segs = repo.listSegments(sessionId)
        val out = File(context.getExternalFilesDir(null), "exports/${safeName(session.title)}.txt")
        out.parentFile?.mkdirs()
        TranscriptExporter.writeTxt(out, segs)
        onResult(out)
    }

    fun exportDocx(sessionId: Long, onResult: (File?) -> Unit) = viewModelScope.launch {
        val session = repo.getSession(sessionId) ?: return@launch onResult(null)
        val segs = repo.listSegments(sessionId)
        val out = File(context.getExternalFilesDir(null), "exports/${safeName(session.title)}.docx")
        out.parentFile?.mkdirs()
        TranscriptExporter.writeDocx(out, segs)
        onResult(out)
    }

    private fun safeName(s: String): String =
        s.replace(Regex("[^A-Za-z0-9_-]"), "_").take(48).ifBlank { "session" }
}
