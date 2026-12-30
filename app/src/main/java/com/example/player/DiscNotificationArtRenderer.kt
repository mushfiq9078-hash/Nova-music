package com.example.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.graphics.createBitmap
import com.example.R
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the Nova Music vinyl disc artwork for the notification shade player,
 * matching the glowing dynamic red outer ring, obsidian grooves, glossy sheen,
 * circular center label (custom cover or Nova Music logo), and crisp spindle dot.
 *
 * Caches the latest rendered Bitmap keyed by (coverPath, sizePx) to avoid repeated
 * decoding or allocations during playback progress ticks.
 */
object DiscNotificationArtRenderer {

    private val lock = Any()
    private var cachedKey: String? = null
    private var cachedBitmap: Bitmap? = null

    fun renderDiscBitmap(
        context: Context,
        coverImagePath: String?,
        sizePx: Int,
    ): Bitmap {
        val safeSize = sizePx.coerceIn(96, 512)
        val fileStamp = coverImagePath?.let { path ->
            val file = File(path)
            if (file.exists()) "$path:${file.length()}:${file.lastModified()}" else "missing"
        } ?: "default_logo"
        val key = "$fileStamp@$safeSize"

        synchronized(lock) {
            val existing = cachedBitmap
            if (cachedKey == key && existing != null && !existing.isRecycled) {
                return existing
            }
            val bitmap = drawDisc(context.applicationContext, coverImagePath, safeSize)
            cachedKey = key
            cachedBitmap = bitmap
            return bitmap
        }
    }

    private fun drawDisc(
        context: Context,
        coverImagePath: String?,
        sizePx: Int,
    ): Bitmap {
        val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val fullRadius = sizePx / 2f

        // 1. Soft glowing dynamic crimson outer halo (matches blueprint red glow)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                fullRadius,
                intArrayOf(
                    Color.argb(110, 230, 0, 35),
                    Color.argb(72, 230, 0, 35),
                    Color.argb(18, 255, 30, 60),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0.72f, 0.84f, 0.94f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, fullRadius, haloPaint)

        val discRadius = fullRadius * 0.88f

        // 2. Vibrant crimson red outer vinyl rim
        val redRingWidth = discRadius * 0.08f
        val redRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = redRingWidth
            shader = SweepGradient(
                cx,
                cy,
                intArrayOf(
                    0xFFFF1E3C.toInt(),
                    0xFFE60023.toInt(),
                    0xFFB3001B.toInt(),
                    0xFFFF3350.toInt(),
                    0xFFE60023.toInt(),
                    0xFFFF1E3C.toInt(),
                ),
                null,
            )
        }
        canvas.drawCircle(cx, cy, discRadius - redRingWidth * 0.3f, redRingPaint)

        // 3. Obsidian vinyl disc body
        val vinylRadius = discRadius - redRingWidth * 0.72f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                vinylRadius,
                intArrayOf(
                    0xFF281216.toInt(),
                    0xFF14090C.toInt(),
                    0xFF0A0405.toInt(),
                    0xFF1C0C0F.toInt(),
                ),
                floatArrayOf(0.35f, 0.56f, 0.86f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, vinylRadius, bodyPaint)

        // 4. Glossy diagonal specular sheen (studio vinyl reflection)
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = SweepGradient(
                cx,
                cy,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(46, 255, 255, 255),
                    Color.argb(72, 255, 232, 236),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.argb(40, 255, 255, 255),
                    Color.argb(66, 255, 232, 236),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.08f, 0.14f, 0.24f, 0.50f, 0.58f, 0.64f, 0.76f),
            )
        }
        canvas.drawCircle(cx, cy, vinylRadius * 0.96f, sheenPaint)

        // 5. Concentric vinyl grooves
        val labelRadius = vinylRadius * 0.42f
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        val grooveCount = 12
        for (i in 0 until grooveCount) {
            val t = i.toFloat() / (grooveCount - 1).toFloat()
            val r = labelRadius + (vinylRadius * 0.94f - labelRadius) * t
            groovePaint.strokeWidth = (sizePx * 0.0042f).coerceAtLeast(1f)
            groovePaint.color = if (i % 2 == 0) {
                Color.argb(68, 255, 255, 255)
            } else {
                Color.argb(72, 0, 0, 0)
            }
            canvas.drawCircle(cx, cy, r, groovePaint)
        }

        // Subtle radial index markers near outer groove
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 255, 255, 255)
        }
        val dotOrbit = vinylRadius * 0.90f
        val dotR = (sizePx * 0.009f).coerceAtLeast(1.2f)
        for (idx in 0 until 8) {
            val angle = Math.toRadians(idx * 45.0)
            val dx = cx + (cos(angle) * dotOrbit).toFloat()
            val dy = cy + (sin(angle) * dotOrbit).toFloat()
            canvas.drawCircle(dx, dy, dotR, dotPaint)
        }

        // 6. Center label subtle crimson bevel ring
        val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * 0.015f).coerceAtLeast(2f)
            shader = LinearGradient(
                cx - labelRadius,
                cy - labelRadius,
                cx + labelRadius,
                cy + labelRadius,
                0xFFFF3350.toInt(),
                0xFF990016.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, labelRadius + bevelPaint.strokeWidth * 0.35f, bevelPaint)

        // 7. Circular center artwork (active song's cover image or Nova Music logo)
        val labelDiameter = (labelRadius * 2f).toInt().coerceAtLeast(16)
        val sourceArt = loadCenterArtwork(context, coverImagePath, labelDiameter)
        if (sourceArt != null) {
            val shader = BitmapShader(sourceArt, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scale = maxOf(
                (labelRadius * 2f) / sourceArt.width.toFloat(),
                (labelRadius * 2f) / sourceArt.height.toFloat(),
            )
            matrix.setScale(scale, scale)
            val tx = cx - (sourceArt.width * scale) / 2f
            val ty = cy - (sourceArt.height * scale) / 2f
            matrix.postTranslate(tx, ty)
            shader.setLocalMatrix(matrix)

            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                this.shader = shader
            }
            // Crisp white backing under transparent or logo edges
            val backingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawCircle(cx, cy, labelRadius, backingPaint)
            canvas.drawCircle(cx, cy, labelRadius, artPaint)
            sourceArt.recycle()
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE60023.toInt() }
            canvas.drawCircle(cx, cy, labelRadius, fallbackPaint)
        }

        // 8. Thin crisp white inner ring + sleek center spindle dot
        val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * 0.008f).coerceAtLeast(1.2f)
            color = Color.argb(230, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, labelRadius * 0.28f, innerRingPaint)

        val spindleOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
        }
        val spindleCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1A0B0E.toInt()
        }
        canvas.drawCircle(cx, cy, labelRadius * 0.13f, spindleOuterPaint)
        canvas.drawCircle(cx, cy, labelRadius * 0.065f, spindleCorePaint)

        return bitmap
    }

    private fun loadCenterArtwork(
        context: Context,
        coverImagePath: String?,
        targetPx: Int,
    ): Bitmap? {
        if (!coverImagePath.isNullOrBlank()) {
            val file = File(coverImagePath)
            if (file.exists() && file.canRead()) {
                val decoded = decodeSampledFile(file.absolutePath, targetPx)
                if (decoded != null) return decoded
            }
        }
        return decodeSampledResource(context, R.drawable.nova_music_logo, targetPx)
    }

    private fun decodeSampledFile(path: String, reqSize: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSize)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledResource(context: Context, resId: Int, reqSize: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSize)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (width <= 0 || height <= 0) return inSampleSize
        val minDim = minOf(width, height)
        while (minDim / (inSampleSize * 2) >= reqSize) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
