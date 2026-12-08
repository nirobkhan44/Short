package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.AspectRatioOption
import com.example.model.EditorProjectState
import com.example.model.LayoutMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil

class Mp4Exporter(
    private val context: Context,
    private val renderer: CompositionRenderer,
    private val mediaManager: MediaManager,
) {
    data class ExportResult(
        val cacheFile: File,
        val displayName: String,
        val savedToGallery: Boolean,
    )

    suspend fun exportMp4(
        project: EditorProjectState,
        aspect: AspectRatioOption,
        quality: Int,
        fps: Int,
        isRealVideo: Boolean,
        onProgress: (Float) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        val (rawW, rawH) = aspect.exportDimensions(quality)
        val width = (rawW / 2) * 2
        val height = (rawH / 2) * 2

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = project.projectName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "TechnoClip" }
        val fileName = "${safeName}_${aspect.shortLabel.replace(":", "x")}_${System.currentTimeMillis() / 1000}.mp4"
        val outFile = File(exportDir, fileName)

        val clipSpan = (project.trimEnd - project.trimStart).coerceAtLeast(0.5f)
        val totalExportSec = clipSpan + if (project.outro.enabled) project.outro.duration else 0f
        val totalFrames = ceil(totalExportSec * fps).toInt().coerceAtLeast(1)
        val frameDurationUs = 1_000_000L / fps
        val layoutBlend = if (project.layoutMode == LayoutMode.PIP) 1f else 0f

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, if (quality >= 1080) 6_000_000 else 3_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        encoder.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()
        var muxedFrameIndex = 0L

        val assets = RenderAssets(
            socialCustomBitmap = mediaManager.socialCustomBitmap,
            outroCustomBitmap = mediaManager.outroCustomBitmap,
            outroDefaultBitmap = mediaManager.outroDefaultBitmap,
        )
        val demoFrame = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) encoder.signalEndOfInputStream()
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encodedData = encoder.getOutputBuffer(outIndex)
                        if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = muxedFrameIndex * frameDurationUs
                            muxedFrameIndex++
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        try {
            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val t = project.trimStart + frameIdx.toFloat() / fps.toFloat()
                val sourceBmp = if (isRealVideo) {
                    mediaManager.getExactFrameForExport(t.coerceAtMost(project.duration)) ?: demoFrame
                } else {
                    renderer.renderDemoSource(demoFrame, t)
                    demoFrame
                }

                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.renderProgramFrame(
                        canvas = canvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        sourceBitmap = sourceBmp,
                        project = project,
                        currentTime = t,
                        layoutBlend = layoutBlend,
                        assets = assets,
                        forceOutro = false,
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
                onProgress(((frameIdx + 1).toFloat() / totalFrames.toFloat()).coerceIn(0f, 0.98f))
            }
            drainEncoder(endOfStream = true)
        } finally {
            demoFrame.recycle()
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }

        val savedGallery = saveToMediaStore(outFile, fileName)
        onProgress(1f)
        ExportResult(
            cacheFile = outFile,
            displayName = fileName,
            savedToGallery = savedGallery,
        )
    }

    private fun saveToMediaStore(sourceFile: File, displayName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/TechnoClip")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }
}
