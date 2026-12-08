package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CompositionRenderer
import com.example.engine.MediaManager
import com.example.engine.RenderAssets
import com.example.model.AspectRatioOption
import com.example.model.EditorSettings
import com.example.model.EditorUiState
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.SignalRed

@Composable
fun ExportModalDialog(
    uiState: EditorUiState,
    onDismiss: () -> Unit,
    onShareFile: (String) -> Unit,
) {
    val exp = uiState.exportState
    AlertDialog(
        onDismissRequest = { if (!exp.isExporting) onDismiss() },
        title = {
            Text(
                text = if (exp.isBatch) "Batch Export MP4" else "Export Video (MP4)",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = exp.error ?: exp.currentLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (exp.error != null) SignalRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { exp.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
                Text(
                    text = "${(exp.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                )
                if (!exp.isExporting && exp.completedFiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        exp.completedFiles.forEach { fileName ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                                Text(fileName, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!exp.isExporting && exp.lastExportedPath != null) {
                Button(
                    onClick = { onShareFile(exp.lastExportedPath) },
                    modifier = Modifier.testTag("share_export_button"),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Share MP4", modifier = Modifier.padding(start = 4.dp))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (exp.isExporting) "Cancel" else "Close")
            }
        },
    )
}

@Composable
fun BatchSelectDialog(
    onDismiss: () -> Unit,
    onStartBatch: (List<AspectRatioOption>) -> Unit,
) {
    val selected = remember {
        mutableStateListOf(
            AspectRatioOption.VERTICAL_9_16,
            AspectRatioOption.SQUARE_1_1,
            AspectRatioOption.PORTRAIT_4_5,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batch Export Formats", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Select aspect ratios to render sequentially into MP4 clips:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AspectRatioOption.entries.forEach { opt ->
                    val checked = opt in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selected.remove(opt) else selected.add(opt)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked && opt !in selected) selected.add(opt)
                                else if (!isChecked) selected.remove(opt)
                            },
                        )
                        Text(opt.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartBatch(selected.toList()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.testTag("confirm_batch_export_button"),
            ) {
                Text("Start Batch (${selected.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun SettingsModalDialog(
    settings: EditorSettings,
    onDismiss: () -> Unit,
    onSave: (EditorSettings) -> Unit,
) {
    var draft by remember(settings) { mutableStateOf(settings) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editor Settings", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Export Resolution", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioPill("720p", draft.exportQuality == 720, { draft = draft.copy(exportQuality = 720) })
                        StudioPill("1080p", draft.exportQuality == 1080, { draft = draft.copy(exportQuality = 1080) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Export FPS", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioPill("30 fps", draft.exportFps == 30, { draft = draft.copy(exportFps = 30) })
                        StudioPill("60 fps", draft.exportFps == 60, { draft = draft.copy(exportFps = 60) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Outro Duration", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2f, 3f, 4f).forEach { sec ->
                            StudioPill("${sec.toInt()}s", draft.outroDuration == sec, { draft = draft.copy(outroDuration = sec) })
                        }
                    }
                }
                StudioSwitchRow(
                    label = "Studio Dark Mode",
                    checked = draft.darkTheme,
                    onCheckedChange = { draft = draft.copy(darkTheme = it) },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft); onDismiss() },
                modifier = Modifier.testTag("save_settings_button"),
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun LoadUrlModalDialog(
    onDismiss: () -> Unit,
    onLoadUrl: (String) -> Unit,
) {
    var urlText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Load Direct Video URL", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste a direct .mp4 or .webm stream URL:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StudioTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = "https://.../clip.mp4",
                    testTagName = "video_url_input",
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onLoadUrl(urlText) },
                enabled = urlText.isNotBlank(),
                modifier = Modifier.testTag("confirm_load_url_button"),
            ) {
                Text("Load")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun FullscreenPreviewDialog(
    uiState: EditorUiState,
    renderer: CompositionRenderer,
    mediaManager: MediaManager,
    renderAssets: RenderAssets,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            ProgramStageMonitor(
                uiState = uiState.copy(finalPreview = true),
                renderer = renderer,
                mediaManager = mediaManager,
                renderAssets = renderAssets,
                onToggleFinalPreview = {},
                onOpenFullscreen = onDismiss,
                onDragSplitRatio = { _, _ -> },
                onDragPip = { _, _, _ -> },
                onDragWatermark = { _, _, _ -> },
                onDragProgressBar = { _, _, _ -> },
                onDragOverlay = { _, _, _, _ -> },
                showFloatingControls = false,
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onPlayPause,
                    shape = MaterialTheme.shapes.extraSmall,
                    color = Color(0xCC0F131D),
                ) {
                    Text(
                        text = if (uiState.isPlaying) "Pause" else "Play",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.background(Color(0xCC0F131D), MaterialTheme.shapes.extraSmall),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Exit fullscreen", tint = Color.White)
                }
            }
        }
    }
}
