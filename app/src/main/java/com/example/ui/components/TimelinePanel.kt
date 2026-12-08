package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EditorUiState
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.HighlightGold
import com.example.ui.theme.SignalRed
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

fun formatTimecode(sec: Float): String {
    val safe = sec.coerceAtLeast(0f)
    val m = (safe / 60f).toInt()
    val s = (safe % 60f).toInt()
    val d = ((safe % 1f) * 10f).toInt()
    return String.format(Locale.US, "%02d:%02d.%d", m, s, d)
}

@Composable
fun TransportBar(
    uiState: EditorUiState,
    isCompact: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onZoomChange: (Float) -> Unit,
) {
    val total = uiState.project.totalTimelineDuration()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onUndo,
                        modifier = Modifier.size(34.dp).testTag("undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (uiState.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        modifier = Modifier.size(34.dp).testTag("redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (uiState.canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (!isCompact) {
                        IconButton(
                            onClick = onPrev,
                            modifier = Modifier.size(34.dp).testTag("prev_clip_button"),
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous clip", modifier = Modifier.size(18.dp))
                        }
                    }
                    Button(
                        onClick = onPlayPause,
                        shape = MaterialTheme.shapes.extraSmall,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (uiState.isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(start = 3.dp),
                        )
                    }
                    if (!isCompact) {
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.size(34.dp).testTag("next_clip_button"),
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next clip", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Timecode pill
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "${formatTimecode(uiState.currentTime)} / ${formatTimecode(total)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                if (!isCompact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = uiState.timelineZoom,
                            onValueChange = onZoomChange,
                            valueRange = 1f..5f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.width(88.dp).height(24.dp),
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fx", uiState.timelineZoom),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimelinePanel(
    uiState: EditorUiState,
    onSeek: (Float) -> Unit,
    onSelectSubtitle: (String) -> Unit,
    onMoveOrResizeSubtitle: (id: String, start: Float, end: Float, commit: Boolean) -> Unit,
    onTrimChange: (start: Float, end: Float, commit: Boolean) -> Unit,
    onAddSubtitleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val project = uiState.project
    val total = project.totalTimelineDuration().coerceAtLeast(1f)
    val density = LocalDensity.current
    val trimBadgeText = if (project.trimStart > 0.05f || project.trimEnd < project.duration - 0.05f) {
        "Trim: ${formatTimecode(project.trimStart)} – ${formatTimecode(project.trimEnd)}"
    } else {
        "Full clip"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Timeline header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Timeline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(trimBadgeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    onClick = onAddSubtitleClick,
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("timeline_add_subtitle_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add subtitle", modifier = Modifier.size(13.dp))
                        Text("Add", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Tracks
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                val trackWidthDp = max((maxWidth.value - 20f), 320f).dp * uiState.timelineZoom
                val trackWidthPx = with(density) { trackWidthDp.toPx() }.coerceAtLeast(1f)

                Box(
                    modifier = Modifier
                        .width(trackWidthDp)
                        .pointerInput(total, trackWidthPx) {
                            detectTapGestures { offset ->
                                val pct = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                onSeek(pct * total)
                            }
                        }
                        .pointerInput(total, trackWidthPx) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val pct = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                onSeek(pct * total)
                            }
                        },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Ruler ticks
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp),
                        ) {
                            val step = if (total > 40f) 5 else 2
                            var s = 0
                            while (s <= total.toInt()) {
                                val xDp = with(density) { ((s.toFloat() / total) * trackWidthPx).toDp() }
                                Row(
                                    modifier = Modifier.offset(x = xDp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(10.dp)
                                            .background(MaterialTheme.colorScheme.outline)
                                    )
                                    Text(
                                        text = formatTimecode(s.toFloat()).take(5),
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 3.dp),
                                    )
                                }
                                s += step
                            }
                        }

                        // Subtitle track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall),
                        ) {
                            Text(
                                text = "SUBTITLES",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                            )
                            project.subtitles.forEach { clip ->
                                val leftPx = (clip.start / total) * trackWidthPx
                                val widthPx = max(24f, ((clip.end - clip.start) / total) * trackWidthPx)
                                val isSelected = clip.id == project.selectedSubId
                                val leftDp = with(density) { leftPx.toDp() }
                                val widthDp = with(density) { widthPx.toDp() }

                                Box(
                                    modifier = Modifier
                                        .offset(x = leftDp)
                                        .padding(vertical = 4.dp)
                                        .width(widthDp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF2563EB))))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) HighlightGold else Color.White.copy(alpha = 0.28f),
                                            shape = RoundedCornerShape(5.dp),
                                        )
                                        .pointerInput(clip.id, total, trackWidthPx) {
                                            detectTapGestures { onSelectSubtitle(clip.id) }
                                        }
                                        .pointerInput(clip.id, total, trackWidthPx) {
                                            detectDragGestures(
                                                onDragStart = { onSelectSubtitle(clip.id) },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val dt = (dragAmount.x / trackWidthPx) * total
                                                    val len = clip.end - clip.start
                                                    val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                    val nextS = (latest.start + dt).coerceIn(0f, (project.duration - len).coerceAtLeast(0f))
                                                    onMoveOrResizeSubtitle(clip.id, nextS, nextS + len, false)
                                                },
                                                onDragEnd = {
                                                    val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                    onMoveOrResizeSubtitle(clip.id, latest.start, latest.end, true)
                                                },
                                            )
                                        },
                                ) {
                                    // Left resize handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(8.dp)
                                            .fillMaxHeight()
                                            .background(Color.White.copy(alpha = if (isSelected) 0.35f else 0.14f))
                                            .pointerInput(clip.id, total, trackWidthPx) {
                                                detectDragGestures(
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val dt = (dragAmount.x / trackWidthPx) * total
                                                        val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                        onMoveOrResizeSubtitle(clip.id, latest.start + dt, latest.end, false)
                                                    },
                                                    onDragEnd = {
                                                        val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                        onMoveOrResizeSubtitle(clip.id, latest.start, latest.end, true)
                                                    },
                                                )
                                            }
                                    )
                                    Text(
                                        text = clip.text,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(horizontal = 10.dp),
                                    )
                                    // Right resize handle
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(8.dp)
                                            .fillMaxHeight()
                                            .background(Color.White.copy(alpha = if (isSelected) 0.35f else 0.14f))
                                            .pointerInput(clip.id, total, trackWidthPx) {
                                                detectDragGestures(
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val dt = (dragAmount.x / trackWidthPx) * total
                                                        val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                        onMoveOrResizeSubtitle(clip.id, latest.start, latest.end + dt, false)
                                                    },
                                                    onDragEnd = {
                                                        val latest = uiState.project.subtitles.firstOrNull { it.id == clip.id } ?: clip
                                                        onMoveOrResizeSubtitle(clip.id, latest.start, latest.end, true)
                                                    },
                                                )
                                            }
                                    )
                                }
                            }
                        }

                        // Audio Waveform & Trim Handles
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val peaks = uiState.waveformPeaks
                                if (peaks.isNotEmpty()) {
                                    val barW = size.width / peaks.size
                                    peaks.forEachIndexed { idx, p ->
                                        val bh = p * (size.height - 10f)
                                        drawRect(
                                            color = EmeraldGreen,
                                            topLeft = Offset(idx * barW, (size.height - bh) / 2f),
                                            size = Size(max(1.5f, barW - 1.2f), bh),
                                        )
                                    }
                                }
                                // Trim shaded masks
                                val leftTrimX = (project.trimStart / total) * size.width
                                val rightTrimX = (project.trimEnd / total) * size.width
                                if (leftTrimX > 0f) {
                                    drawRect(
                                        color = Color.Black.copy(alpha = 0.56f),
                                        topLeft = Offset.Zero,
                                        size = Size(leftTrimX, size.height),
                                    )
                                }
                                if (rightTrimX < size.width) {
                                    drawRect(
                                        color = Color.Black.copy(alpha = 0.56f),
                                        topLeft = Offset(rightTrimX, 0f),
                                        size = Size(size.width - rightTrimX, size.height),
                                    )
                                }
                            }

                            Text(
                                text = "AUDIO WAVEFORM",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                            )

                            if (project.trimActive) {
                                val leftHandleX = with(density) { ((project.trimStart / total) * trackWidthPx).toDp() }
                                val rightHandleX = with(density) { (((project.trimEnd / total) * trackWidthPx) - 10f).coerceAtLeast(0f).toDp() }

                                Box(
                                    modifier = Modifier
                                        .offset(x = leftHandleX)
                                        .width(12.dp)
                                        .fillMaxHeight()
                                        .background(HighlightGold)
                                        .pointerInput(total, trackWidthPx) {
                                            detectDragGestures(
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val dt = (dragAmount.x / trackWidthPx) * total
                                                    onTrimChange(uiState.project.trimStart + dt, uiState.project.trimEnd, false)
                                                },
                                                onDragEnd = {
                                                    onTrimChange(uiState.project.trimStart, uiState.project.trimEnd, true)
                                                },
                                            )
                                        }
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = rightHandleX)
                                        .width(12.dp)
                                        .fillMaxHeight()
                                        .background(HighlightGold)
                                        .pointerInput(total, trackWidthPx) {
                                            detectDragGestures(
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val dt = (dragAmount.x / trackWidthPx) * total
                                                    onTrimChange(uiState.project.trimStart, uiState.project.trimEnd + dt, false)
                                                },
                                                onDragEnd = {
                                                    onTrimChange(uiState.project.trimStart, uiState.project.trimEnd, true)
                                                },
                                            )
                                        }
                                )
                            }
                        }
                    }

                    // Red Playhead overlay
                    val playheadX = ((uiState.currentTime.coerceIn(0f, total) / total) * trackWidthPx)
                    Canvas(
                        modifier = Modifier
                            .offset { IntOffset((playheadX - 6f).roundToInt(), 0) }
                            .width(14.dp)
                            .height(108.dp),
                    ) {
                        val tri = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2f, 10f)
                            close()
                        }
                        drawPath(tri, SignalRed)
                        drawLine(
                            color = SignalRed,
                            start = Offset(size.width / 2f, 8f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2.5f,
                        )
                    }
                }
            }
        }
    }
}
