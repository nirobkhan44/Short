package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.InspectorTab
import com.example.model.MonitorTab
import com.example.ui.components.BatchSelectDialog
import com.example.ui.components.ExportModalDialog
import com.example.ui.components.FullscreenPreviewDialog
import com.example.ui.components.InspectorFramingTab
import com.example.ui.components.InspectorTemplatesTab
import com.example.ui.components.InspectorTextTab
import com.example.ui.components.LoadUrlModalDialog
import com.example.ui.components.ModeToolbar
import com.example.ui.components.ProgramStageMonitor
import com.example.ui.components.SettingsModalDialog
import com.example.ui.components.SourceFramingMonitor
import com.example.ui.components.StudioPill
import com.example.ui.components.TimelinePanel
import com.example.ui.components.TopStudioBar
import com.example.ui.components.TransportBar
import com.example.viewmodel.EditorViewModel

@Composable
fun TechnoClipEditorScreen(
    vm: EditorViewModel,
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showBatchDialog by remember { mutableStateOf(false) }
    var compactInspectorExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = uiState.showFullscreenPreview || uiState.finalPreview || compactInspectorExpanded) {
        when {
            uiState.showFullscreenPreview -> vm.setShowFullscreen(false)
            uiState.finalPreview -> vm.toggleFinalPreview()
            compactInspectorExpanded -> compactInspectorExpanded = false
        }
    }

    // Zero-permission Photo Picker for Video & Images
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { vm.loadLocalVideo(it) }
    }

    val socialImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { vm.loadCustomSocialCardImage(it) }
    }

    val outroImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { vm.loadCustomOutroPicture(it) }
    }

    // Audio Document Pickers (SAF)
    val bgmPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { vm.loadBgm(it, queryDisplayName(context, it) ?: "music.mp3") }
    }

    val sfxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { vm.importSfx(it, queryDisplayName(context, it) ?: "sfx.wav") }
    }

    // Runtime permission for Speech Recognition Auto-Captions
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.toggleSpeechRecognitionCaptions()
        } else {
            vm.showToast("Microphone permission denied — tap again or add lines manually")
        }
    }

    val triggerSpeechAutoCaptions = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.toggleSpeechRecognitionCaptions()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val launchVideoPicker = {
        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    val renderAssets = remember(uiState.customSocialImageVersion, uiState.customOutroImageVersion) {
        vm.currentRenderAssets()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp
            val isCompact = maxWidth < 600.dp
            val rootMaxHeight = maxHeight

            Column(modifier = Modifier.fillMaxSize()) {
                TopStudioBar(
                    uiState = uiState,
                    isCompact = isCompact,
                    onProjectNameChange = vm::setProjectName,
                    onAspectChange = vm::setAspectRatio,
                    onBatchExportClick = { showBatchDialog = true },
                    onExportClick = vm::startSingleExport,
                    onResetClick = vm::resetProject,
                    onSettingsClick = { vm.setShowSettings(true) },
                )

                ModeToolbar(
                    uiState = uiState,
                    onSplitClick = { vm.setLayoutMode(com.example.model.LayoutMode.SPLIT) },
                    onPipClick = { vm.setLayoutMode(com.example.model.LayoutMode.PIP) },
                    onTrimToggleClick = vm::toggleTrimMode,
                    onCenteredClick = vm::centerVideoSlots,
                    onUploadVideoClick = launchVideoPicker,
                    onLoadUrlClick = { vm.setShowUrlDialog(true) },
                    onDemoSourceClick = vm::switchToDemoSource,
                )

                if (isExpanded) {
                    // Tablet / Foldable / Landscape Studio Layout
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            // Center stage + transport
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (uiState.sourceCollapsed) {
                                        Surface(
                                            shape = MaterialTheme.shapes.large,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.width(42.dp).fillMaxHeight(),
                                        ) {
                                            Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.padding(top = 6.dp)) {
                                                IconButton(onClick = vm::toggleSourceCollapsed) {
                                                    Icon(Icons.Default.SwapHoriz, contentDescription = "Expand source monitor")
                                                }
                                            }
                                        }
                                    } else {
                                        SourceFramingMonitor(
                                            uiState = uiState,
                                            renderer = vm.renderer,
                                            mediaManager = vm.mediaManager,
                                            onSelectDrawBox = vm::setActiveDrawBox,
                                            onUpdateBox = vm::updateSourceBox,
                                            onSuggestFacecam = vm::suggestFacecam,
                                            onToggleCollapse = vm::toggleSourceCollapsed,
                                            modifier = Modifier.weight(0.88f).fillMaxHeight(),
                                        )
                                    }

                                    ProgramStageMonitor(
                                        uiState = uiState,
                                        renderer = vm.renderer,
                                        mediaManager = vm.mediaManager,
                                        renderAssets = renderAssets,
                                        onToggleFinalPreview = vm::toggleFinalPreview,
                                        onOpenFullscreen = { vm.setShowFullscreen(true) },
                                        onDragSplitRatio = vm::setSplitRatio,
                                        onDragPip = vm::setPipPosition,
                                        onDragWatermark = vm::setWatermarkPosition,
                                        onDragProgressBar = vm::setProgressPosition,
                                        onDragOverlay = vm::setOverlayPosition,
                                        modifier = Modifier.weight(1.12f).fillMaxHeight(),
                                    )
                                }

                                TransportBar(
                                    uiState = uiState,
                                    isCompact = false,
                                    onUndo = vm::undo,
                                    onRedo = vm::redo,
                                    onPrev = vm::stepPreviousClip,
                                    onPlayPause = vm::togglePlay,
                                    onNext = vm::stepNextClip,
                                    onZoomChange = vm::setTimelineZoom,
                                )
                            }

                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Right Inspector
                            InspectorPanel(
                                uiState = uiState,
                                vm = vm,
                                onPickBgm = { bgmPicker.launch(arrayOf("audio/*")) },
                                onPickSfx = { sfxPicker.launch(arrayOf("audio/*")) },
                                onPickCustomSocial = {
                                    socialImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onPickOutroPic = {
                                    outroImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onAutoSpeechClick = triggerSpeechAutoCaptions,
                                modifier = Modifier.width(345.dp).fillMaxHeight(),
                            )
                        }

                        TimelinePanel(
                            uiState = uiState,
                            onSeek = vm::seekTo,
                            onSelectSubtitle = vm::selectSubtitle,
                            onMoveOrResizeSubtitle = vm::updateSubtitleTiming,
                            onTrimChange = vm::setTrimRange,
                            onAddSubtitleClick = { vm.addSubtitleAtPlayhead() },
                        )
                    }
                } else {
                    // Phone / Portrait Ergonomic Studio Layout
                    val stageHeight = (rootMaxHeight * 0.30f).coerceIn(185.dp, 265.dp)

                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (!compactInspectorExpanded) {
                            // Program | Source 16:9 Monitor Switcher
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StudioPill(
                                    text = "Program Stage",
                                    selected = uiState.activeMonitorTab == MonitorTab.PROGRAM,
                                    onClick = { vm.selectMonitorTab(MonitorTab.PROGRAM) },
                                    testTagName = "monitor_program_tab",
                                )
                                StudioPill(
                                    text = "Source (16:9)",
                                    selected = uiState.activeMonitorTab == MonitorTab.SOURCE,
                                    onClick = { vm.selectMonitorTab(MonitorTab.SOURCE) },
                                    testTagName = "monitor_source_tab",
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(stageHeight)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                if (uiState.activeMonitorTab == MonitorTab.PROGRAM) {
                                    ProgramStageMonitor(
                                        uiState = uiState,
                                        renderer = vm.renderer,
                                        mediaManager = vm.mediaManager,
                                        renderAssets = renderAssets,
                                        onToggleFinalPreview = vm::toggleFinalPreview,
                                        onOpenFullscreen = { vm.setShowFullscreen(true) },
                                        onDragSplitRatio = vm::setSplitRatio,
                                        onDragPip = vm::setPipPosition,
                                        onDragWatermark = vm::setWatermarkPosition,
                                        onDragProgressBar = vm::setProgressPosition,
                                        onDragOverlay = vm::setOverlayPosition,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    SourceFramingMonitor(
                                        uiState = uiState,
                                        renderer = vm.renderer,
                                        mediaManager = vm.mediaManager,
                                        onSelectDrawBox = vm::setActiveDrawBox,
                                        onUpdateBox = vm::updateSourceBox,
                                        onSuggestFacecam = vm::suggestFacecam,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            TransportBar(
                                uiState = uiState,
                                isCompact = isCompact,
                                onUndo = vm::undo,
                                onRedo = vm::redo,
                                onPrev = vm::stepPreviousClip,
                                onPlayPause = vm::togglePlay,
                                onNext = vm::stepNextClip,
                                onZoomChange = vm::setTimelineZoom,
                            )

                            TimelinePanel(
                                uiState = uiState,
                                onSeek = vm::seekTo,
                                onSelectSubtitle = vm::selectSubtitle,
                                onMoveOrResizeSubtitle = vm::updateSubtitleTiming,
                                onTrimChange = vm::setTrimRange,
                                onAddSubtitleClick = { vm.addSubtitleAtPlayhead() },
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        InspectorPanel(
                            uiState = uiState,
                            vm = vm,
                            onPickBgm = { bgmPicker.launch(arrayOf("audio/*")) },
                            onPickSfx = { sfxPicker.launch(arrayOf("audio/*")) },
                            onPickCustomSocial = {
                                socialImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickOutroPic = {
                                outroImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onAutoSpeechClick = triggerSpeechAutoCaptions,
                            showExpandToggle = true,
                            isExpandedSheet = compactInspectorExpanded,
                            onToggleExpandSheet = { compactInspectorExpanded = !compactInspectorExpanded },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Toast Pill
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xF00F1420),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 8.dp,
            ) {
                Text(
                    text = uiState.toastMessage.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }

    // Dialogs
    if (showBatchDialog) {
        BatchSelectDialog(
            onDismiss = { showBatchDialog = false },
            onStartBatch = { ratios ->
                showBatchDialog = false
                vm.startBatchExport(ratios)
            },
        )
    }

    if (uiState.showExportDialog) {
        ExportModalDialog(
            uiState = uiState,
            onDismiss = vm::cancelExport,
            onShareFile = { path ->
                vm.shareExportedFile(path)?.let { shareIntent ->
                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Share MP4 Clip"))
                }
            },
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsModalDialog(
            settings = uiState.settings,
            onDismiss = { vm.setShowSettings(false) },
            onSave = vm::updateSettings,
        )
    }

    if (uiState.showUrlDialog) {
        LoadUrlModalDialog(
            onDismiss = { vm.setShowUrlDialog(false) },
            onLoadUrl = vm::loadRemoteVideo,
        )
    }

    if (uiState.showFullscreenPreview) {
        FullscreenPreviewDialog(
            uiState = uiState,
            renderer = vm.renderer,
            mediaManager = vm.mediaManager,
            renderAssets = renderAssets,
            onDismiss = { vm.setShowFullscreen(false) },
            onPlayPause = vm::togglePlay,
        )
    }
}

@Composable
private fun InspectorPanel(
    uiState: com.example.model.EditorUiState,
    vm: EditorViewModel,
    onPickBgm: () -> Unit,
    onPickSfx: () -> Unit,
    onPickCustomSocial: () -> Unit,
    onPickOutroPic: () -> Unit,
    onAutoSpeechClick: () -> Unit,
    modifier: Modifier = Modifier,
    showExpandToggle: Boolean = false,
    isExpandedSheet: Boolean = false,
    onToggleExpandSheet: (() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Inspector Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InspectorTab.entries.forEach { tab ->
                    val active = uiState.activeInspectorTab == tab
                    Surface(
                        onClick = { vm.selectInspectorTab(tab) },
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_${tab.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (showExpandToggle && onToggleExpandSheet != null) {
                    IconButton(
                        onClick = onToggleExpandSheet,
                        modifier = Modifier.height(30.dp),
                    ) {
                        Icon(
                            imageVector = if (isExpandedSheet) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (isExpandedSheet) "Collapse inspector" else "Expand inspector",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
            ) {
                when (uiState.activeInspectorTab) {
                    InspectorTab.FRAMING -> InspectorFramingTab(
                        uiState = uiState,
                        vm = vm,
                        onPickBgm = onPickBgm,
                        onPickSfx = onPickSfx,
                    )
                    InspectorTab.TEMPLATES -> InspectorTemplatesTab(
                        uiState = uiState,
                        vm = vm,
                        onPickCustomSocialImage = onPickCustomSocial,
                        onPickOutroPicture = onPickOutroPic,
                    )
                    InspectorTab.TEXT -> InspectorTextTab(
                        uiState = uiState,
                        vm = vm,
                        onAutoSpeechClick = onAutoSpeechClick,
                    )
                }
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
