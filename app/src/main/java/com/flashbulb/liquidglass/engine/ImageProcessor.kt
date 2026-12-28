package com.flashbulb.liquidglass.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.flashbulb.liquidglass.data.AspectPreset
import com.flashbulb.liquidglass.data.BoothMode
import com.flashbulb.liquidglass.data.FilterPreset
import com.flashbulb.liquidglass.data.FrameStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object ImageProcessor {

    /**
     * Rotates, optionally mirrors, center-crops to [aspect], and applies [filter] + grain + vignette.
     */
    fun processSingleShot(
        source: Bitmap,
        rotationDegrees: Int,
        mirror: Boolean,
        aspect: AspectPreset,
        filter: FilterPreset,
        filterIntensity: Float,
        addGrain: Boolean,
        addVignette: Boolean,
        maxLongEdge: Int = 1440
    ): Bitmap {
        val transform = Matrix()
        if (rotationDegrees != 0) {
            transform.postRotate(rotationDegrees.toFloat())
        }
        if (mirror) {
            transform.postScale(-1f, 1f)
        }
        val oriented = if (rotationDegrees != 0 || mirror) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, transform, true)
        } else {
            source
        }

        val targetRatio = aspect.widthRatio / aspect.heightRatio
        val srcRatio = oriented.width.toFloat() / oriented.height.toFloat()

        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = oriented.height
            cropW = (cropH * targetRatio).roundToInt().coerceAtMost(oriented.width)
        } else {
            cropW = oriented.width
            cropH = (cropW / targetRatio).roundToInt().coerceAtMost(oriented.height)
        }
        val cropX = ((oriented.width - cropW) / 2).coerceAtLeast(0)
        val cropY = ((oriented.height - cropH) / 2).coerceAtLeast(0)

        val scale = min(1f, maxLongEdge.toFloat() / maxOf(cropW, cropH).toFloat())
        val outW = (cropW * scale).roundToInt().coerceAtLeast(1)
        val outH = (cropH * scale).roundToInt().coerceAtLeast(1)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(filter.toColorMatrix(filterIntensity))

        val srcRect = Rect(cropX, cropY, cropX + cropW, cropY + cropH)
        val dstRect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
        canvas.drawBitmap(oriented, srcRect, dstRect, paint)

        if (addVignette) {
            drawVignette(canvas, outW.toFloat(), outH.toFloat(), 0.34f)
        }
        if (addGrain) {
            drawFilmGrain(canvas, outW, outH)
        }

        if (oriented !== source) {
            oriented.recycle()
        }
        return output
    }

    /**
     * Composes 1, 2, or 4 processed frames into a styled print or photo booth strip.
     */
    fun composePrint(
        shots: List<Bitmap>,
        mode: BoothMode,
        frame: FrameStyle,
        filterName: String,
        dateStamp: Boolean
    ): Bitmap {
        require(shots.isNotEmpty()) { "At least one shot is required" }

        if (mode == BoothMode.SINGLE && frame == FrameStyle.NONE) {
            if (!dateStamp) return shots.first().copy(Bitmap.Config.ARGB_8888, false)
            val copy = shots.first().copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(copy)
            drawDateStampOverlay(canvas, copy.width.toFloat(), copy.height.toFloat())
            return copy
        }

        val slotW: Int
        val slotH: Int
        val cols: Int
        val rows: Int
        val firstRatio = shots.first().width.toFloat() / shots.first().height.toFloat()

        when (mode) {
            BoothMode.SINGLE -> {
                cols = 1
                rows = 1
                slotW = 1080
                slotH = (slotW / firstRatio).roundToInt().coerceIn(820, 1600)
            }
            BoothMode.DUO -> {
                cols = 1
                rows = 2
                slotW = 920
                slotH = (slotW / firstRatio).roundToInt().coerceIn(640, 1080)
            }
            BoothMode.STRIP4 -> {
                cols = 1
                rows = 4
                slotW = 720
                slotH = (slotW * 0.78f).roundToInt()
            }
            BoothMode.GRID -> {
                cols = 2
                rows = 2
                slotW = 660
                slotH = (slotW * 1.12f).roundToInt()
            }
        }

        val pad = if (frame == FrameStyle.NONE) 0 else 44
        val gap = if (frame == FrameStyle.NONE) 8 else 26
        val footerH = if (frame == FrameStyle.NONE) 0 else if (mode == BoothMode.SINGLE) 136 else 124

        val totalW = pad * 2 + cols * slotW + (cols - 1) * gap
        val totalH = pad * 2 + rows * slotH + (rows - 1) * gap + footerH

        val result = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        drawFrameBackground(canvas, totalW.toFloat(), totalH.toFloat(), frame)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cornerRadius = when (frame) {
            FrameStyle.GLASS -> 28f
            FrameStyle.OBSIDIAN -> 22f
            FrameStyle.WARM_FILM -> 10f
            FrameStyle.CREAM -> 12f
            FrameStyle.NONE -> 0f
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = when (frame) {
                FrameStyle.GLASS -> Color.argb(115, 255, 255, 255)
                FrameStyle.OBSIDIAN -> Color.argb(55, 255, 255, 255)
                FrameStyle.WARM_FILM -> Color.argb(60, 228, 177, 74)
                FrameStyle.CREAM -> Color.argb(30, 0, 0, 0)
                FrameStyle.NONE -> Color.TRANSPARENT
            }
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val shot = shots.getOrNull(idx) ?: shots.last()
                val left = (pad + c * (slotW + gap)).toFloat()
                val top = (pad + r * (slotH + gap)).toFloat()
                val dst = RectF(left, top, left + slotW, top + slotH)
                val src = computeCenterCropRect(shot.width, shot.height, slotW.toFloat() / slotH.toFloat())

                canvas.save()
                if (cornerRadius > 0f) {
                    val clipPath = android.graphics.Path().apply {
                        addRoundRect(dst, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
                    }
                    canvas.clipPath(clipPath)
                }
                canvas.drawBitmap(shot, src, dst, imgPaint)
                canvas.restore()

                if (cornerRadius > 0f && frame != FrameStyle.NONE) {
                    canvas.drawRoundRect(dst, cornerRadius, cornerRadius, borderPaint)
                }
            }
        }

        if (frame != FrameStyle.NONE && footerH > 0) {
            drawFooter(canvas, totalW.toFloat(), totalH.toFloat(), pad.toFloat(), frame, filterName, dateStamp)
        } else if (dateStamp) {
            drawDateStampOverlay(canvas, totalW.toFloat(), totalH.toFloat())
        }

        return result
    }

    private fun computeCenterCropRect(srcW: Int, srcH: Int, targetRatio: Float): Rect {
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        return if (srcRatio > targetRatio) {
            val w = (srcH * targetRatio).roundToInt().coerceAtMost(srcW)
            val x = (srcW - w) / 2
            Rect(x, 0, x + w, srcH)
        } else {
            val h = (srcW / targetRatio).roundToInt().coerceAtMost(srcH)
            val y = (srcH - h) / 2
            Rect(0, y, srcW, y + h)
        }
    }

    private fun drawFrameBackground(canvas: Canvas, w: Float, h: Float, frame: FrameStyle) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (frame) {
            FrameStyle.CREAM -> {
                bgPaint.color = Color.parseColor("#F4EADC")
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            FrameStyle.OBSIDIAN -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(
                        Color.parseColor("#11131C"),
                        Color.parseColor("#0A0C12"),
                        Color.parseColor("#141222")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            FrameStyle.WARM_FILM -> {
                bgPaint.color = Color.parseColor("#1C1511")
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                // Sprocket holes along left and right edges
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(140, 244, 234, 220)
                }
                val holeW = 14f
                val holeH = 22f
                var y = 30f
                while (y < h - 40f) {
                    canvas.drawRoundRect(RectF(12f, y, 12f + holeW, y + holeH), 4f, 4f, holePaint)
                    canvas.drawRoundRect(RectF(w - 12f - holeW, y, w - 12f, y + holeH), 4f, 4f, holePaint)
                    y += 56f
                }
            }
            FrameStyle.GLASS -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(
                        Color.parseColor("#14223B"),
                        Color.parseColor("#1B1633"),
                        Color.parseColor("#0D1526")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.2f, h * 0.1f, w * 0.85f,
                        Color.argb(95, 56, 189, 248),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, sheenPaint)
                val goldGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.85f, h * 0.9f, w * 0.7f,
                        Color.argb(72, 168, 85, 247),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, goldGlow)
            }
            FrameStyle.NONE -> {
                bgPaint.color = Color.parseColor("#090B12")
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        w: Float,
        h: Float,
        pad: Float,
        frame: FrameStyle,
        filterName: String,
        dateStamp: Boolean
    ) {
        val isLight = frame == FrameStyle.CREAM
        val titleColor = if (isLight) Color.parseColor("#1A1411") else Color.parseColor("#F4F6FB")
        val subColor = if (isLight) Color.argb(175, 26, 20, 17) else Color.argb(180, 226, 232, 240)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            letterSpacing = 0.08f
        }

        val centerY = h - 56f
        canvas.drawText("FLASHBULB  ·  ${filterName.uppercase(Locale.US)}", pad, centerY, titlePaint)

        if (dateStamp) {
            val stamp = SimpleDateFormat("MMM dd, yyyy  ·  HH:mm", Locale.US).format(Date())
            val textW = subPaint.measureText(stamp)
            canvas.drawText(stamp, w - pad - textW, centerY, subPaint)
        }
    }

    private fun drawDateStampOverlay(canvas: Canvas, w: Float, h: Float) {
        val stamp = SimpleDateFormat("''yy MM dd", Locale.US).format(Date())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB84D")
            textSize = maxOf(28f, w * 0.036f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(8f, 0f, 2f, Color.argb(180, 0, 0, 0))
        }
        val textW = paint.measureText(stamp)
        canvas.drawText(stamp, w - textW - w * 0.05f, h - h * 0.045f, paint)
    }

    private fun drawVignette(canvas: Canvas, w: Float, h: Float, strength: Float) {
        val radius = maxOf(w, h) * 0.72f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h / 2f, radius,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.argb((255 * strength).roundToInt(), 5, 7, 14)
                ),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawFilmGrain(canvas: Canvas, w: Int, h: Int) {
        val rand = Random(System.currentTimeMillis())
        val speckCount = (w * h / 420).coerceIn(1200, 5200)
        val lightPaint = Paint().apply { color = Color.argb(26, 255, 255, 255) }
        val darkPaint = Paint().apply { color = Color.argb(28, 0, 0, 0) }
        for (i in 0 until speckCount) {
            val x = rand.nextInt(w).toFloat()
            val y = rand.nextInt(h).toFloat()
            val r = if (i % 5 == 0) 1.6f else 1.0f
            canvas.drawRect(x, y, x + r, y + r, if (i % 2 == 0) lightPaint else darkPaint)
        }
    }
}
