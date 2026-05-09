package com.kajian.transcriber.feature.transcript

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kajian.transcriber.core.data.db.SegmentEntity
import com.kajian.transcriber.core.ui.component.ArabicText
import com.kajian.transcriber.recorder.RecorderState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriptScreen(
    sessionId: Long?,
    onBack: () -> Unit,
    vm: TranscriptViewModel = hiltViewModel(),
) {
    val state by vm.recorderState.collectAsState()
    val segments by vm.finalizedSegments.collectAsState()
    val draft by vm.liveDraft.collectAsState()
    val liveLang by vm.liveLanguage.collectAsState()
    val fontSp by vm.fontSizeSp.collectAsState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var pendingTitle by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    LaunchedEffect(segments.size, draft) {
        if (segments.isNotEmpty()) listState.animateScrollToItem(segments.size)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live transcript") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    LanguagePill(if (state == RecorderState.Recording) liveLang else "id")
                    Spacer(Modifier.padding(end = 8.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(segments, key = { it.id }) { seg ->
                    SegmentRow(seg, fontSp)
                }
                if (draft.isNotEmpty()) {
                    item {
                        DraftRow(draft, liveLang, fontSp)
                    }
                }
            }
            HorizontalDivider()
            Controls(
                state = state,
                onStart = { vm.start("Kajian " + System.currentTimeMillis().toString().takeLast(6)) },
                onPause = vm::pause,
                onResume = vm::resume,
                onStop = { showSaveDialog = true },
            )
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save session") },
            text = {
                OutlinedTextField(
                    value = pendingTitle,
                    onValueChange = { pendingTitle = it },
                    label = { Text("Title") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.stop(pendingTitle.ifBlank { null })
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SegmentRow(seg: SegmentEntity, fontSp: Float) {
    if (seg.language == "ar") {
        ArabicText(text = seg.text, fontSizeSp = fontSp)
    } else {
        Text(text = seg.text, fontSize = fontSp.sp, lineHeight = (fontSp * 1.4f).sp)
    }
}

@Composable
private fun DraftRow(text: String, language: String, fontSp: Float) {
    val bg = MaterialTheme.colorScheme.secondaryContainer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        if (language == "ar") {
            ArabicText(text = text, fontSizeSp = fontSp)
        } else {
            Text(text = text, fontSize = fontSp.sp)
        }
    }
}

@Composable
private fun LanguagePill(language: String) {
    val label = if (language == "ar") "AR" else "ID"
    val container = if (language == "ar")
        MaterialTheme.colorScheme.tertiaryContainer
    else
        MaterialTheme.colorScheme.primaryContainer
    Box(
        modifier = Modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Controls(
    state: RecorderState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (state) {
            RecorderState.Idle, RecorderState.Stopped ->
                Button(onClick = onStart) { Text("Start") }
            RecorderState.Recording -> {
                OutlinedButton(onClick = onPause) { Text("Pause") }
                Button(onClick = onStop) { Text("Stop & save") }
            }
            RecorderState.Paused -> {
                Button(onClick = onResume) { Text("Resume") }
                OutlinedButton(onClick = onStop) { Text("Stop & save") }
            }
        }
    }
}
