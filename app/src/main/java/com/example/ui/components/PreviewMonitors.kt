package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CompositionRenderer
import com.example.engine.MediaManager
import com.example.engine.RenderAssets
import com.example.model.ActiveDrawBox
import com.example.model.EditorUiState
import com.example.model.LayoutMode
import com.example.model.PipShape
import com.example.model.SourceBox
import com.example.model.WatermarkMode
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.SkyBlue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SourceFramingMonitor(
    uiState: EditorUiState,
    renderer: CompositionRenderer,
    mediaManager: MediaManager,
    onSelectDrawBox: (ActiveDrawBox) -> Unit,
    onUpdateBox: (ActiveDrawBox, SourceBox, Boolean) -> Unit,
    onSuggestFacecam: () -> Unit,
    onToggleCollapse: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val project = uiState.project

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldGreen)
                    )
                    Text(
                        text = "Source Framing (16:9)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onToggleCollapse != null) {
                    IconButton(
                        onClick = onToggleCollapse,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("collapse_source_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Toggle source panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Interactive 16:9 Source Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(0xFF05070B))
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                ) {
                    val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                    var dragMode by remember { mutableStateOf<String?>(null) }
                    var dragTarget by remember { mutableStateOf(project.activeDrawBox) }
                    var dragOriginBox by remember { mutableStateOf(project.mainBox) }
                    var dragStartNorm by remember { mutableStateOf(0f to 0f) }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("source_framing_canvas")
                            .pointerInput(project.activeDrawBox, project.mainBox, project.faceBox) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val nx = (offset.x / canvasW).coerceIn(0f, 1f)
                                        val ny = (offset.y / canvasH).coerceIn(0f, 1f)
                                        dragStartNorm = nx to ny

                                        val order = if (project.activeDrawBox == ActiveDrawBox.FACE) {
                                            listOf(ActiveDrawBox.FACE, ActiveDrawBox.MAIN)
                                        } else {
                                            listOf(ActiveDrawBox.MAIN, ActiveDrawBox.FACE)
                                        }

                                        var matched = false
                                        for (key in order) {
                                            val b = if (key == ActiveDrawBox.FACE) project.faceBox else project.mainBox
                                            val corner = hitBoxCorner(b, nx, ny)
                                            if (corner != null) {
                                                dragMode = corner
                                                dragTarget = key
                                                dragOriginBox = b
                                                onSelectDrawBox(key)
                                                matched = true
                                                break
                                            }
                                            if (nx in b.x..(b.x + b.w) && ny in b.y..(b.y + b.h)) {
                                                dragMode = "move"
                                                dragTarget = key
                                                dragOriginBox = b
                                                onSelectDrawBox(key)
                                                matched = true
                                                break
                                            }
                                        }
                                        if (!matched) {
                                            dragMode = "draw"
                                            dragTarget = project.activeDrawBox
                                            dragOriginBox = SourceBox(nx, ny, 0.06f, 0.06f)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / canvasW).coerceIn(0f, 1f)
                                        val ny = (change.position.y / canvasH).coerceIn(0f, 1f)
                                        val o = dragOriginBox
                                        val updated = when (val mode = dragMode) {
                                            "move" -> {
                                                val dx = nx - dragStartNorm.first
                                                val dy = ny - dragStartNorm.second
                                                o.copy(
                                                    x = (o.x + dx).coerceIn(0f, (1f - o.w).coerceAtLeast(0f)),
                                                    y = (o.y + dy).coerceIn(0f, (1f - o.h).coerceAtLeast(0f)),
                                                )
                                            }
                                            "draw" -> {
                                                val x1 = min(dragStartNorm.first, nx)
                                                val y1 = min(dragStartNorm.second, ny)
                                                val w = max(0.06f, abs(nx - dragStartNorm.first))
                                                val h = max(0.06f, abs(ny - dragStartNorm.second))
                                                SourceBox(
                                                    x = x1.coerceIn(0f, 0.94f),
                                                    y = y1.coerceIn(0f, 0.94f),
                                                    w = w.coerceIn(0.06f, 1f - x1.coerceIn(0f, 0.94f)),
                                                    h = h.coerceIn(0.06f, 1f - y1.coerceIn(0f, 0.94f)),
                                                )
                                            }
                                            else -> {
                                                var x1 = o.x
                                                var y1 = o.y
                                                var x2 = o.x + o.w
                                                var y2 = o.y + o.h
                                                if (mode != null && mode.contains('l')) x1 = nx.coerceIn(0f, x2 - 0.06f)
                                                if (mode != null && mode.contains('r')) x2 = nx.coerceIn(x1 + 0.06f, 1f)
                                                if (mode != null && mode.contains('t')) y1 = ny.coerceIn(0f, y2 - 0.06f)
                                                if (mode != null && mode.contains('b')) y2 = ny.coerceIn(y1 + 0.06f, 1f)
                                                SourceBox(x1, y1, x2 - x1, y2 - y1)
                                            }
                                        }
                                        onUpdateBox(dragTarget, updated, false)
                                    },
                                    onDragEnd = {
                                        val finalBox = if (dragTarget == ActiveDrawBox.FACE) {
                                            uiState.project.faceBox
                                        } else {
                                            uiState.project.mainBox
                                        }
                                        onUpdateBox(dragTarget, finalBox, true)
                                        dragMode = null
                                    },
                                )
                            },
                    ) {
                        val tick = uiState.videoFrameTick
                        val srcBmp = if (uiState.isRealVideo) {
                            mediaManager.currentVideoFrame ?: mediaManager.demoBitmap
                        } else {
                            mediaManager.demoBitmap
                        }
                        if (tick >= 0L) {
                            drawIntoCanvas { canvas ->
                                renderer.renderSourceMonitor(
                                    canvas = canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    sourceBitmap = srcBmp,
                                    project = project,
                                )
                            }
                        }
                    }
                }

                // Controls below Source Monitor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioPill(
                        text = "Main Crop",
                        selected = project.activeDrawBox == ActiveDrawBox.MAIN,
                        dotColor = EmeraldGreen,
                        onClick = { onSelectDrawBox(ActiveDrawBox.MAIN) },
                        testTagName = "draw_main_box_button",
                    )
                    StudioPill(
                        text = "Facecam Box",
                        selected = project.activeDrawBox == ActiveDrawBox.FACE,
                        dotColor = SkyBlue,
                        onClick = { onSelectDrawBox(ActiveDrawBox.FACE) },
                        testTagName = "draw_face_box_button",
                    )
                    Surface(
                        onClick = onSuggestFacecam,
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("suggest_facecam_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Suggest facecam", modifier = Modifier.size(13.dp))
                            Text("Suggest", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // Legend row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "drag to move · corners to resize",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = project.faceBox.zoomLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private fun hitBoxCorner(box: SourceBox, nx: Float, ny: Float): String? {
    val tol = 0.048f
    val corners = listOf(
        "tl" to (box.x to box.y),
        "tr" to ((box.x + box.w) to box.y),
        "bl" to (box.x to (box.y + box.h)),
        "br" to ((box.x + box.w) to (box.y + box.h)),
    )
    return corners.firstOrNull { (_, pt) -> abs(nx - pt.first) < tol && abs(ny - pt.second) < tol }?.first
}

@Composable
fun ProgramStageMonitor(
    uiState: EditorUiState,
    renderer: CompositionRenderer,
    mediaManager: MediaManager,
    renderAssets: RenderAssets,
    onToggleFinalPreview: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDragSplitRatio: (Float, Boolean) -> Unit,
    onDragPip: (Float, Float, Boolean) -> Unit,
    onDragWatermark: (Float, Float, Boolean) -> Unit,
    onDragProgressBar: (Float, Float, Boolean) -> Unit,
    onDragOverlay: (String, Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showFloatingControls: Boolean = true,
) {
    val project = uiState.project
    val density = LocalDensity.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06080E))
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val availW = maxWidth
            val availH = maxHeight
            val ratio = project.aspect.ratio
            val stageW = if (availW / availH > ratio) availH * ratio else availW
            val stageH = stageW / ratio

            Box(
                modifier = Modifier
                    .width(stageW)
                    .height(stageH)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("program_stage_canvas"),
                ) {
                    val tick = uiState.videoFrameTick
                    val srcBmp = if (uiState.isRealVideo) {
                        mediaManager.currentVideoFrame ?: mediaManager.demoBitmap
                    } else {
                        mediaManager.demoBitmap
                    }
                    if (tick >= 0L) {
                        drawIntoCanvas { canvas ->
                            renderer.renderProgramFrame(
                                canvas = canvas.nativeCanvas,
                                width = size.width,
                                height = size.height,
                                sourceBitmap = srcBmp,
                                project = project,
                                currentTime = uiState.currentTime,
                                layoutBlend = uiState.layoutBlend,
                                assets = renderAssets,
                                forceOutro = false,
                            )
                        }
                    }
                }

                // Interactive drag handles when not in Final Preview or Outro Preview
                if (!uiState.finalPreview && !project.outro.previewForce && showFloatingControls) {
                    val stageWPx = with(density) { stageW.toPx() }.coerceAtLeast(1f)
                    val stageHPx = with(density) { stageH.toPx() }.coerceAtLeast(1f)

                    // 1. Split Ratio Chip
                    if (project.layoutMode == LayoutMode.SPLIT) {
                        var startSplit by remember { mutableFloatStateOf(project.framing.splitRatio) }
                        var dragAccumY by remember { mutableFloatStateOf(0f) }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xE60C0F18),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset {
                                    IntOffset(0, ((project.framing.splitRatio / 100f) * stageHPx).roundToInt() - 28)
                                }
                                .pointerInput(project.layoutMode) {
                                    detectDragGestures(
                                        onDragStart = {
                                            startSplit = project.framing.splitRatio
                                            dragAccumY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumY += dragAmount.y
                                            val dyPct = (dragAccumY / stageHPx) * 100f
                                            onDragSplitRatio((startSplit + dyPct).coerceIn(25f, 65f), false)
                                        },
                                        onDragEnd = {
                                            onDragSplitRatio(uiState.project.framing.splitRatio, true)
                                        },
                                    )
                                },
                        ) {
                            Text(
                                text = "${(project.framing.faceScale * 100).roundToInt()}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // 2. PIP Drag Handle
                    if (project.layoutMode == LayoutMode.PIP) {
                        val hPct = if (project.pip.shape == PipShape.CIRCLE) {
                            project.pip.sizePct * ratio
                        } else {
                            project.pip.sizePct * 1.18f * ratio
                        }
                        StageDraggableBox(
                            xPct = project.pip.xPct,
                            yPct = project.pip.yPct,
                            wPct = project.pip.sizePct,
                            hPct = hPct,
                            stageWPx = stageWPx,
                            stageHPx = stageHPx,
                            onDragDelta = { dx, dy, commit ->
                                onDragPip(project.pip.xPct + dx, project.pip.yPct + dy, commit)
                            },
                        )
                    }

                    // 3. Watermark Drag Handle
                    if (project.watermark.mode != WatermarkMode.NONE) {
                        StageDraggableBox(
                            xPct = (project.watermark.xPct - 1f).coerceAtLeast(0f),
                            yPct = (project.watermark.yPct - 1f).coerceAtLeast(0f),
                            wPct = 36f,
                            hPct = 11f,
                            stageWPx = stageWPx,
                            stageHPx = stageHPx,
                            onDragDelta = { dx, dy, commit ->
                                onDragWatermark(project.watermark.xPct + dx, project.watermark.yPct + dy, commit)
                            },
                        )
                    }

                    // 4. Progress Bar Drag Handle
                    if (project.progressBar.enabled) {
                        StageDraggableBox(
                            xPct = project.progressBar.xPct,
                            yPct = (project.progressBar.yPct - 2f).coerceIn(0f, 95f),
                            wPct = (100f - project.progressBar.xPct * 2f).coerceAtLeast(20f),
                            hPct = 4.5f,
                            stageWPx = stageWPx,
                            stageHPx = stageHPx,
                            onDragDelta = { dx, dy, commit ->
                                onDragProgressBar(project.progressBar.xPct + dx, project.progressBar.yPct + dy, commit)
                            },
                        )
                    }

                    // 5. Text Overlay Drag Handles
                    project.textOverlays.forEach { ov ->
                        StageDraggableBox(
                            xPct = (ov.xPct - 18f).coerceIn(0f, 64f),
                            yPct = (ov.yPct - 4f).coerceIn(0f, 90f),
                            wPct = 36f,
                            hPct = 8f,
                            stageWPx = stageWPx,
                            stageHPx = stageHPx,
                            onDragDelta = { dx, dy, commit ->
                                onDragOverlay(ov.id, ov.xPct + dx, ov.yPct + dy, commit)
                            },
                        )
                    }
                }
            }

            // Floating Glass Action Buttons
            if (showFloatingControls) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleFinalPreview,
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (uiState.finalPreview) MaterialTheme.colorScheme.primary else Color(0xCC0F131D),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.finalPreview) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                        ),
                        modifier = Modifier.testTag("final_preview_button"),
                    ) {
                        Text(
                            text = if (uiState.finalPreview) "Final Preview ON" else "Final Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        onClick = onOpenFullscreen,
                        shape = MaterialTheme.shapes.extraSmall,
                        color = Color(0xCC0F131D),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("fullscreen_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen preview",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageDraggableBox(
    xPct: Float,
    yPct: Float,
    wPct: Float,
    hPct: Float,
    stageWPx: Float,
    stageHPx: Float,
    onDragDelta: (dxPct: Float, dyPct: Float, commit: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val xDp = with(density) { ((xPct / 100f) * stageWPx).toDp() }
    val yDp = with(density) { ((yPct / 100f) * stageHPx).toDp() }
    val wDp = with(density) { ((wPct / 100f) * stageWPx).toDp() }
    val hDp = with(density) { ((hPct / 100f) * stageHPx).toDp() }

    Box(
        modifier = Modifier
            .offset(x = xDp, y = yDp)
            .size(width = wDp, height = hDp)
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .pointerInput(stageWPx, stageHPx) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(
                            (dragAmount.x / stageWPx) * 100f,
                            (dragAmount.y / stageHPx) * 100f,
                            false,
                        )
                    },
                    onDragEnd = {
                        onDragDelta(0f, 0f, true)
                    },
                )
            }
    )
}
