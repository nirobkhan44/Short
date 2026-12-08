package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

enum class AspectRatioOption(
    val label: String,
    val shortLabel: String,
    val ratio: Float,
    val width720: Int,
    val height720: Int,
    val width1080: Int,
    val height1080: Int,
) {
    VERTICAL_9_16("9:16 Vertical", "9:16", 9f / 16f, 720, 1280, 1080, 1920),
    LANDSCAPE_16_9("16:9 Landscape", "16:9", 16f / 9f, 1280, 720, 1920, 1080),
    SQUARE_1_1("1:1 Square", "1:1", 1f, 720, 720, 1080, 1080),
    PORTRAIT_4_5("4:5 Portrait", "4:5", 4f / 5f, 720, 900, 1080, 1350);

    fun exportDimensions(quality: Int): Pair<Int, Int> {
        return if (quality >= 1080) width1080 to height1080 else width720 to height720
    }
}

enum class LayoutMode { SPLIT, PIP }

enum class ActiveDrawBox { MAIN, FACE }

enum class MonitorTab { PROGRAM, SOURCE }

enum class InspectorTab(val title: String) {
    FRAMING("Framing"),
    TEMPLATES("Templates"),
    TEXT("Text"),
}

data class SourceBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    fun zoomLabel(): String {
        val areaSqrt = kotlin.math.sqrt((w * h).coerceAtLeast(0.0064f))
        return String.format(java.util.Locale.US, "%.1fx", 1f / areaSqrt)
    }
}

enum class PipShape { CIRCLE, ROUNDED }

enum class PipCorner(val label: String) {
    TL("Top L"),
    TR("Top R"),
    BL("Bottom L"),
    BR("Bottom R"),
}

data class PipConfig(
    val shape: PipShape = PipShape.ROUNDED,
    val corner: PipCorner = PipCorner.TR,
    val xPct: Float = 68f,
    val yPct: Float = 6f,
    val sizePct: Float = 28f,
    val roundness: Float = 18f,
    val borderWidth: Float = 4f,
    val borderColor: Int = Color(0xFFFACC15).toArgb(),
    val mirror: Boolean = false,
    val shadow: Boolean = true,
)

data class FramingConfig(
    val mainScale: Float = 1.0f,
    val mainPosX: Float = 0f,
    val mainPosY: Float = 0f,
    val faceScale: Float = 1.25f,
    val facePosX: Float = 0f,
    val facePosY: Float = 0f,
    val splitRatio: Float = 38f,
    val frameCorner: Float = 0f,
)

data class ProgressBarConfig(
    val enabled: Boolean = true,
    val color: Int = Color(0xFF2F6BFF).toArgb(),
    val radius: Float = 4f,
    val xPct: Float = 4f,
    val yPct: Float = 96f,
)

data class SubtitleClip(
    val id: String,
    val start: Float,
    val end: Float,
    val text: String,
)

enum class CaptionAnim { BOUNCE, POP, GLOW, NONE }

data class CaptionTemplate(
    val id: Int,
    val num: String,
    val name: String,
    val category: String,
    val fontName: String,
    val color: Int,
    val activeColor: Int,
    val boxColor: Int,
    val anim: CaptionAnim,
    val uppercase: Boolean,
)

data class SocialPostCardTemplate(
    val id: String,
    val platform: String,
    val isDark: Boolean,
    val name: String,
    val handle: String,
    val verified: Boolean,
    val avatarBg: Int,
    val initials: String,
    val comment: String,
)

data class SocialCardConfig(
    val enabled: Boolean = false,
    val previewForce: Boolean = false,
    val selectedId: String = "x-dark",
    val xPct: Float = 50f,
    val yPct: Float = 12f,
    val hasCustomImage: Boolean = false,
)

data class OutroSpan(
    val text: String,
    val color: Int,
)

data class OutroConfig(
    val enabled: Boolean = false,
    val previewForce: Boolean = false,
    val duration: Float = 3.0f,
    val picSize: Float = 34f,
    val picRoundness: Float = 50f,
    val bgColor: Int = Color(0xFF0B0D12).toArgb(),
    val fontName: String = "Inter",
    val defaultColor: Int = Color.White.toArgb(),
    val fontSize: Float = 38f,
    val rawText: String = "Follow for more",
    val wordColors: Map<Int, Int> = emptyMap(),
)

enum class TextEffect(val label: String) {
    GLOW("Glow"),
    SHADOW("Shadow"),
    BLUR("Blur"),
    CONTRAST("Contrast"),
    BOUNCE("Bounce"),
    POP("Pop"),
}

data class TextOverlayItem(
    val id: String,
    val text: String,
    val fontName: String = "Montserrat",
    val color: Int = Color.White.toArgb(),
    val size: Float = 34f,
    val xPct: Float = 50f,
    val yPct: Float = 24f,
    val effects: Set<TextEffect> = setOf(TextEffect.SHADOW),
)

enum class WatermarkMode(val label: String) {
    NONE("None (Off)"),
    SOCIAL("Social Accounts"),
    HASHTAG("Hashtag"),
    BOTH("Social + Hashtag"),
}

enum class WatermarkStyle(val label: String) {
    STICKER("Sticker (Outline)"),
    DARK("Dark Pill"),
    LIGHT("Light Pill"),
    MINIMAL("Minimal"),
}

enum class WatermarkLayout(val label: String) { COLUMN("Column"), ROW("Row") }

enum class SocialPlatform(val displayName: String) {
    YOUTUBE("YouTube"),
    KICK("Kick"),
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    FACEBOOK("Facebook"),
    X("X"),
}

data class WatermarkGroup(
    val id: String,
    val platforms: List<SocialPlatform>,
    val handle: String,
)

data class WatermarkConfig(
    val mode: WatermarkMode = WatermarkMode.SOCIAL,
    val headerText: String = "Full episode out on",
    val style: WatermarkStyle = WatermarkStyle.STICKER,
    val layout: WatermarkLayout = WatermarkLayout.COLUMN,
    val groups: List<WatermarkGroup> = listOf(
        WatermarkGroup(
            id = "g1",
            platforms = listOf(SocialPlatform.YOUTUBE, SocialPlatform.TIKTOK),
            handle = "SUMANTKAEL",
        )
    ),
    val hashtag: String = "#technoclips #gaming",
    val fontName: String = "Luckiest Guy",
    val color: Int = Color.White.toArgb(),
    val size: Float = 20f,
    val xPct: Float = 6f,
    val yPct: Float = 84f,
    val opacity: Float = 100f,
)

data class SfxItem(
    val id: String,
    val name: String,
    val uriString: String,
    val cueTime: Float,
)

data class AudioConfig(
    val masterVol: Float = 85f,
    val bgmVol: Float = 35f,
    val bgmName: String = "None loaded",
    val bgmUriString: String? = null,
    val sfx: List<SfxItem> = emptyList(),
)

data class EditorSettings(
    val exportQuality: Int = 1080,
    val exportFps: Int = 30,
    val outroDuration: Float = 3.0f,
    val darkTheme: Boolean = true,
)

data class ExportProgressState(
    val isExporting: Boolean = false,
    val isBatch: Boolean = false,
    val currentLabel: String = "",
    val progress: Float = 0f,
    val completedFiles: List<String> = emptyList(),
    val lastExportedPath: String? = null,
    val error: String? = null,
)

data class EditorProjectState(
    val projectName: String = "Techno Clip Editor",
    val aspect: AspectRatioOption = AspectRatioOption.VERTICAL_9_16,
    val layoutMode: LayoutMode = LayoutMode.SPLIT,
    val trimActive: Boolean = false,
    val duration: Float = 20.0f,
    val trimStart: Float = 0.0f,
    val trimEnd: Float = 20.0f,
    val activeDrawBox: ActiveDrawBox = ActiveDrawBox.MAIN,
    val mainBox: SourceBox = SourceBox(0.12f, 0.06f, 0.56f, 0.88f),
    val faceBox: SourceBox = SourceBox(0.72f, 0.54f, 0.24f, 0.38f),
    val pip: PipConfig = PipConfig(),
    val framing: FramingConfig = FramingConfig(),
    val progressBar: ProgressBarConfig = ProgressBarConfig(),
    val captionTemplateId: Int = 1,
    val selectedSubId: String? = "sub1",
    val subtitles: List<SubtitleClip> = defaultSubtitles(),
    val socialCard: SocialCardConfig = SocialCardConfig(),
    val outro: OutroConfig = OutroConfig(),
    val selectedOverlayId: String? = "txt1",
    val textOverlays: List<TextOverlayItem> = listOf(TextOverlayItem(id = "txt1", text = "EPIC CLUTCH")),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val audio: AudioConfig = AudioConfig(),
) {
    fun totalTimelineDuration(): Float = duration + if (outro.enabled) outro.duration else 0f

    companion object {
        fun defaultSubtitles(): List<SubtitleClip> = listOf(
            SubtitleClip("sub1", 0.4f, 3.8f, "Watch how clean this vertical clip looks"),
            SubtitleClip("sub2", 4.1f, 7.9f, "Switch Split or PIP in a single click"),
            SubtitleClip("sub3", 8.3f, 12.6f, "Every caption word bounces right on beat"),
            SubtitleClip("sub4", 13.0f, 17.5f, "Ready to export straight from your device"),
        )
    }
}

data class EditorUiState(
    val project: EditorProjectState = EditorProjectState(),
    val currentTime: Float = 2.4f,
    val timelineZoom: Float = 1.0f,
    val isPlaying: Boolean = false,
    val finalPreview: Boolean = false,
    val layoutBlend: Float = 0f,
    val sourceLabel: String = "Demo Source",
    val sourceRatioBadge: String = "16:9 Clip",
    val isRealVideo: Boolean = false,
    val waveformPeaks: List<Float> = emptyList(),
    val activeMonitorTab: MonitorTab = MonitorTab.PROGRAM,
    val sourceCollapsed: Boolean = false,
    val activeInspectorTab: InspectorTab = InspectorTab.FRAMING,
    val captionCategoryFilter: String = "All",
    val isListeningSpeech: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val settings: EditorSettings = EditorSettings(),
    val exportState: ExportProgressState = ExportProgressState(),
    val showExportDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showUrlDialog: Boolean = false,
    val showFullscreenPreview: Boolean = false,
    val toastMessage: String? = null,
    val customSocialImageVersion: Int = 0,
    val customOutroImageVersion: Int = 0,
    val videoFrameTick: Long = 0L,
)
