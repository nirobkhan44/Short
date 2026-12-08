package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.TemplateCatalog
import com.example.model.ActiveDrawBox
import com.example.model.CaptionAnim
import com.example.model.EditorProjectState
import com.example.model.SocialPlatform
import com.example.model.SourceBox
import com.example.model.TextEffect
import com.example.model.WatermarkLayout
import com.example.model.WatermarkMode
import com.example.model.WatermarkStyle
import com.example.ui.theme.EditorFont
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class RenderAssets(
    val socialCustomBitmap: Bitmap? = null,
    val outroCustomBitmap: Bitmap? = null,
    val outroDefaultBitmap: Bitmap? = null,
)

class CompositionRenderer(private val context: Context) {

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val rectF = RectF()
    private val srcRect = Rect()
    private val dstRect = RectF()

    private fun typefaceFor(name: String, bold: Boolean = true): Typeface {
        val key = "$name:$bold"
        return typefaceCache.getOrPut(key) {
            val base = EditorFont.fromName(name).loadTypeface(context)
            if (bold) Typeface.create(base, Typeface.BOLD) else base
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun renderDemoSource(bitmap: Bitmap, t: Float) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        // Arena gradient background
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0xFF090D1A.toInt(), 0xFF121935.toInt(), 0xFF1B1136.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Perspective neon grid
        strokePaint.color = Color.argb(64, 47, 107, 255)
        strokePaint.strokeWidth = 2.2f
        val offset = (t * 140f) % 80f
        var x = -w
        while (x < w * 2f) {
            canvas.drawLine(w / 2f + (x - w / 2f) * 0.25f, h * 0.305f, x, h, strokePaint)
            x += w * 0.07f
        }
        var y = h * 0.305f
        while (y < h) {
            val span = h - h * 0.305f
            val yy = h * 0.305f + ((y - h * 0.305f + offset) % span)
            canvas.drawLine(0f, yy, w, yy, strokePaint)
            y += h * 0.076f
        }

        // Moving glowing targets
        for (i in 0 until 5) {
            val px = (210f + i * 165f + sin(t * 2.1f + i) * 45f) * (w / 1280f)
            val py = (260f + cos(t * 2.6f + i * 1.4f) * 110f) * (h / 720f)
            val r = (24f + sin(t * 5f + i) * 4f) * (w / 1280f)
            val glowColor = if (i % 2 == 0) 0xFFFACC15.toInt() else 0xFFEC4899.toInt()
            paint.shader = RadialGradient(px, py, r * 2.1f, glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(px, py, r * 2.1f, paint)
            paint.shader = null

            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 3f * (w / 1280f)
            canvas.drawCircle(px, py, r * 0.65f, strokePaint)
        }

        // Gameplay HUD top-left
        val s = w / 1280f
        paint.color = Color.argb(185, 10, 14, 26)
        rectF.set(28f * s, 26f * s, 290f * s, 86f * s)
        canvas.drawRoundRect(rectF, 12f * s, 12f * s, paint)

        textPaint.typeface = typefaceFor("Inter", bold = true)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = 0xFF22C55E.toInt()
        textPaint.textSize = 20f * s
        val combo = 12 + (abs(sin(t)) * 28f).toInt()
        canvas.drawText("COMBO x$combo", 46f * s, 54f * s, textPaint)

        textPaint.typeface = typefaceFor("JetBrains Mono", bold = true)
        textPaint.color = 0xFF94A3B8.toInt()
        textPaint.textSize = 14f * s
        canvas.drawText("SCORE ${48200 + (t * 1450).toInt()}", 46f * s, 75f * s, textPaint)

        // Facecam corner (bottom-right)
        val fx = 918f * s
        val fy = 385f * s
        val fw = 320f * s
        val fh = 285f * s
        canvas.save()
        clipPath.reset()
        rectF.set(fx, fy, fx + fw, fy + fh)
        clipPath.addRoundRect(rectF, 16f * s, 16f * s, Path.Direction.CW)
        canvas.clipPath(clipPath)

        paint.shader = LinearGradient(fx, fy, fx + fw, fy + fh, 0xFF1E1B4B.toInt(), 0xFF3B0764.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(rectF, paint)
        paint.shader = RadialGradient(
            fx + fw / 2f, fy + fh * 0.45f, 160f * s,
            Color.argb(122, 56, 189, 248), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(rectF, paint)
        paint.shader = null

        val bob = sin(t * 4.5f) * 4f * s
        val cx = fx + fw / 2f
        val cy = fy + 132f * s + bob

        // Shoulders
        paint.color = 0xFF0F172A.toInt()
        rectF.set(cx - 105f * s, fy + fh - 76f * s, cx + 105f * s, fy + fh + 96f * s)
        canvas.drawOval(rectF, paint)

        // Neck & head
        paint.color = 0xFFF1C29B.toInt()
        canvas.drawRect(cx - 18f * s, cy + 36f * s, cx + 18f * s, cy + 70f * s, paint)
        rectF.set(cx - 46f * s, cy - 54f * s, cx + 46f * s, cy + 54f * s)
        canvas.drawOval(rectF, paint)

        // Hair
        paint.color = 0xFF111827.toInt()
        rectF.set(cx - 48f * s, cy - 64f * s, cx + 48f * s, cy + 32f * s)
        canvas.drawArc(rectF, 165f, 210f, true, paint)

        // Headphones
        strokePaint.color = 0xFF2F6BFF.toInt()
        strokePaint.strokeWidth = 10f * s
        rectF.set(cx - 54f * s, cy - 60f * s, cx + 54f * s, cy + 48f * s)
        canvas.drawArc(rectF, 190f, 160f, false, strokePaint)

        paint.color = 0xFFEC4899.toInt()
        rectF.set(cx - 60f * s, cy - 18f * s, cx - 44f * s, cy + 22f * s)
        canvas.drawRoundRect(rectF, 8f * s, 8f * s, paint)
        rectF.set(cx + 44f * s, cy - 18f * s, cx + 60f * s, cy + 22f * s)
        canvas.drawRoundRect(rectF, 8f * s, 8f * s, paint)

        // Eyes
        val blink = if ((t % 3.2f) > 3.05f) 1.5f * s else 5f * s
        paint.color = 0xFF0F172A.toInt()
        rectF.set(cx - 21f * s, cy - 4f * s - blink, cx - 11f * s, cy - 4f * s + blink)
        canvas.drawOval(rectF, paint)
        rectF.set(cx + 11f * s, cy - 4f * s - blink, cx + 21f * s, cy - 4f * s + blink)
        canvas.drawOval(rectF, paint)

        // Mouth talking
        val mouthOpen = (3f + abs(sin(t * 9.5f)) * 8f) * s
        paint.color = 0xFF9F1239.toInt()
        rectF.set(cx - 12f * s, cy + 22f * s - mouthOpen, cx + 12f * s, cy + 22f * s + mouthOpen)
        canvas.drawOval(rectF, paint)

        canvas.restore()
    }

    fun renderSourceMonitor(
        canvas: Canvas,
        width: Float,
        height: Float,
        sourceBitmap: Bitmap,
        project: EditorProjectState,
    ) {
        dstRect.set(0f, 0f, width, height)
        canvas.drawBitmap(sourceBitmap, null, dstRect, paint)

        fun drawBox(box: SourceBox, color: Int, fillAlpha: Int, label: String, isActive: Boolean, showZoom: Boolean) {
            val x = box.x * width
            val y = box.y * height
            val bw = box.w * width
            val bh = box.h * height

            paint.color = Color.argb(fillAlpha, Color.red(color), Color.green(color), Color.blue(color))
            canvas.drawRect(x, y, x + bw, y + bh, paint)

            strokePaint.color = color
            strokePaint.strokeWidth = if (isActive) 4f else 2.5f
            canvas.drawRect(x, y, x + bw, y + bh, strokePaint)

            // Corner handles
            val hs = 12f
            val corners = listOf(
                x to y,
                (x + bw) to y,
                x to (y + bh),
                (x + bw) to (y + bh),
            )
            corners.forEach { (hx, hy) ->
                paint.color = Color.WHITE
                canvas.drawRect(hx - hs / 2f, hy - hs / 2f, hx + hs / 2f, hy + hs / 2f, paint)
                strokePaint.color = color
                strokePaint.strokeWidth = 2.5f
                canvas.drawRect(hx - hs / 2f, hy - hs / 2f, hx + hs / 2f, hy + hs / 2f, strokePaint)
            }

            // Label pill
            val tagText = if (showZoom) "$label · ${box.zoomLabel()}" else label
            textPaint.typeface = typefaceFor("Inter", bold = true)
            textPaint.textSize = 22f
            textPaint.textAlign = Paint.Align.LEFT
            val tw = textPaint.measureText(tagText) + 22f
            val ty = if (y > 40f) y - 34f else y + 8f
            paint.color = color
            rectF.set(x, ty, x + tw, ty + 28f)
            canvas.drawRoundRect(rectF, 8f, 8f, paint)
            textPaint.color = Color.WHITE
            canvas.drawText(tagText, x + 11f, ty + 20f, textPaint)

            if (isActive) {
                val hint = "drag to move · corners to resize"
                textPaint.textSize = 18f
                val hw = textPaint.measureText(hint) + 20f
                val hy = if (y + bh - 34f > y + 34f) y + bh - 34f else (y + bh + 6f).coerceAtMost(height - 30f)
                paint.color = Color.argb(205, 9, 11, 16)
                rectF.set(x + 6f, hy, x + 6f + hw, hy + 26f)
                canvas.drawRoundRect(rectF, 6f, 6f, paint)
                textPaint.color = 0xFFE2E8F0.toInt()
                canvas.drawText(hint, x + 16f, hy + 19f, textPaint)
            }
        }

        drawBox(
            box = project.mainBox,
            color = 0xFF22C55E.toInt(),
            fillAlpha = 22,
            label = "Main",
            isActive = project.activeDrawBox == ActiveDrawBox.MAIN,
            showZoom = false,
        )
        drawBox(
            box = project.faceBox,
            color = 0xFF3B82F6.toInt(),
            fillAlpha = 28,
            label = "Facecam",
            isActive = project.activeDrawBox == ActiveDrawBox.FACE,
            showZoom = true,
        )
    }

    fun renderProgramFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        sourceBitmap: Bitmap,
        project: EditorProjectState,
        currentTime: Float,
        layoutBlend: Float,
        assets: RenderAssets,
        forceOutro: Boolean = false,
    ) {
        canvas.drawColor(Color.BLACK)
        val s = width / 540f
        val frameRad = project.framing.frameCorner * s

        canvas.save()
        if (frameRad > 0f) {
            clipPath.reset()
            rectF.set(0f, 0f, width, height)
            clipPath.addRoundRect(rectF, frameRad, frameRad, Path.Direction.CW)
            canvas.clipPath(clipPath)
        }

        val inOutroTime = project.outro.enabled && currentTime >= project.trimEnd
        if (forceOutro || inOutroTime || project.outro.previewForce) {
            renderOutro(canvas, width, height, project, assets)
            canvas.restore()
            return
        }

        val splitH = height * (project.framing.splitRatio / 100f)

        // Main Video slot: interpolates from bottom split slot (blend = 0) to full frame (blend = 1)
        val mainY = lerp(splitH, 0f, layoutBlend)
        val mainH = lerp(height - splitH, height, layoutBlend)
        drawCroppedSlot(
            canvas = canvas,
            source = sourceBitmap,
            box = project.mainBox,
            dx = 0f,
            dy = mainY,
            dw = width,
            dh = mainH,
            scale = project.framing.mainScale,
            panX = project.framing.mainPosX,
            panY = project.framing.mainPosY,
            mirror = false,
        )

        // Facecam slot: interpolates from top split slot (blend = 0) to PIP box (blend = 1)
        val pipW = (project.pip.sizePct / 100f) * width
        val pipH = if (project.pip.shape == com.example.model.PipShape.CIRCLE) pipW else pipW * 1.18f
        val pipX = (project.pip.xPct / 100f) * width
        val pipY = (project.pip.yPct / 100f) * height

        val fx = lerp(0f, pipX, layoutBlend)
        val fy = lerp(0f, pipY, layoutBlend)
        val fw = lerp(width, pipW, layoutBlend)
        val fh = lerp(splitH, pipH, layoutBlend)
        val rad = if (project.pip.shape == com.example.model.PipShape.CIRCLE) {
            lerp(0f, min(fw, fh) / 2f, layoutBlend)
        } else {
            lerp(0f, project.pip.roundness * s, layoutBlend)
        }

        // Shadow under PIP
        if (layoutBlend > 0.05f && project.pip.shadow) {
            paint.color = Color.argb((140 * layoutBlend).toInt().coerceIn(0, 255), 0, 0, 0)
            paint.maskFilter = BlurMaskFilter(14f * s * layoutBlend.coerceAtLeast(0.1f), BlurMaskFilter.Blur.NORMAL)
            rectF.set(fx, fy + 6f * s * layoutBlend, fx + fw, fy + fh + 6f * s * layoutBlend)
            canvas.drawRoundRect(rectF, rad, rad, paint)
            paint.maskFilter = null
        }

        // Clipped facecam draw
        canvas.save()
        clipPath.reset()
        rectF.set(fx, fy, fx + fw, fy + fh)
        clipPath.addRoundRect(rectF, rad, rad, Path.Direction.CW)
        canvas.clipPath(clipPath)
        drawCroppedSlot(
            canvas = canvas,
            source = sourceBitmap,
            box = project.faceBox,
            dx = fx,
            dy = fy,
            dw = fw,
            dh = fh,
            scale = project.framing.faceScale,
            panX = project.framing.facePosX,
            panY = project.framing.facePosY,
            mirror = project.pip.mirror,
        )
        canvas.restore()

        // PIP border
        if (layoutBlend > 0.05f && project.pip.borderWidth > 0f) {
            strokePaint.color = project.pip.borderColor
            strokePaint.alpha = (255 * layoutBlend).toInt().coerceIn(0, 255)
            strokePaint.strokeWidth = project.pip.borderWidth * s
            rectF.set(fx, fy, fx + fw, fy + fh)
            canvas.drawRoundRect(rectF, rad, rad, strokePaint)
            strokePaint.alpha = 255
        }

        // Split divider line
        if (layoutBlend < 0.95f) {
            paint.color = Color.argb(((1f - layoutBlend) * 58).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawRect(0f, splitH - 1f * s, width, splitH + 1f * s, paint)
        }

        // Overlays
        renderSocialPostCard(canvas, width, height, project, assets)
        renderTextOverlays(canvas, width, height, project, currentTime)
        renderSubtitles(canvas, width, height, project, currentTime)
        renderWatermark(canvas, width, height, project)
        renderProgressBar(canvas, width, height, project, currentTime)

        canvas.restore()
    }

    private fun drawCroppedSlot(
        canvas: Canvas,
        source: Bitmap,
        box: SourceBox,
        dx: Float,
        dy: Float,
        dw: Float,
        dh: Float,
        scale: Float,
        panX: Float,
        panY: Float,
        mirror: Boolean,
    ) {
        if (dw <= 1f || dh <= 1f) return
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val sx = (box.x * sw).toInt().coerceIn(0, source.width - 1)
        val sy = (box.y * sh).toInt().coerceIn(0, source.height - 1)
        val cropW = (box.w * sw).toInt().coerceIn(1, source.width - sx)
        val cropH = (box.h * sh).toInt().coerceIn(1, source.height - sy)

        val slotRatio = dw / dh
        val cropRatio = cropW.toFloat() / cropH.toFloat()
        val drawW: Float
        val drawH: Float
        if (cropRatio > slotRatio) {
            drawH = dh * scale
            drawW = drawH * cropRatio
        } else {
            drawW = dw * scale
            drawH = drawW / cropRatio
        }
        val cx = dx + dw / 2f + (panX / 100f) * dw
        val cy = dy + dh / 2f + (panY / 100f) * dh

        canvas.save()
        canvas.clipRect(dx, dy, dx + dw, dy + dh)
        canvas.translate(cx, cy)
        if (mirror) canvas.scale(-1f, 1f)
        srcRect.set(sx, sy, sx + cropW, sy + cropH)
        dstRect.set(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        canvas.restore()
    }

    private fun renderSocialPostCard(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
        assets: RenderAssets,
    ) {
        val sc = project.socialCard
        if (!sc.enabled && !sc.previewForce) return
        val s = width / 540f
        val cardW = min(width * 0.86f, 460f * s)
        val cx = (sc.xPct / 100f) * width
        val cy = (sc.yPct / 100f) * height

        val customBmp = assets.socialCustomBitmap
        if (sc.hasCustomImage && customBmp != null) {
            val ratio = customBmp.height.toFloat() / customBmp.width.toFloat().coerceAtLeast(1f)
            val ch = cardW * ratio
            canvas.save()
            clipPath.reset()
            rectF.set(cx - cardW / 2f, cy, cx + cardW / 2f, cy + ch)
            clipPath.addRoundRect(rectF, 14f * s, 14f * s, Path.Direction.CW)
            canvas.clipPath(clipPath)
            canvas.drawBitmap(customBmp, null, rectF, paint)
            canvas.restore()
            return
        }

        val card = TemplateCatalog.socialPostCards.firstOrNull { it.id == sc.selectedId }
            ?: TemplateCatalog.socialPostCards.first()
        val pad = 14f * s
        val cardH = 116f * s
        val x = cx - cardW / 2f
        val y = cy

        // Shadow
        paint.color = Color.argb(115, 0, 0, 0)
        paint.maskFilter = BlurMaskFilter(14f * s, BlurMaskFilter.Blur.NORMAL)
        rectF.set(x, y + 5f * s, x + cardW, y + cardH + 5f * s)
        canvas.drawRoundRect(rectF, 14f * s, 14f * s, paint)
        paint.maskFilter = null

        // Card fill
        paint.color = if (card.isDark) Color.argb(240, 17, 20, 29) else Color.argb(245, 255, 255, 255)
        rectF.set(x, y, x + cardW, y + cardH)
        canvas.drawRoundRect(rectF, 14f * s, 14f * s, paint)

        strokePaint.color = if (card.isDark) Color.argb(36, 255, 255, 255) else Color.argb(32, 15, 23, 42)
        strokePaint.strokeWidth = 1.2f * s
        canvas.drawRoundRect(rectF, 14f * s, 14f * s, strokePaint)

        // Avatar
        val avR = 18f * s
        val avX = x + pad + avR
        val avY = y + pad + avR
        paint.color = card.avatarBg
        canvas.drawCircle(avX, avY, avR, paint)

        textPaint.typeface = typefaceFor("Inter", bold = true)
        textPaint.color = Color.WHITE
        textPaint.textSize = 12f * s
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(card.initials, avX, avY + 4.5f * s, textPaint)

        // Name & handle
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = if (card.isDark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
        textPaint.textSize = 13f * s
        canvas.drawText(card.name, avX + avR + 10f * s, y + pad + 15f * s, textPaint)
        val nameW = textPaint.measureText(card.name)

        if (card.verified) {
            val vx = avX + avR + 18f * s + nameW
            val vy = y + pad + 10f * s
            paint.color = 0xFF1D9BF0.toInt()
            canvas.drawCircle(vx, vy, 6.5f * s, paint)
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 1.6f * s
            canvas.drawLine(vx - 3f * s, vy, vx - 0.5f * s, vy + 2.5f * s, strokePaint)
            canvas.drawLine(vx - 0.5f * s, vy + 2.5f * s, vx + 3.5f * s, vy - 2.5f * s, strokePaint)
        }

        textPaint.typeface = typefaceFor("Inter", bold = false)
        textPaint.color = if (card.isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
        textPaint.textSize = 11f * s
        canvas.drawText(card.handle, avX + avR + 10f * s, y + pad + 31f * s, textPaint)

        // Platform mark
        textPaint.typeface = typefaceFor("Inter", bold = true)
        textPaint.color = if (card.isDark) 0xFFE2E8F0.toInt() else 0xFF0F172A.toInt()
        textPaint.textSize = 13f * s
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(if (card.platform == "X") "𝕏" else "IG", x + cardW - pad, y + pad + 16f * s, textPaint)

        // Wrapped comment
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = typefaceFor("Inter", bold = false)
        textPaint.color = if (card.isDark) 0xFFF1F5F9.toInt() else 0xFF1E293B.toInt()
        textPaint.textSize = 13.5f * s
        val maxLineW = cardW - pad * 2f
        val words = card.comment.split(" ")
        var line = ""
        var ly = y + pad + 56f * s
        for (w in words) {
            val test = if (line.isEmpty()) w else "$line $w"
            if (textPaint.measureText(test) > maxLineW && line.isNotEmpty()) {
                canvas.drawText(line, x + pad, ly, textPaint)
                line = w
                ly += 18f * s
            } else {
                line = test
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, x + pad, ly, textPaint)
        }
    }

    private fun renderSubtitles(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
        t: Float,
    ) {
        val sub = project.subtitles.firstOrNull { t >= it.start && t <= it.end } ?: return
        val trimmed = sub.text.trim()
        if (trimmed.isEmpty()) return

        val tpl = TemplateCatalog.captionTemplates.firstOrNull { it.id == project.captionTemplateId }
            ?: TemplateCatalog.captionTemplates.first()
        val s = width / 540f
        val rawWords = trimmed.split(Regex("\\s+"))
        val prog = ((t - sub.start) / max(0.1f, sub.end - sub.start)).coerceIn(0f, 0.999f)
        val activeIdx = (prog * rawWords.size).toInt().coerceIn(0, rawWords.lastIndex)
        val wordPhase = (prog * rawWords.size) % 1f

        val fontSize = 29f * s
        val tf = typefaceFor(tpl.fontName, bold = true)
        textPaint.typeface = tf
        textPaint.textSize = fontSize
        textPaint.textAlign = Paint.Align.CENTER

        val words = rawWords.map { if (tpl.uppercase) it.uppercase() else it }
        val spaceW = 10f * s
        val maxRowW = width * 0.86f

        data class WordMeasure(val word: String, val idx: Int, val w: Float)

        val lines = mutableListOf<List<WordMeasure>>()
        var curLine = mutableListOf<WordMeasure>()
        var curW = 0f
        words.forEachIndexed { idx, word ->
            val ww = textPaint.measureText(word)
            if (curLine.isNotEmpty() && curW + spaceW + ww > maxRowW) {
                lines.add(curLine)
                curLine = mutableListOf(WordMeasure(word, idx, ww))
                curW = ww
            } else {
                curLine.add(WordMeasure(word, idx, ww))
                curW += (if (curLine.size > 1) spaceW else 0f) + ww
            }
        }
        if (curLine.isNotEmpty()) lines.add(curLine)

        val lineH = fontSize * 1.42f
        val baseCenterY = height * 0.74f - ((lines.size - 1) * lineH) / 2f

        lines.forEachIndexed { lIdx, line ->
            val totalW = line.sumOf { it.w.toDouble() }.toFloat() + max(0, line.size - 1) * spaceW
            var wx = (width - totalW) / 2f
            val wy = baseCenterY + lIdx * lineH

            line.forEach { item ->
                val isActive = item.idx == activeIdx
                val bounceAmt = if (isActive) {
                    when (tpl.anim) {
                        CaptionAnim.BOUNCE -> sin(min(1f, wordPhase * 2.2f) * PI.toFloat()) * 0.24f
                        CaptionAnim.POP -> 0.16f
                        CaptionAnim.GLOW, CaptionAnim.NONE -> 0.08f
                    }
                } else 0f
                val wordScale = 1f + bounceAmt
                val jumpY = if (isActive && tpl.anim == CaptionAnim.BOUNCE) {
                    -sin(min(1f, wordPhase * 2.2f) * PI.toFloat()) * 8f * s
                } else 0f

                canvas.save()
                canvas.translate(wx + item.w / 2f, wy + jumpY)
                canvas.scale(wordScale, wordScale)

                if (isActive && tpl.boxColor != Color.TRANSPARENT) {
                    val padX = 8f * s
                    val padY = 5f * s
                    paint.color = tpl.boxColor
                    rectF.set(-item.w / 2f - padX, -fontSize / 2f - padY, item.w / 2f + padX, fontSize / 2f + padY)
                    canvas.drawRoundRect(rectF, 8f * s, 8f * s, paint)
                }

                // Stroke outline
                val baselineOffset = fontSize * 0.34f
                textPaint.style = Paint.Style.STROKE
                textPaint.strokeJoin = Paint.Join.ROUND
                textPaint.strokeWidth = 5f * s
                textPaint.color = 0xFF090B10.toInt()
                if (tpl.anim == CaptionAnim.GLOW) {
                    textPaint.setShadowLayer((if (isActive) 18f else 8f) * s, 0f, 0f, if (isActive) tpl.activeColor else tpl.color)
                } else {
                    textPaint.setShadowLayer(8f * s, 0f, 3f * s, Color.argb(185, 0, 0, 0))
                }
                canvas.drawText(item.word, 0f, baselineOffset, textPaint)

                // Fill
                textPaint.style = Paint.Style.FILL
                textPaint.clearShadowLayer()
                textPaint.color = if (isActive) tpl.activeColor else tpl.color
                canvas.drawText(item.word, 0f, baselineOffset, textPaint)

                canvas.restore()
                wx += item.w + spaceW
            }
        }
    }

    private fun renderTextOverlays(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
        t: Float,
    ) {
        val s = width / 540f
        project.textOverlays.forEach { ov ->
            val trimmed = ov.text.trim()
            if (trimmed.isEmpty()) return@forEach
            val fx = ov.effects
            val scaleAnim = if (TextEffect.POP in fx) 1f + sin(t * 6f) * 0.05f else 1f
            val yOffset = if (TextEffect.BOUNCE in fx) -abs(sin(t * 4.5f)) * 8f * s else 0f
            val cx = (ov.xPct / 100f) * width
            val cy = (ov.yPct / 100f) * height + yOffset
            val fSize = ov.size * s

            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(scaleAnim, scaleAnim)
            textPaint.typeface = typefaceFor(ov.fontName, bold = true)
            textPaint.textSize = fSize
            textPaint.textAlign = Paint.Align.CENTER

            if (TextEffect.CONTRAST in fx) {
                val tw = textPaint.measureText(trimmed)
                paint.color = Color.argb(200, 9, 11, 16)
                rectF.set(-tw / 2f - 14f * s, -fSize / 2f - 8f * s, tw / 2f + 14f * s, fSize / 2f + 8f * s)
                canvas.drawRoundRect(rectF, 10f * s, 10f * s, paint)
            }

            if (TextEffect.BLUR in fx) {
                textPaint.maskFilter = BlurMaskFilter(2.2f * s, BlurMaskFilter.Blur.NORMAL)
            } else {
                textPaint.maskFilter = null
            }

            val baselineOffset = fSize * 0.34f
            textPaint.style = Paint.Style.STROKE
            textPaint.strokeJoin = Paint.Join.ROUND
            textPaint.strokeWidth = 4f * s
            textPaint.color = Color.argb(215, 0, 0, 0)
            if (TextEffect.GLOW in fx) {
                textPaint.setShadowLayer(18f * s, 0f, 0f, ov.color)
            } else if (TextEffect.SHADOW in fx) {
                textPaint.setShadowLayer(10f * s, 0f, 4f * s, Color.argb(205, 0, 0, 0))
            } else {
                textPaint.clearShadowLayer()
            }
            canvas.drawText(trimmed, 0f, baselineOffset, textPaint)

            textPaint.style = Paint.Style.FILL
            textPaint.clearShadowLayer()
            textPaint.color = ov.color
            canvas.drawText(trimmed, 0f, baselineOffset, textPaint)
            textPaint.maskFilter = null
            canvas.restore()
        }
    }

    private fun renderWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
    ) {
        val wm = project.watermark
        if (wm.mode == WatermarkMode.NONE) return
        val s = width / 540f
        val x = (wm.xPct / 100f) * width
        val y = (wm.yPct / 100f) * height
        val fontSize = wm.size * s
        val headerSize = max(10f * s, fontSize * 0.56f)
        val iconSize = max(16f * s, fontSize * 0.92f)
        val alpha = ((wm.opacity / 100f) * 255).toInt().coerceIn(12, 255)

        val showSocial = wm.mode == WatermarkMode.SOCIAL || wm.mode == WatermarkMode.BOTH
        val showHash = wm.mode == WatermarkMode.HASHTAG || wm.mode == WatermarkMode.BOTH

        var curY = y
        val pillPad = 10f * s

        if (wm.style == WatermarkStyle.DARK || wm.style == WatermarkStyle.LIGHT) {
            val boxW = min(width - x - 12f * s, 270f * s)
            val rows = (if (showSocial) (if (wm.layout == WatermarkLayout.ROW) 1 else wm.groups.size) else 0) +
                (if (showHash) 1 else 0)
            val headerH = if (showSocial && wm.headerText.isNotBlank()) headerSize + 6f * s else 0f
            val boxH = headerH + rows * (iconSize + 8f * s) + pillPad * 1.4f
            paint.color = if (wm.style == WatermarkStyle.DARK) {
                Color.argb((alpha * 0.82f).toInt(), 9, 11, 16)
            } else {
                Color.argb((alpha * 0.90f).toInt(), 255, 255, 255)
            }
            rectF.set(x - pillPad, curY - pillPad, x - pillPad + boxW, curY - pillPad + boxH)
            canvas.drawRoundRect(rectF, 10f * s, 10f * s, paint)
        }

        val textColor = if (wm.style == WatermarkStyle.LIGHT) 0xFF0F172A.toInt() else wm.color

        fun drawOutlinedText(txt: String, tx: Float, ty: Float, size: Float, fontName: String) {
            textPaint.typeface = typefaceFor(fontName, bold = true)
            textPaint.textSize = size
            textPaint.textAlign = Paint.Align.LEFT
            val baseY = ty + size * 0.34f
            if (wm.style == WatermarkStyle.STICKER) {
                textPaint.style = Paint.Style.STROKE
                textPaint.strokeJoin = Paint.Join.ROUND
                textPaint.strokeWidth = max(3f, size * 0.24f)
                textPaint.color = Color.argb(alpha, 9, 11, 16)
                canvas.drawText(txt, tx, baseY, textPaint)
            }
            textPaint.style = Paint.Style.FILL
            textPaint.color = Color.argb(alpha, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            canvas.drawText(txt, tx, baseY, textPaint)
        }

        if (showSocial) {
            if (wm.headerText.isNotBlank()) {
                drawOutlinedText(wm.headerText.trim(), x, curY + headerSize * 0.4f, headerSize, "Inter")
                curY += headerSize + 8f * s
            }
            if (wm.layout == WatermarkLayout.ROW) {
                var curX = x
                wm.groups.forEach { g ->
                    g.platforms.forEach { plat ->
                        drawPlatformIcon(canvas, plat, curX, curY, iconSize, alpha)
                        curX += iconSize + 4f * s
                    }
                    val handle = g.handle.ifBlank { "HANDLE" }
                    drawOutlinedText(handle, curX + 4f * s, curY + iconSize / 2f + 1f, fontSize, wm.fontName)
                    textPaint.typeface = typefaceFor(wm.fontName, bold = true)
                    textPaint.textSize = fontSize
                    curX += textPaint.measureText(handle) + 16f * s
                }
                curY += iconSize + 8f * s
            } else {
                wm.groups.forEach { g ->
                    var curX = x
                    g.platforms.forEach { plat ->
                        drawPlatformIcon(canvas, plat, curX, curY, iconSize, alpha)
                        curX += iconSize + 4f * s
                    }
                    val handle = g.handle.ifBlank { "HANDLE" }
                    drawOutlinedText(handle, curX + 5f * s, curY + iconSize / 2f + 1f, fontSize, wm.fontName)
                    curY += iconSize + 8f * s
                }
            }
        }

        if (showHash && wm.hashtag.isNotBlank()) {
            drawOutlinedText(wm.hashtag.trim(), x, curY + fontSize * 0.4f, fontSize * 0.85f, wm.fontName)
        }
    }

    private fun drawPlatformIcon(
        canvas: Canvas,
        platform: SocialPlatform,
        x: Float,
        y: Float,
        size: Float,
        alpha: Int,
    ) {
        val bg = when (platform) {
            SocialPlatform.YOUTUBE -> 0xFFFF0000.toInt()
            SocialPlatform.KICK -> 0xFF53FC18.toInt()
            SocialPlatform.TIKTOK -> 0xFF111827.toInt()
            SocialPlatform.INSTAGRAM -> 0xFFE1306C.toInt()
            SocialPlatform.FACEBOOK -> 0xFF1877F2.toInt()
            SocialPlatform.X -> 0xFF090B10.toInt()
        }
        val r = size * 0.22f
        paint.color = Color.argb(alpha, Color.red(bg), Color.green(bg), Color.blue(bg))
        rectF.set(x, y, x + size, y + size)
        canvas.drawRoundRect(rectF, r, r, paint)

        strokePaint.color = Color.argb((alpha * 0.65f).toInt(), 255, 255, 255)
        strokePaint.strokeWidth = max(1f, size * 0.07f)
        canvas.drawRoundRect(rectF, r, r, strokePaint)

        if (platform == SocialPlatform.YOUTUBE) {
            paint.color = Color.argb(alpha, 255, 255, 255)
            clipPath.reset()
            clipPath.moveTo(x + size * 0.38f, y + size * 0.30f)
            clipPath.lineTo(x + size * 0.72f, y + size * 0.50f)
            clipPath.lineTo(x + size * 0.38f, y + size * 0.70f)
            clipPath.close()
            canvas.drawPath(clipPath, paint)
        } else if (platform == SocialPlatform.INSTAGRAM) {
            strokePaint.color = Color.argb(alpha, 255, 255, 255)
            strokePaint.strokeWidth = size * 0.09f
            rectF.set(x + size * 0.24f, y + size * 0.24f, x + size * 0.76f, y + size * 0.76f)
            canvas.drawRoundRect(rectF, size * 0.14f, size * 0.14f, strokePaint)
            canvas.drawCircle(x + size * 0.5f, y + size * 0.5f, size * 0.13f, strokePaint)
        } else {
            val glyph = when (platform) {
                SocialPlatform.TIKTOK -> "♪"
                SocialPlatform.FACEBOOK -> "f"
                SocialPlatform.KICK -> "K"
                else -> "𝕏"
            }
            val fg = if (platform == SocialPlatform.KICK) Color.BLACK else Color.WHITE
            textPaint.typeface = typefaceFor("Inter", bold = true)
            textPaint.textSize = size * 0.58f
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.style = Paint.Style.FILL
            textPaint.color = Color.argb(alpha, Color.red(fg), Color.green(fg), Color.blue(fg))
            canvas.drawText(glyph, x + size / 2f, y + size * 0.68f, textPaint)
        }
    }

    private fun renderProgressBar(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
        t: Float,
    ) {
        val pb = project.progressBar
        if (!pb.enabled) return
        val s = width / 540f
        val x = (pb.xPct / 100f) * width
        val y = (pb.yPct / 100f) * height
        val barW = max(80f * s, width - x * 2f)
        val barH = 7f * s
        val span = max(0.1f, project.trimEnd - project.trimStart)
        val pct = ((t - project.trimStart) / span).coerceIn(0f, 1f)

        paint.color = Color.argb(62, 255, 255, 255)
        rectF.set(x, y - barH / 2f, x + barW, y + barH / 2f)
        canvas.drawRoundRect(rectF, pb.radius * s, pb.radius * s, paint)

        paint.color = pb.color
        rectF.set(x, y - barH / 2f, x + max(barH, barW * pct), y + barH / 2f)
        canvas.drawRoundRect(rectF, pb.radius * s, pb.radius * s, paint)
    }

    private fun renderOutro(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: EditorProjectState,
        assets: RenderAssets,
    ) {
        val o = project.outro
        val s = width / 540f
        canvas.drawColor(o.bgColor)

        val img = assets.outroCustomBitmap ?: assets.outroDefaultBitmap
        val picDim = (o.picSize / 100f) * min(width, height)
        val px = (width - picDim) / 2f
        val py = height * 0.24f
        if (img != null) {
            canvas.save()
            val rad = (o.picRoundness / 100f) * picDim
            clipPath.reset()
            rectF.set(px, py, px + picDim, py + picDim)
            clipPath.addRoundRect(rectF, rad, rad, Path.Direction.CW)
            canvas.clipPath(clipPath)
            canvas.drawBitmap(img, null, rectF, paint)
            canvas.restore()
        }

        val fSize = o.fontSize * s
        val lineH = fSize * 1.28f
        var ty = py + picDim + 44f * s
        textPaint.typeface = typefaceFor(o.fontName, bold = true)
        textPaint.textSize = fSize
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.style = Paint.Style.FILL

        val lines = o.rawText.ifBlank { "Follow for more" }.split("\n")
        var globalWordIdx = 0
        lines.forEach { lineText ->
            val words = lineText.split(" ")
            val pieces = words.mapIndexed { idx, w ->
                val textWithSpace = if (idx < words.lastIndex) "$w " else w
                val col = o.wordColors[globalWordIdx] ?: o.defaultColor
                globalWordIdx++
                textWithSpace to col
            }
            val totalW = pieces.sumOf { textPaint.measureText(it.first).toDouble() }.toFloat()
            var tx = (width - totalW) / 2f
            pieces.forEach { (txt, col) ->
                textPaint.color = col
                canvas.drawText(txt, tx, ty + fSize * 0.34f, textPaint)
                tx += textPaint.measureText(txt)
            }
            ty += lineH
        }
    }
}
