package com.artem.liquidschedule.widget

import android.graphics.*
import com.artem.liquidschedule.model.ProgressOverlayMode
import com.artem.liquidschedule.model.ProgressStyleMode
import com.artem.liquidschedule.model.StateVisualConfig
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WidgetBitmapFactory {

    fun createProgressBitmap(
        widthPx: Int = 560,
        heightPx: Int = 44,
        progress: Float,
        styleMode: ProgressStyleMode,
        customColorHex: String,
        trackHex: String,
        overlayMode: ProgressOverlayMode,
        overlayImagePath: String?,
        overlayAlpha: Float
    ): Bitmap {
        val p = progress.coerceIn(0f, 1f)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = heightPx / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = parseColorSafe(trackHex, Color.parseColor("#2A3248"))
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), radius, radius, trackPaint)

        val fillWidth = (widthPx * p).coerceAtLeast(if (p > 0f) radius * 1.5f else 0f)

        if (fillWidth > 0f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                when (styleMode) {
                    ProgressStyleMode.RAINBOW -> {
                        shader = LinearGradient(
                            0f, 0f, widthPx.toFloat(), 0f,
                            intArrayOf(
                                Color.parseColor("#FF3B30"),
                                Color.parseColor("#FF9500"),
                                Color.parseColor("#FFCC00"),
                                Color.parseColor("#34C759"),
                                Color.parseColor("#00C7BE"),
                                Color.parseColor("#007AFF"),
                                Color.parseColor("#AF52DE")
                            ),
                            null,
                            Shader.TileMode.CLAMP
                        )
                    }
                    ProgressStyleMode.CUSTOM_COLOR -> {
                        color = parseColorSafe(customColorHex, Color.parseColor("#38BDF8"))
                    }
                }
            }
            canvas.drawRoundRect(0f, 0f, fillWidth, heightPx.toFloat(), radius, radius, fillPaint)
        }

        val imgFile = overlayImagePath?.let { File(it) }
        if (imgFile != null && imgFile.exists() && overlayMode != ProgressOverlayMode.NONE) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val srcImg = BitmapFactory.decodeFile(imgFile.absolutePath, opts)
            if (srcImg != null) {
                val alphaByte = (overlayAlpha.coerceIn(0f, 1f) * 255).toInt()
                when (overlayMode) {
                    ProgressOverlayMode.FILL_MASK -> if (fillWidth > 0f) {
                        canvas.save()
                        canvas.clipPath(Path().apply {
                            addRoundRect(0f, 0f, fillWidth, heightPx.toFloat(), radius, radius, Path.Direction.CW)
                        })
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaByte }
                        canvas.drawBitmap(srcImg, null, RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), paint)
                        canvas.restore()
                    }
                    ProgressOverlayMode.FULL_TRACK -> {
                        canvas.save()
                        canvas.clipPath(Path().apply {
                            addRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), radius, radius, Path.Direction.CW)
                        })
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaByte }
                        canvas.drawBitmap(srcImg, null, RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), paint)
                        canvas.restore()
                    }
                    ProgressOverlayMode.THUMB_BADGE -> {
                        val size = heightPx
                        val cx = fillWidth.coerceIn(size / 2f, (widthPx - size / 2f).coerceAtLeast(size / 2f))
                        val cy = heightPx / 2f
                        val r = size / 2f
                        canvas.save()
                        canvas.clipPath(Path().apply { addCircle(cx, cy, r, Path.Direction.CW) })
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaByte }
                        canvas.drawBitmap(srcImg, null, RectF(cx - r, cy - r, cx + r, cy + r), paint)
                        canvas.restore()
                    }
                    ProgressOverlayMode.NONE -> Unit
                }
                srcImg.recycle()
            }
        }

        return bmp
    }

    fun loadVisualBitmap(
        config: StateVisualConfig,
        targetWidthPx: Int = 360,
        targetHeightPx: Int = 360,
        cornerRadiusRatio: Float = 0.24f,
        preserveAspectRatio: Boolean = true
    ): Bitmap? {
        val path = config.localFilePath ?: return null
        return loadCroppedRoundedBitmap(
            path = path,
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx,
            cornerRadiusRatio = cornerRadiusRatio,
            preserveAspectRatio = preserveAspectRatio
        )
    }

    fun loadCroppedRoundedBitmap(
        path: String,
        targetWidthPx: Int,
        targetHeightPx: Int,
        cornerRadiusRatio: Float,
        preserveAspectRatio: Boolean
    ): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        val outW = if (preserveAspectRatio) {
            val ratio = origW.toFloat() / origH.toFloat()
            if (ratio >= 1f) targetWidthPx else (targetHeightPx * ratio).roundToInt().coerceAtLeast(1)
        } else {
            targetWidthPx
        }

        val outH = if (preserveAspectRatio) {
            val ratio = origW.toFloat() / origH.toFloat()
            if (ratio >= 1f) (targetWidthPx / ratio).roundToInt().coerceAtLeast(1) else targetHeightPx
        } else {
            targetHeightPx
        }

        val sampleSize = calculateInSampleSize(origW, origH, outW, outH)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val radiusPx = min(outW, outH) * cornerRadiusRatio.coerceIn(0f, 0.5f)

        canvas.clipPath(Path().apply {
            addRoundRect(0f, 0f, outW.toFloat(), outH.toFloat(), radiusPx, radiusPx, Path.Direction.CW)
        })

        val srcW = decoded.width.toFloat()
        val srcH = decoded.height.toFloat()
        val scale = if (preserveAspectRatio) min(outW / srcW, outH / srcH) else max(outW / srcW, outH / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (outW - drawW) / 2f
        val top = (outH - drawH) / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(decoded, null, RectF(left, top, left + drawW, top + drawH), paint)

        if (decoded != result) decoded.recycle()
        return result
    }

    fun createRichLiquidGlassBitmap(
        widthPx: Int = 800,
        heightPx: Int = 800,
        cfg: LiquidCustomConfig,
        stateAccentHex: String
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val r = cfg.cornerRadiusPx.coerceAtLeast(0f)

        canvas.clipPath(Path().apply {
            addRoundRect(rect, r, r, Path.Direction.CW)
        })

        val bgPath = cfg.bgPhotoPath
        var hasBgPhoto = false
        if (!bgPath.isNullOrBlank() && File(bgPath).exists()) {
            val bgBmp = loadCroppedRoundedBitmap(
                path = bgPath,
                targetWidthPx = widthPx,
                targetHeightPx = heightPx,
                cornerRadiusRatio = 0f,
                preserveAspectRatio = false
            )
            if (bgBmp != null) {
                hasBgPhoto = true
                val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(bgBmp, null, rect, photoPaint)
                bgBmp.recycle()

                val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((cfg.bgPhotoDimAlpha * 255).toInt(), 10, 14, 24)
                    style = Paint.Style.FILL
                }
                canvas.drawRect(rect, dimPaint)
            }
        }

        val effectiveGlassAlpha = if (hasBgPhoto) (cfg.glassAlpha * 0.55f) else cfg.glassAlpha
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetStyleStore.applyAlpha(cfg.preset.baseHex, effectiveGlassAlpha)
            style = Paint.Style.FILL
        }
        canvas.drawRect(rect, basePaint)

        if (cfg.glowIntensity > 0.01f) {
            val glowAlpha = (cfg.glowIntensity * 140).toInt().coerceIn(0, 200)
            val c1 = WidgetStyleStore.applyAlpha(cfg.preset.glowStartHex, glowAlpha / 255f)
            val c2 = WidgetStyleStore.applyAlpha(stateAccentHex, (glowAlpha * 0.85f) / 255f)
            val c3 = WidgetStyleStore.applyAlpha(cfg.preset.glowEndHex, 0f)

            val auroraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    intArrayOf(c1, c2, c3),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                style = Paint.Style.FILL
            }
            canvas.drawRect(rect, auroraPaint)
        }

        if (cfg.highlightAlpha > 0) {
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, heightPx * 0.58f,
                    intArrayOf(
                        Color.argb(cfg.highlightAlpha.coerceIn(0, 255), 255, 255, 255),
                        Color.argb(0, 255, 255, 255)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                style = Paint.Style.FILL
            }
            canvas.drawRect(rect, sheenPaint)
        }

        return bmp
    }

    private fun calculateInSampleSize(reqWidth: Int, reqHeight: Int, targetW: Int, targetH: Int): Int {
        var inSampleSize = 1
        if (reqHeight > targetH || reqWidth > targetW) {
            val halfHeight = reqHeight / 2
            val halfWidth = reqWidth / 2
            while ((halfHeight / inSampleSize) >= targetH && (halfWidth / inSampleSize) >= targetW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun parseColorSafe(hex: String, fallback: Int): Int =
        runCatching {
            val clean = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(clean)
        }.getOrDefault(fallback)
}
