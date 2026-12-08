package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.engine.CompositionRenderer
import com.example.engine.MediaManager
import com.example.engine.Mp4Exporter
import com.example.engine.RenderAssets
import com.example.model.ActiveDrawBox
import com.example.model.AspectRatioOption
import com.example.model.EditorProjectState
import com.example.model.EditorSettings
import com.example.model.EditorUiState
import com.example.model.ExportProgressState
import com.example.model.InspectorTab
import com.example.model.LayoutMode
import com.example.model.MonitorTab
import com.example.model.PipCorner
import com.example.model.PipShape
import com.example.model.SfxItem
import com.example.model.SocialPlatform
import com.example.model.SourceBox
import com.example.model.SubtitleClip
import com.example.model.TextEffect
import com.example.model.TextOverlayItem
import com.example.model.WatermarkGroup
import com.example.model.WatermarkLayout
import com.example.model.WatermarkMode
import com.example.model.WatermarkStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.abs

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    val renderer = CompositionRenderer(application)
    val mediaManager = MediaManager(application)
    private val settingsRepo = SettingsRepository(application)
    private val exporter = Mp4Exporter(application, renderer, mediaManager)

    private val _uiState = MutableStateFlow(
        EditorUiState(waveformPeaks = mediaManager.generateDemoWaveform())
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<EditorProjectState>()
    private val redoStack = ArrayDeque<EditorProjectState>()
    private var debounceJob: Job? = null
    private var playbackJob: Job? = null
    private var exportJob: Job? = null
    private var toastJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val triggeredSfxThisPlay = mutableSetOf<String>()

    init {
        renderer.renderDemoSource(mediaManager.demoBitmap, _uiState.value.currentTime)
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { saved ->
                _uiState.update {
                    it.copy(
                        settings = saved,
                        project = it.project.copy(
                            outro = it.project.outro.copy(duration = saved.outroDuration)
                        ),
                    )
                }
            }
        }
        startRenderTicker()
    }

    fun currentRenderAssets(): RenderAssets = RenderAssets(
        socialCustomBitmap = mediaManager.socialCustomBitmap,
        outroCustomBitmap = mediaManager.outroCustomBitmap,
        outroDefaultBitmap = mediaManager.outroDefaultBitmap,
    )

    private fun startRenderTicker() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.08f)
                lastNs = nowNs

                val state = _uiState.value
                val targetBlend = if (state.project.layoutMode == LayoutMode.PIP) 1f else 0f
                val nextBlend = if (abs(state.layoutBlend - targetBlend) > 0.002f) {
                    state.layoutBlend + (targetBlend - state.layoutBlend) * (dt * 12f).coerceAtMost(1f)
                } else {
                    targetBlend
                }

                var nextTime = state.currentTime
                var tickBump = state.videoFrameTick
                if (state.isPlaying) {
                    val endLimit = if (state.project.outro.enabled) {
                        state.project.trimEnd + state.project.outro.duration
                    } else {
                        state.project.trimEnd
                    }
                    nextTime += dt
                    if (nextTime >= endLimit) {
                        nextTime = state.project.trimStart
                        triggeredSfxThisPlay.clear()
                        mediaManager.seekAudio(nextTime)
                    }
                    if (state.finalPreview) {
                        state.project.audio.sfx.forEach { fx ->
                            if (fx.id !in triggeredSfxThisPlay && nextTime >= fx.cueTime && nextTime < fx.cueTime + 0.25f) {
                                triggeredSfxThisPlay.add(fx.id)
                                mediaManager.playSfx(fx.id)
                            }
                        }
                    }
                    mediaManager.syncAudioPlayback(
                        isPlaying = true,
                        currentTimeSec = nextTime,
                        trimEnd = state.project.trimEnd,
                        masterVolPct = state.project.audio.masterVol,
                        bgmVolPct = state.project.audio.bgmVol,
                    )
                }

                if (!state.isRealVideo) {
                    renderer.renderDemoSource(mediaManager.demoBitmap, nextTime)
                    tickBump++
                } else if (state.isPlaying) {
                    launch {
                        mediaManager.updateVideoFrameForTime(nextTime.coerceAtMost(state.project.duration))
                    }
                    tickBump++
                }

                if (nextBlend != state.layoutBlend || nextTime != state.currentTime || tickBump != state.videoFrameTick) {
                    _uiState.update {
                        it.copy(
                            currentTime = nextTime,
                            layoutBlend = nextBlend,
                            videoFrameTick = tickBump,
                        )
                    }
                }
                delay(16L)
            }
        }
    }

    private fun recordUndo(debounced: Boolean = false) {
        val snap = _uiState.value.project
        if (debounced) {
            debounceJob?.cancel()
            debounceJob = viewModelScope.launch {
                delay(280L)
                pushUndoSnapshot(snap)
            }
        } else {
            pushUndoSnapshot(snap)
        }
    }

    private fun pushUndoSnapshot(snap: EditorProjectState) {
        undoStack.addLast(snap)
        if (undoStack.size > 50) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: run {
            showToast("Nothing to undo")
            return
        }
        redoStack.addLast(_uiState.value.project)
        _uiState.update {
            it.copy(
                project = prev,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        showToast("Undone")
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: run {
            showToast("Nothing to redo")
            return
        }
        undoStack.addLast(_uiState.value.project)
        _uiState.update {
            it.copy(
                project = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        showToast("Redone")
    }

    fun showToast(msg: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = msg) }
        toastJob = viewModelScope.launch {
            delay(2500L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun updateProject(debounced: Boolean = false, transform: (EditorProjectState) -> EditorProjectState) {
        recordUndo(debounced)
        _uiState.update { it.copy(project = transform(it.project)) }
    }

    // Topbar & Modes
    fun setProjectName(name: String) = updateProject(debounced = true) { it.copy(projectName = name) }
    fun setAspectRatio(aspect: AspectRatioOption) {
        updateProject { it.copy(aspect = aspect) }
        showToast("Aspect ratio: ${aspect.shortLabel}")
    }

    fun setLayoutMode(mode: LayoutMode) {
        updateProject { it.copy(layoutMode = mode) }
    }

    fun toggleTrimMode() = updateProject { it.copy(trimActive = !it.trimActive) }

    fun centerVideoSlots() {
        updateProject {
            it.copy(
                framing = it.framing.copy(
                    mainPosX = 0f,
                    mainPosY = 0f,
                    facePosX = 0f,
                    facePosY = 0f,
                )
            )
        }
        showToast("Centered video slots")
    }

    fun resetProject() {
        recordUndo()
        val outroDur = _uiState.value.settings.outroDuration
        _uiState.update {
            it.copy(
                project = EditorProjectState(outro = it.project.outro.copy(duration = outroDur)),
                currentTime = 2.4f,
                layoutBlend = 0f,
                isPlaying = false,
                finalPreview = false,
            )
        }
        showToast("Project reset to defaults")
    }

    fun selectMonitorTab(tab: MonitorTab) = _uiState.update { it.copy(activeMonitorTab = tab) }
    fun toggleSourceCollapsed() = _uiState.update { it.copy(sourceCollapsed = !it.sourceCollapsed) }
    fun selectInspectorTab(tab: InspectorTab) = _uiState.update { it.copy(activeInspectorTab = tab) }

    fun toggleFinalPreview() {
        val next = !_uiState.value.finalPreview
        _uiState.update { it.copy(finalPreview = next) }
        if (next && !_uiState.value.isPlaying) {
            seekTo(_uiState.value.project.trimStart)
            togglePlay()
        }
        showToast(if (next) "Final Preview ON — guides hidden, SFX active" else "Final Preview OFF")
    }

    fun setShowFullscreen(show: Boolean) = _uiState.update { it.copy(showFullscreenPreview = show) }
    fun setShowSettings(show: Boolean) = _uiState.update { it.copy(showSettingsDialog = show) }
    fun setShowUrlDialog(show: Boolean) = _uiState.update { it.copy(showUrlDialog = show) }
    fun setShowExportDialog(show: Boolean) = _uiState.update { it.copy(showExportDialog = show) }

    fun updateSettings(newSettings: EditorSettings) {
        viewModelScope.launch { settingsRepo.saveSettings(newSettings) }
        _uiState.update {
            it.copy(
                settings = newSettings,
                project = it.project.copy(outro = it.project.outro.copy(duration = newSettings.outroDuration)),
            )
        }
    }

    // Playback & Timeline
    fun togglePlay() {
        val current = _uiState.value
        val nextPlaying = !current.isPlaying
        if (nextPlaying) {
            triggeredSfxThisPlay.clear()
            val endLimit = if (current.project.outro.enabled) {
                current.project.trimEnd + current.project.outro.duration
            } else {
                current.project.trimEnd
            }
            if (current.currentTime < current.project.trimStart || current.currentTime >= endLimit) {
                seekTo(current.project.trimStart)
            }
        } else {
            mediaManager.syncAudioPlayback(false, current.currentTime, current.project.trimEnd, current.project.audio.masterVol, current.project.audio.bgmVol)
        }
        _uiState.update { it.copy(isPlaying = nextPlaying) }
    }

    fun seekTo(timeSec: Float) {
        val total = _uiState.value.project.totalTimelineDuration()
        val clamped = timeSec.coerceIn(0f, total)
        _uiState.update { it.copy(currentTime = clamped) }
        mediaManager.seekAudio(clamped)
        if (_uiState.value.isRealVideo) {
            viewModelScope.launch {
                mediaManager.updateVideoFrameForTime(clamped.coerceAtMost(_uiState.value.project.duration))
                _uiState.update { it.copy(videoFrameTick = it.videoFrameTick + 1) }
            }
        }
    }

    fun stepPreviousClip() {
        val s = _uiState.value
        val prev = s.project.subtitles.lastOrNull { it.start < s.currentTime - 0.25f }
        seekTo(prev?.start ?: s.project.trimStart)
    }

    fun stepNextClip() {
        val s = _uiState.value
        val next = s.project.subtitles.firstOrNull { it.start > s.currentTime + 0.15f }
        seekTo(next?.start ?: s.project.trimEnd)
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(1f, 5f)) }
    }

    fun setTrimRange(start: Float, end: Float, recordHistory: Boolean = false) {
        val dur = _uiState.value.project.duration
        val s = start.coerceIn(0f, (end - 1f).coerceAtLeast(0f))
        val e = end.coerceIn((s + 1f).coerceAtMost(dur), dur)
        if (recordHistory) recordUndo()
        _uiState.update { it.copy(project = it.project.copy(trimStart = s, trimEnd = e)) }
    }

    // Source Framing & Video Loading
    fun setActiveDrawBox(box: ActiveDrawBox) {
        _uiState.update { it.copy(project = it.project.copy(activeDrawBox = box)) }
    }

    fun updateSourceBox(target: ActiveDrawBox, box: SourceBox, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update {
            it.copy(
                project = if (target == ActiveDrawBox.MAIN) {
                    it.project.copy(mainBox = box)
                } else {
                    it.project.copy(faceBox = box)
                }
            )
        }
    }

    fun suggestFacecam() {
        viewModelScope.launch {
            val bmp = if (_uiState.value.isRealVideo) {
                mediaManager.currentVideoFrame ?: mediaManager.demoBitmap
            } else {
                mediaManager.demoBitmap
            }
            val detected = mediaManager.suggestFaceBox(bmp)
            if (detected != null) {
                updateProject { it.copy(faceBox = detected, activeDrawBox = ActiveDrawBox.FACE) }
                showToast("Suggested face-cam box applied")
            } else if (!_uiState.value.isRealVideo) {
                updateProject {
                    it.copy(
                        faceBox = SourceBox(0.72f, 0.54f, 0.24f, 0.38f),
                        activeDrawBox = ActiveDrawBox.FACE,
                    )
                }
                showToast("Face-cam locked on streamer corner")
            } else {
                showToast("No face detected on current frame — drag the blue box manually")
            }
        }
    }

    fun loadLocalVideo(uri: Uri) {
        viewModelScope.launch {
            showToast("Loading video...")
            runCatching { mediaManager.loadLocalVideo(uri) }
                .onSuccess { meta ->
                    val dur = meta.durationSec
                    val fitSubs = _uiState.value.project.subtitles.mapIndexed { idx, sub ->
                        if (sub.end > dur) {
                            val seg = dur / _uiState.value.project.subtitles.size.coerceAtLeast(1)
                            sub.copy(start = idx * seg + 0.1f, end = ((idx + 1) * seg - 0.1f).coerceAtLeast(idx * seg + 0.4f))
                        } else sub
                    }
                    _uiState.update {
                        it.copy(
                            isRealVideo = true,
                            isPlaying = false,
                            currentTime = 0f,
                            sourceLabel = "Local Video",
                            sourceRatioBadge = meta.ratioBadge,
                            waveformPeaks = meta.waveform,
                            videoFrameTick = it.videoFrameTick + 1,
                            project = it.project.copy(
                                duration = dur,
                                trimStart = 0f,
                                trimEnd = dur,
                                subtitles = fitSubs,
                            ),
                        )
                    }
                    showToast("Video loaded (${meta.ratioBadge})")
                }
                .onFailure {
                    showToast("Could not decode selected video file")
                }
        }
    }

    fun loadRemoteVideo(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) {
            showToast("Enter a direct video URL first")
            return
        }
        viewModelScope.launch {
            showToast("Loading remote video...")
            runCatching { mediaManager.loadRemoteVideo(clean) }
                .onSuccess { meta ->
                    _uiState.update {
                        it.copy(
                            isRealVideo = true,
                            isPlaying = false,
                            currentTime = 0f,
                            sourceLabel = "Remote URL",
                            sourceRatioBadge = meta.ratioBadge,
                            waveformPeaks = meta.waveform,
                            showUrlDialog = false,
                            videoFrameTick = it.videoFrameTick + 1,
                            project = it.project.copy(
                                duration = meta.durationSec,
                                trimStart = 0f,
                                trimEnd = meta.durationSec,
                            ),
                        )
                    }
                    showToast("Loaded remote video")
                }
                .onFailure {
                    showToast("Unable to load URL (check network or format)")
                }
        }
    }

    fun switchToDemoSource() {
        mediaManager.releaseVideo()
        renderer.renderDemoSource(mediaManager.demoBitmap, 2.4f)
        _uiState.update {
            it.copy(
                isRealVideo = false,
                isPlaying = false,
                currentTime = 2.4f,
                sourceLabel = "Demo Source",
                sourceRatioBadge = "16:9 Clip",
                waveformPeaks = mediaManager.generateDemoWaveform(),
                videoFrameTick = it.videoFrameTick + 1,
                project = it.project.copy(
                    duration = 20f,
                    trimStart = 0f,
                    trimEnd = 20f,
                ),
            )
        }
        showToast("Switched to built-in Demo Source")
    }

    // PIP & Framing Controls
    fun setPipShape(shape: PipShape) = updateProject { it.copy(pip = it.pip.copy(shape = shape)) }

    fun setPipCorner(corner: PipCorner) = updateProject { proj ->
        val aspect = proj.aspect.ratio
        val hPct = if (proj.pip.shape == PipShape.CIRCLE) proj.pip.sizePct * aspect else proj.pip.sizePct * 1.18f * aspect
        val pad = 4f
        val x = if (corner == PipCorner.TL || corner == PipCorner.BL) pad else (100f - proj.pip.sizePct - pad).coerceAtLeast(0f)
        val y = if (corner == PipCorner.TL || corner == PipCorner.TR) pad else (100f - hPct - pad).coerceAtLeast(0f)
        proj.copy(pip = proj.pip.copy(corner = corner, xPct = x, yPct = y))
    }

    fun setPipPosition(xPct: Float, yPct: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update {
            val size = it.project.pip.sizePct
            it.copy(
                project = it.project.copy(
                    pip = it.project.pip.copy(
                        xPct = xPct.coerceIn(0f, (100f - size).coerceAtLeast(0f)),
                        yPct = yPct.coerceIn(0f, 95f),
                    )
                )
            )
        }
    }

    fun setPipSize(v: Float) = updateProject(true) { it.copy(pip = it.pip.copy(sizePct = v)) }
    fun setPipRoundness(v: Float) = updateProject(true) { it.copy(pip = it.pip.copy(roundness = v)) }
    fun setPipBorderWidth(v: Float) = updateProject(true) { it.copy(pip = it.pip.copy(borderWidth = v)) }
    fun setPipBorderColor(c: Int) = updateProject { it.copy(pip = it.pip.copy(borderColor = c)) }
    fun setPipMirror(m: Boolean) = updateProject { it.copy(pip = it.pip.copy(mirror = m)) }
    fun setPipShadow(s: Boolean) = updateProject { it.copy(pip = it.pip.copy(shadow = s)) }

    fun setMainScale(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(mainScale = v)) }
    fun setMainPosX(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(mainPosX = v)) }
    fun setMainPosY(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(mainPosY = v)) }
    fun setFaceScale(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(faceScale = v)) }
    fun setFacePosX(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(facePosX = v)) }
    fun setFacePosY(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(facePosY = v)) }
    fun setSplitRatio(v: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update { it.copy(project = it.project.copy(framing = it.project.framing.copy(splitRatio = v.coerceIn(25f, 65f)))) }
    }
    fun setFrameCorner(v: Float) = updateProject(true) { it.copy(framing = it.framing.copy(frameCorner = v)) }

    // Progress Bar
    fun setProgressEnabled(enabled: Boolean) = updateProject { it.copy(progressBar = it.progressBar.copy(enabled = enabled)) }
    fun setProgressColor(c: Int) = updateProject { it.copy(progressBar = it.progressBar.copy(color = c)) }
    fun setProgressRadius(r: Float) = updateProject(true) { it.copy(progressBar = it.progressBar.copy(radius = r)) }
    fun setProgressPosition(xPct: Float, yPct: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update {
            it.copy(
                project = it.project.copy(
                    progressBar = it.project.progressBar.copy(
                        xPct = xPct.coerceIn(0f, 40f),
                        yPct = yPct.coerceIn(2f, 98f),
                    )
                )
            )
        }
    }

    // Watermark
    fun setWatermarkMode(mode: WatermarkMode) = updateProject { it.copy(watermark = it.watermark.copy(mode = mode)) }
    fun setWatermarkHeader(text: String) = updateProject(true) { it.copy(watermark = it.watermark.copy(headerText = text)) }
    fun setWatermarkStyle(style: WatermarkStyle) = updateProject { it.copy(watermark = it.watermark.copy(style = style)) }
    fun setWatermarkLayout(layout: WatermarkLayout) = updateProject { it.copy(watermark = it.watermark.copy(layout = layout)) }
    fun setWatermarkHashtag(tag: String) = updateProject(true) { it.copy(watermark = it.watermark.copy(hashtag = tag)) }
    fun setWatermarkFont(font: String) = updateProject { it.copy(watermark = it.watermark.copy(fontName = font)) }
    fun setWatermarkColor(color: Int) = updateProject { it.copy(watermark = it.watermark.copy(color = color)) }
    fun setWatermarkSize(v: Float) = updateProject(true) { it.copy(watermark = it.watermark.copy(size = v)) }
    fun setWatermarkOpacity(v: Float) = updateProject(true) { it.copy(watermark = it.watermark.copy(opacity = v)) }
    fun setWatermarkPosition(xPct: Float, yPct: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update {
            it.copy(
                project = it.project.copy(
                    watermark = it.project.watermark.copy(
                        xPct = xPct.coerceIn(2f, 85f),
                        yPct = yPct.coerceIn(5f, 95f),
                    )
                )
            )
        }
    }

    fun addWatermarkGroup() = updateProject {
        val next = it.watermark.groups + WatermarkGroup(
            id = UUID.randomUUID().toString().take(6),
            platforms = listOf(SocialPlatform.INSTAGRAM),
            handle = "SUMANTKAEL",
        )
        it.copy(watermark = it.watermark.copy(groups = next))
    }

    fun removeWatermarkGroup(id: String) = updateProject {
        if (it.watermark.groups.size <= 1) return@updateProject it
        it.copy(watermark = it.watermark.copy(groups = it.watermark.groups.filterNot { g -> g.id == id }))
    }

    fun updateWatermarkGroupHandle(id: String, handle: String) = updateProject(true) {
        it.copy(
            watermark = it.watermark.copy(
                groups = it.watermark.groups.map { g -> if (g.id == id) g.copy(handle = handle) else g }
            )
        )
    }

    fun addPlatformToGroup(id: String) = updateProject {
        it.copy(
            watermark = it.watermark.copy(
                groups = it.watermark.groups.map { g ->
                    if (g.id == id) {
                        val nextPlat = SocialPlatform.entries[g.platforms.size % SocialPlatform.entries.size]
                        g.copy(platforms = g.platforms + nextPlat)
                    } else g
                }
            )
        )
    }

    fun cyclePlatformInGroup(groupId: String, platIndex: Int, platform: SocialPlatform) = updateProject {
        it.copy(
            watermark = it.watermark.copy(
                groups = it.watermark.groups.map { g ->
                    if (g.id == groupId && platIndex in g.platforms.indices) {
                        val mutable = g.platforms.toMutableList()
                        mutable[platIndex] = platform
                        g.copy(platforms = mutable)
                    } else g
                }
            )
        )
    }

    // Audio & SFX
    fun setMasterVolume(v: Float) = updateProject(true) { it.copy(audio = it.audio.copy(masterVol = v)) }
    fun setBgmVolume(v: Float) = updateProject(true) { it.copy(audio = it.audio.copy(bgmVol = v)) }

    fun loadBgm(uri: Uri, name: String) {
        runCatching { mediaManager.loadBgmUri(uri) }
            .onSuccess {
                updateProject { it.copy(audio = it.audio.copy(bgmName = name, bgmUriString = uri.toString())) }
                showToast("Background music loaded: $name")
            }
            .onFailure { showToast("Could not load selected audio file") }
    }

    fun importSfx(uri: Uri, name: String) {
        val id = UUID.randomUUID().toString().take(6)
        mediaManager.loadSfx(id, uri)
        updateProject {
            val next = it.audio.sfx + SfxItem(id, name, uri.toString(), _uiState.value.currentTime)
            it.copy(audio = it.audio.copy(sfx = next))
        }
        showToast("SFX imported — plays during Final Preview")
    }

    fun playSfx(id: String) = mediaManager.playSfx(id)
    fun setSfxCueNow(id: String) = updateProject {
        it.copy(audio = it.audio.copy(sfx = it.audio.sfx.map { fx -> if (fx.id == id) fx.copy(cueTime = _uiState.value.currentTime) else fx }))
    }
    fun removeSfx(id: String) = updateProject {
        it.copy(audio = it.audio.copy(sfx = it.audio.sfx.filterNot { fx -> fx.id == id }))
    }

    // Social Card Templates
    fun setSocialCardEnabled(enabled: Boolean) = updateProject { it.copy(socialCard = it.socialCard.copy(enabled = enabled)) }
    fun toggleSocialCardPreview() = _uiState.update {
        it.copy(project = it.project.copy(socialCard = it.project.socialCard.copy(previewForce = !it.project.socialCard.previewForce)))
    }
    fun selectSocialCard(id: String) = updateProject {
        it.copy(socialCard = it.socialCard.copy(selectedId = id, hasCustomImage = false, enabled = true))
    }
    fun loadCustomSocialCardImage(uri: Uri) {
        viewModelScope.launch {
            val bmp = mediaManager.loadBitmapFromUri(uri)
            if (bmp != null) {
                mediaManager.setSocialCustomBitmap(bmp)
                updateProject { it.copy(socialCard = it.socialCard.copy(hasCustomImage = true, enabled = true)) }
                _uiState.update { it.copy(customSocialImageVersion = it.customSocialImageVersion + 1) }
                showToast("Custom social template loaded")
            } else showToast("Unable to decode image")
        }
    }
    fun clearCustomSocialCardImage() {
        mediaManager.setSocialCustomBitmap(null)
        updateProject { it.copy(socialCard = it.socialCard.copy(hasCustomImage = false)) }
    }

    // Outro Template
    fun setOutroEnabled(enabled: Boolean) = updateProject { it.copy(outro = it.outro.copy(enabled = enabled)) }
    fun toggleOutroPreview() = _uiState.update {
        it.copy(project = it.project.copy(outro = it.project.outro.copy(previewForce = !it.project.outro.previewForce)))
    }
    fun loadCustomOutroPicture(uri: Uri) {
        viewModelScope.launch {
            val bmp = mediaManager.loadBitmapFromUri(uri)
            if (bmp != null) {
                mediaManager.setOutroCustomBitmap(bmp)
                _uiState.update { it.copy(customOutroImageVersion = it.customOutroImageVersion + 1) }
                showToast("Outro picture updated")
            } else showToast("Unable to decode image")
        }
    }
    fun restoreDefaultOutroPicture() {
        mediaManager.setOutroCustomBitmap(null)
        _uiState.update { it.copy(customOutroImageVersion = it.customOutroImageVersion + 1) }
        showToast("Restored default outro picture")
    }
    fun setOutroPicSize(v: Float) = updateProject(true) { it.copy(outro = it.outro.copy(picSize = v)) }
    fun setOutroPicRoundness(v: Float) = updateProject(true) { it.copy(outro = it.outro.copy(picRoundness = v)) }
    fun setOutroBgColor(c: Int) = updateProject { it.copy(outro = it.outro.copy(bgColor = c)) }
    fun setOutroFont(font: String) = updateProject { it.copy(outro = it.outro.copy(fontName = font)) }
    fun setOutroFontSize(v: Float) = updateProject(true) { it.copy(outro = it.outro.copy(fontSize = v)) }
    fun setOutroDefaultColor(c: Int) = updateProject { it.copy(outro = it.outro.copy(defaultColor = c)) }
    fun setOutroRawText(text: String) = updateProject(true) { it.copy(outro = it.outro.copy(rawText = text)) }
    fun setOutroWordColor(wordIndex: Int, color: Int) = updateProject {
        val next = it.outro.wordColors.toMutableMap().apply { put(wordIndex, color) }
        it.copy(outro = it.outro.copy(wordColors = next))
    }

    // Subtitles & 72 Caption Templates
    fun setCaptionCategoryFilter(cat: String) = _uiState.update { it.copy(captionCategoryFilter = cat) }
    fun selectCaptionTemplate(id: Int, name: String, num: String) {
        updateProject { it.copy(captionTemplateId = id) }
        showToast("Applied caption #$num “$name”")
    }
    fun selectSubtitle(id: String?) = _uiState.update { it.copy(project = it.project.copy(selectedSubId = id)) }

    fun updateSelectedSubtitleText(text: String) {
        val selId = _uiState.value.project.selectedSubId ?: return
        updateProject(true) { proj ->
            proj.copy(subtitles = proj.subtitles.map { if (it.id == selId) it.copy(text = text) else it })
        }
    }

    fun updateSubtitleTiming(id: String, start: Float, end: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        val dur = _uiState.value.project.duration
        val s = start.coerceIn(0f, (end - 0.35f).coerceAtLeast(0f))
        val e = end.coerceIn((s + 0.35f).coerceAtMost(dur), dur)
        _uiState.update {
            it.copy(project = it.project.copy(subtitles = it.project.subtitles.map { clip -> if (clip.id == id) clip.copy(start = s, end = e) else clip }))
        }
    }

    fun addSubtitleAtPlayhead(text: String = "New energetic caption line") {
        val s = _uiState.value
        val start = s.currentTime.coerceIn(0f, (s.project.duration - 1.2f).coerceAtLeast(0f))
        val end = (start + 2.6f).coerceIn((start + 0.6f).coerceAtMost(s.project.duration), s.project.duration)
        val newId = UUID.randomUUID().toString().take(6)
        updateProject {
            val sorted = (it.subtitles + SubtitleClip(newId, start, end, text)).sortedBy { c -> c.start }
            it.copy(subtitles = sorted, selectedSubId = newId)
        }
    }

    fun splitSelectedSubtitleAtPlayhead() {
        val s = _uiState.value
        val selId = s.project.selectedSubId ?: run {
            showToast("Select a subtitle clip first")
            return
        }
        val idx = s.project.subtitles.indexOfFirst { it.id == selId }
        if (idx == -1) return
        val sub = s.project.subtitles[idx]
        val cut = s.currentTime
        if (cut <= sub.start + 0.25f || cut >= sub.end - 0.25f) {
            showToast("Place playhead inside the selected clip to split")
            return
        }
        val words = sub.text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val ratio = (cut - sub.start) / (sub.end - sub.start)
        val mid = (words.size * ratio).toInt().coerceIn(1, words.size.coerceAtLeast(1))
        val firstText = words.take(mid).joinToString(" ").ifBlank { sub.text }
        val secondText = words.drop(mid).joinToString(" ").ifBlank { sub.text }
        val newId = UUID.randomUUID().toString().take(6)
        updateProject { proj ->
            val list = proj.subtitles.toMutableList()
            list[idx] = sub.copy(end = cut, text = firstText)
            list.add(idx + 1, SubtitleClip(newId, cut, sub.end, secondText))
            proj.copy(subtitles = list, selectedSubId = newId)
        }
        showToast("Split subtitle clip")
    }

    fun deleteSelectedSubtitle() {
        val selId = _uiState.value.project.selectedSubId ?: return
        updateProject { proj ->
            val remaining = proj.subtitles.filterNot { it.id == selId }
            proj.copy(subtitles = remaining, selectedSubId = remaining.firstOrNull()?.id)
        }
    }

    // Speech Recognition Auto-Captions
    fun toggleSpeechRecognitionCaptions() {
        val ctx = getApplication<Application>()
        if (_uiState.value.isListeningSpeech) {
            speechRecognizer?.stopListening()
            _uiState.update { it.copy(isListeningSpeech = false) }
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            loadSampleAutoSubtitles("Speech recognition unavailable — loaded timed sample lines")
            return
        }
        val rec = SpeechRecognizer.createSpeechRecognizer(ctx)
        speechRecognizer = rec
        var cursor = _uiState.value.currentTime
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _uiState.update { it.copy(isListeningSpeech = true) }
                showToast("Listening… speak to generate live captions")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _uiState.update { it.copy(isListeningSpeech = false) }
            }
            override fun onError(error: Int) {
                _uiState.update { it.copy(isListeningSpeech = false) }
                loadSampleAutoSubtitles("Microphone speech idle — loaded sample timed captions")
            }
            override fun onResults(results: Bundle?) {
                _uiState.update { it.copy(isListeningSpeech = false) }
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                if (transcript.isNotEmpty()) {
                    val dur = (transcript.split(Regex("\\s+")).size * 0.45f).coerceIn(1.5f, 4.5f)
                    val end = (cursor + dur).coerceAtMost(_uiState.value.project.duration)
                    val newId = UUID.randomUUID().toString().take(6)
                    updateProject { proj ->
                        val next = (proj.subtitles + SubtitleClip(newId, cursor, end, transcript)).sortedBy { it.start }
                        proj.copy(subtitles = next, selectedSubId = newId)
                    }
                    cursor = end + 0.2f
                    showToast("Added spoken caption")
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        rec.startListening(intent)
    }

    private fun loadSampleAutoSubtitles(toast: String) {
        updateProject { proj ->
            val d = proj.duration
            val lines = listOf(
                SubtitleClip("a1", 0.3f, (3.4f).coerceAtMost(d), "Generated captions synced to timeline"),
                SubtitleClip("a2", (3.7f).coerceAtMost(d - 1f), (7.5f).coerceAtMost(d), "Highlight every keyword with Bounce style"),
                SubtitleClip("a3", (7.9f).coerceAtMost(d - 1f), (12.2f).coerceAtMost(d), "Ready to export high-impact vertical reels"),
            )
            proj.copy(subtitles = lines, selectedSubId = lines.first().id)
        }
        showToast(toast)
    }

    // Text Overlays
    fun selectOverlay(id: String) = _uiState.update { it.copy(project = it.project.copy(selectedOverlayId = id)) }
    fun addTextOverlay() {
        val id = UUID.randomUUID().toString().take(6)
        updateProject {
            val next = it.textOverlays + TextOverlayItem(
                id = id,
                text = "NEW TITLE",
                fontName = "Montserrat",
                color = 0xFFFACC15.toInt(),
                size = 36f,
                xPct = 50f,
                yPct = 38f,
                effects = setOf(TextEffect.SHADOW, TextEffect.POP),
            )
            it.copy(textOverlays = next, selectedOverlayId = id)
        }
    }
    fun removeSelectedOverlay() {
        val selId = _uiState.value.project.selectedOverlayId ?: return
        updateProject {
            val rem = it.textOverlays.filterNot { o -> o.id == selId }
            it.copy(textOverlays = rem, selectedOverlayId = rem.firstOrNull()?.id)
        }
    }
    private fun updateSelectedOverlay(debounced: Boolean = false, transform: (TextOverlayItem) -> TextOverlayItem) {
        val selId = _uiState.value.project.selectedOverlayId ?: return
        updateProject(debounced) { proj ->
            proj.copy(textOverlays = proj.textOverlays.map { if (it.id == selId) transform(it) else it })
        }
    }
    fun setOverlayText(t: String) = updateSelectedOverlay(true) { it.copy(text = t) }
    fun setOverlayFont(f: String) = updateSelectedOverlay { it.copy(fontName = f) }
    fun setOverlayColor(c: Int) = updateSelectedOverlay { it.copy(color = c) }
    fun setOverlaySize(s: Float) = updateSelectedOverlay(true) { it.copy(size = s) }
    fun setOverlayPosition(id: String, xPct: Float, yPct: Float, commitUndo: Boolean = false) {
        if (commitUndo) recordUndo()
        _uiState.update {
            it.copy(
                project = it.project.copy(
                    selectedOverlayId = id,
                    textOverlays = it.project.textOverlays.map { o ->
                        if (o.id == id) o.copy(xPct = xPct.coerceIn(5f, 95f), yPct = yPct.coerceIn(5f, 95f)) else o
                    },
                )
            )
        }
    }
    fun toggleOverlayEffect(fx: TextEffect) = updateSelectedOverlay {
        val next = if (fx in it.effects) it.effects - fx else it.effects + fx
        it.copy(effects = next)
    }

    // Export & Batch Export
    fun startSingleExport() {
        val state = _uiState.value
        if (state.exportState.isExporting) return
        _uiState.update {
            it.copy(
                showExportDialog = true,
                exportState = ExportProgressState(
                    isExporting = true,
                    isBatch = false,
                    currentLabel = "Rendering ${state.project.aspect.shortLabel} (${state.settings.exportQuality}p MP4)…",
                    progress = 0f,
                ),
            )
        }
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            runCatching {
                exporter.exportMp4(
                    project = state.project,
                    aspect = state.project.aspect,
                    quality = state.settings.exportQuality,
                    fps = state.settings.exportFps,
                    isRealVideo = state.isRealVideo,
                ) { p ->
                    _uiState.update { s -> s.copy(exportState = s.exportState.copy(progress = p)) }
                }
            }.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState(
                            isExporting = false,
                            isBatch = false,
                            currentLabel = if (res.savedToGallery) "Saved to Movies/TechnoClip" else "Export ready",
                            progress = 1f,
                            completedFiles = listOf(res.displayName),
                            lastExportedPath = res.cacheFile.absolutePath,
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState(
                            isExporting = false,
                            error = err.localizedMessage ?: "Export failed",
                        )
                    )
                }
            }
        }
    }

    fun startBatchExport(ratios: List<AspectRatioOption>) {
        val state = _uiState.value
        if (state.exportState.isExporting || ratios.isEmpty()) return
        _uiState.update {
            it.copy(
                showExportDialog = true,
                exportState = ExportProgressState(
                    isExporting = true,
                    isBatch = true,
                    currentLabel = "Batch exporting ${ratios.size} formats…",
                    progress = 0f,
                ),
            )
        }
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            val doneNames = mutableListOf<String>()
            var lastPath: String? = null
            runCatching {
                ratios.forEachIndexed { idx, ratio ->
                    _uiState.update {
                        it.copy(exportState = it.exportState.copy(currentLabel = "Rendering ${ratio.shortLabel} (${idx + 1}/${ratios.size})…"))
                    }
                    val res = exporter.exportMp4(
                        project = state.project,
                        aspect = ratio,
                        quality = state.settings.exportQuality,
                        fps = state.settings.exportFps,
                        isRealVideo = state.isRealVideo,
                    ) { p ->
                        val overall = (idx + p) / ratios.size.toFloat()
                        _uiState.update { s -> s.copy(exportState = s.exportState.copy(progress = overall)) }
                    }
                    doneNames.add(res.displayName)
                    lastPath = res.cacheFile.absolutePath
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState(
                            isExporting = false,
                            isBatch = true,
                            currentLabel = "Exported ${doneNames.size} MP4 clips",
                            progress = 1f,
                            completedFiles = doneNames,
                            lastExportedPath = lastPath,
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState(
                            isExporting = false,
                            isBatch = true,
                            error = err.localizedMessage ?: "Batch export failed",
                        )
                    )
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        _uiState.update {
            it.copy(
                showExportDialog = false,
                exportState = ExportProgressState(),
            )
        }
    }

    fun shareExportedFile(path: String): Intent? {
        val ctx = getApplication<Application>()
        val file = File(path)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        exportJob?.cancel()
        speechRecognizer?.destroy()
        mediaManager.releaseAll()
    }
}
