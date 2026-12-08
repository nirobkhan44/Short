package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.AudioAttributes
import android.media.FaceDetector
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.model.SourceBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class MediaManager(private val context: Context) {

    val demoBitmap: Bitmap = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
    val outroDefaultBitmap: Bitmap = BitmapFactory.decodeResource(
        context.resources,
        R.drawable.img_outro_avatar_1796701437808,
    )

    @Volatile
    var socialCustomBitmap: Bitmap? = null
        private set

    @Volatile
    var outroCustomBitmap: Bitmap? = null
        private set

    @Volatile
    var videoUri: Uri? = null
        private set

    @Volatile
    var videoUrl: String? = null
        private set

    @Volatile
    var currentVideoFrame: Bitmap? = null
        private set

    private var retriever: MediaMetadataRetriever? = null
    private var videoPlayer: MediaPlayer? = null
    private var bgmPlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null
    private val sfxSoundIds = mutableMapOf<String, Int>()
    private var lastFetchedBucketMs: Long = -1L

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
    }

    fun generateDemoWaveform(buckets: Int = 180): List<Float> {
        return List(buckets) { i ->
            val beat = abs(sin(i * 0.28f)) * 0.55f + abs(cos(i * 0.71f)) * 0.35f
            (0.12f + beat).coerceIn(0.1f, 0.96f)
        }
    }

    data class LoadedVideoMetadata(
        val durationSec: Float,
        val width: Int,
        val height: Int,
        val ratioBadge: String,
        val waveform: List<Float>,
    )

    suspend fun loadLocalVideo(uri: Uri): LoadedVideoMetadata = withContext(Dispatchers.IO) {
        releaseVideo()
        videoUri = uri
        videoUrl = null

        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(context, uri)
        retriever = mmr

        val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15000L
        val vw = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        val vh = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val effW = if (rot == 90 || rot == 270) vh else vw
        val effH = if (rot == 90 || rot == 270) vw else vh

        currentVideoFrame = extractFrameInternal(mmr, 0L)
        lastFetchedBucketMs = 0L

        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            setDataSource(context, uri)
            prepare()
        }
        videoPlayer = mp

        val peaks = extractWaveformFromUri(uri) ?: generateDemoWaveform()
        val ratio = effW.toFloat() / effH.toFloat().coerceAtLeast(1f)
        val badge = when {
            abs(ratio - 16f / 9f) < 0.08f -> "16:9 Clip"
            abs(ratio - 9f / 16f) < 0.08f -> "9:16 Clip"
            abs(ratio - 1f) < 0.08f -> "1:1 Clip"
            else -> "$effW:$effH Clip"
        }

        LoadedVideoMetadata(
            durationSec = max(2f, durationMs / 1000f),
            width = effW,
            height = effH,
            ratioBadge = badge,
            waveform = peaks,
        )
    }

    suspend fun loadRemoteVideo(url: String): LoadedVideoMetadata = withContext(Dispatchers.IO) {
        releaseVideo()
        videoUri = null
        videoUrl = url

        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(url, emptyMap())
        retriever = mmr

        val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15000L
        val vw = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        val vh = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        currentVideoFrame = extractFrameInternal(mmr, 0L)
        lastFetchedBucketMs = 0L

        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            setDataSource(url)
            prepare()
        }
        videoPlayer = mp

        val ratio = vw.toFloat() / vh.toFloat().coerceAtLeast(1f)
        val badge = when {
            abs(ratio - 16f / 9f) < 0.08f -> "16:9 Clip"
            abs(ratio - 9f / 16f) < 0.08f -> "9:16 Clip"
            else -> "$vw:$vh Clip"
        }

        LoadedVideoMetadata(
            durationSec = max(2f, durationMs / 1000f),
            width = vw,
            height = vh,
            ratioBadge = badge,
            waveform = generateDemoWaveform(),
        )
    }

    private fun extractFrameInternal(mmr: MediaMetadataRetriever, timeUs: Long): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                mmr.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 960, 540)
            } else {
                mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun updateVideoFrameForTime(timeSec: Float) = withContext(Dispatchers.IO) {
        val mmr = retriever ?: return@withContext
        val bucketMs = ((timeSec * 1000f).toLong() / 120L) * 120L
        if (bucketMs == lastFetchedBucketMs && currentVideoFrame != null) return@withContext
        lastFetchedBucketMs = bucketMs
        val bmp = extractFrameInternal(mmr, bucketMs * 1000L)
        if (bmp != null) {
            currentVideoFrame = bmp
        }
    }

    fun getExactFrameForExport(timeSec: Float): Bitmap? {
        val mmr = retriever ?: return null
        return try {
            mmr.getFrameAtTime((timeSec * 1_000_000L).toLong(), MediaMetadataRetriever.OPTION_CLOSEST)
                ?: currentVideoFrame
        } catch (_: Throwable) {
            currentVideoFrame
        }
    }

    private fun extractWaveformFromUri(uri: Uri, buckets: Int = 180): List<Float>? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    break
                }
            }
            if (audioTrack == -1) return null
            extractor.selectTrack(audioTrack)

            val peaks = FloatArray(buckets)
            val buffer = ByteBuffer.allocate(8192)
            val durationUs = extractor.getTrackFormat(audioTrack).getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)

            var samples = 0
            while (samples < 600) {
                val read = extractor.readSampleData(buffer, 0)
                if (read < 0) break
                val sampleTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                val bucket = ((sampleTimeUs.toDouble() / durationUs.toDouble()) * buckets).toInt().coerceIn(0, buckets - 1)
                var peak = 0
                for (i in 0 until min(read, 256)) {
                    val v = abs(buffer.get(i).toInt())
                    if (v > peak) peak = v
                }
                peaks[bucket] = max(peaks[bucket], (peak / 128f).coerceIn(0.1f, 0.96f))
                buffer.clear()
                extractor.advance()
                samples++
            }
            peaks.map { if (it < 0.08f) 0.14f else it }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun suggestFaceBox(sourceBitmap: Bitmap): SourceBox? = withContext(Dispatchers.Default) {
        val maxFaces = 3
        val w = sourceBitmap.width
        val h = sourceBitmap.height
        val rgb565 = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val c = Canvas(rgb565)
        c.drawBitmap(sourceBitmap, 0f, 0f, null)

        val detector = FaceDetector(w, h, maxFaces)
        val faces = arrayOfNulls<FaceDetector.Face>(maxFaces)
        val count = detector.findFaces(rgb565, faces)
        rgb565.recycle()

        if (count <= 0) return@withContext null
        val face = faces[0] ?: return@withContext null
        val mid = android.graphics.PointF()
        face.getMidPoint(mid)
        val eyeDist = face.eyesDistance()
        val fw = (eyeDist * 3.8f) / w
        val fh = (eyeDist * 4.5f) / h
        val nx = (mid.x / w - fw / 2f).coerceIn(0f, 0.88f)
        val ny = (mid.y / h - fh * 0.45f).coerceIn(0f, 0.88f)
        SourceBox(
            x = nx,
            y = ny,
            w = fw.coerceIn(0.10f, 1f - nx),
            h = fh.coerceIn(0.10f, 1f - ny),
        )
    }

    suspend fun loadBitmapFromUri(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    fun setSocialCustomBitmap(bmp: Bitmap?) {
        socialCustomBitmap = bmp
    }

    fun setOutroCustomBitmap(bmp: Bitmap?) {
        outroCustomBitmap = bmp
    }

    fun loadBgmUri(uri: Uri) {
        runCatching { bgmPlayer?.release() }
        bgmPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(context, uri)
            isLooping = true
            prepare()
        }
    }

    fun loadSfx(id: String, uri: Uri) {
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val sid = soundPool?.load(afd, 1) ?: return
                sfxSoundIds[id] = sid
            }
        }
    }

    fun playSfx(id: String, volume: Float = 0.9f) {
        val sid = sfxSoundIds[id] ?: return
        soundPool?.play(sid, volume, volume, 1, 0, 1f)
    }

    fun syncAudioPlayback(isPlaying: Boolean, currentTimeSec: Float, trimEnd: Float, masterVolPct: Float, bgmVolPct: Float) {
        val master = (masterVolPct / 100f).coerceIn(0f, 1f)
        val bgm = (bgmVolPct / 100f).coerceIn(0f, 1f)

        videoPlayer?.let { vp ->
            runCatching {
                vp.setVolume(master, master)
                if (isPlaying && currentTimeSec < trimEnd) {
                    val targetMs = (currentTimeSec * 1000f).toInt()
                    if (abs(vp.currentPosition - targetMs) > 260) {
                        vp.seekTo(targetMs)
                    }
                    if (!vp.isPlaying) vp.start()
                } else {
                    if (vp.isPlaying) vp.pause()
                }
            }
        }

        bgmPlayer?.let { bp ->
            runCatching {
                bp.setVolume(bgm, bgm)
                if (isPlaying) {
                    if (!bp.isPlaying) bp.start()
                } else {
                    if (bp.isPlaying) bp.pause()
                }
            }
        }
    }

    fun seekAudio(timeSec: Float) {
        val ms = (timeSec * 1000f).toInt().coerceAtLeast(0)
        videoPlayer?.let { runCatching { it.seekTo(ms) } }
        bgmPlayer?.let { bp ->
            runCatching {
                val dur = bp.duration.coerceAtLeast(1)
                bp.seekTo(ms % dur)
            }
        }
    }

    fun releaseVideo() {
        runCatching { videoPlayer?.release() }
        videoPlayer = null
        runCatching { retriever?.release() }
        retriever = null
        currentVideoFrame = null
        videoUri = null
        videoUrl = null
        lastFetchedBucketMs = -1L
    }

    fun releaseAll() {
        releaseVideo()
        runCatching { bgmPlayer?.release() }
        bgmPlayer = null
        runCatching { soundPool?.release() }
        soundPool = null
    }
}
