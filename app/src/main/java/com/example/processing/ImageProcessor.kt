package com.example.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.example.data.BorderStyle
import com.example.data.DateStampStyle
import com.example.data.EditRecipe
import com.example.data.FilmLook
import com.example.data.LightLeakStyle
import com.example.data.PhotoRecord
import com.example.data.SplitTonePreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.random.Random

object ImageProcessor {

    /**
     * Combines the chosen FilmLook preset (scaled by lookIntensity) and manual EditRecipe
     * adjustments into a single Android ColorMatrix for zero-latency live preview & export.
     */
    fun buildAndroidColorMatrix(recipe: EditRecipe): ColorMatrix {
        val look = recipe.filmLook
        val k = recipe.lookIntensity.coerceIn(0f, 1f)

        val exp = (look.exposure * k + recipe.exposure).coerceIn(-1.2f, 1.2f)
        val con = (look.contrast * k + recipe.contrast).coerceIn(-0.9f, 1.0f)
        val sat = (look.saturation * k + recipe.saturation).coerceIn(-1.0f, 1.0f)
        val warm = (look.warmth * k + recipe.warmth).coerceIn(-1.0f, 1.0f)
        val tint = (look.tint * k + recipe.tint).coerceIn(-1.0f, 1.0f)
        val fade = (look.fade * k + recipe.fade).coerceIn(0f, 1.0f)
        val hi = recipe.highlights.coerceIn(-1f, 1f)
        val sh = recipe.shadows.coerceIn(-1f, 1f)

        val result = ColorMatrix()

        // 1. Saturation
        val satMatrix = ColorMatrix().apply {
            setSaturation((1f + sat).coerceIn(0f, 2.2f))
        }
        result.postConcat(satMatrix)

        // 2. Contrast + Exposure + Shadows/Highlights
        val contrastScale = (1f + con * 0.55f).coerceIn(0.45f, 1.85f)
        val expOffset = exp * 46f + sh * 18f - hi * 6f
        val contrastTranslate = (-0.5f * contrastScale + 0.5f) * 255f + expOffset
        val cMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, contrastTranslate,
                0f, contrastScale, 0f, 0f, contrastTranslate,
                0f, 0f, contrastScale, 0f, contrastTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(cMatrix)

        // 3. Temperature & Tint
        val rGain = (1f + warm * 0.14f + tint * 0.05f).coerceIn(0.7f, 1.35f)
        val gGain = (1f + warm * 0.03f - tint * 0.08f).coerceIn(0.7f, 1.35f)
        val bGain = (1f - warm * 0.16f + tint * 0.06f).coerceIn(0.7f, 1.35f)
        val wbMatrix = ColorMatrix(
            floatArrayOf(
                rGain, 0f, 0f, 0f, warm * 10f,
                0f, gGain, 0f, 0f, -tint * 6f,
                0f, 0f, bGain, 0f, -warm * 10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(wbMatrix)

        // 4. Film Fade (lifted blacks & slightly compressed whites)
        if (fade > 0.005f) {
            val lift = fade * 34f
            val slope = 1f - fade * 0.14f
            val fadeMatrix = ColorMatrix(
                floatArrayOf(
                    slope, 0f, 0f, 0f, lift,
                    0f, slope, 0f, 0f, lift * 0.96f,
                    0f, 0f, slope, 0f, lift * 0.90f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(fadeMatrix)
        }

        // 5. Split tone subtle tint
        if (recipe.splitTonePreset != SplitTonePreset.NONE) {
            val s = recipe.splitToneStrength.coerceIn(0f, 1f) * 0.18f
            val hiColor = recipe.splitTonePreset.highlightTint.toInt()
            val shColor = recipe.splitTonePreset.shadowTint.toInt()
            val rShift = ((Color.red(hiColor) - 128) * 0.6f + (Color.red(shColor) - 128) * 0.4f) * s
            val gShift = ((Color.green(hiColor) - 128) * 0.6f + (Color.green(shColor) - 128) * 0.4f) * s
            val bShift = ((Color.blue(hiColor) - 128) * 0.6f + (Color.blue(shColor) - 128) * 0.4f) * s
            val stMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, rShift,
                    0f, 1f, 0f, 0f, gShift,
                    0f, 0f, 1f, 0f, bShift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(stMatrix)
        }

        return result
    }

    fun buildComposeColorMatrixValues(recipe: EditRecipe): FloatArray {
        return buildAndroidColorMatrix(recipe).array.copyOf()
    }

    fun formatDateStamp(millis: Long): String {
        val sdf = SimpleDateFormat("''yy  MM  dd", Locale.US)
        return sdf.format(Date(millis))
    }

    /**
     * Renders the full high-resolution final output bitmap including crop, ColorMatrix,
     * halation/glow, light leaks, grain, scratches, vignette, date stamp, and physical border/Specs.
     */
    fun renderFinalOutput(
        source: Bitmap,
        recipe: EditRecipe,
        record: PhotoRecord
    ): Bitmap {
        // 1. Center crop to chosen aspect ratio
        val targetRatio = recipe.cropAspect.ratio
        val srcRatio = source.width.toFloat() / source.height.toFloat()
        val cropRect = if (srcRatio > targetRatio) {
            val newW = (source.height * targetRatio).toInt()
            val left = (source.width - newW) / 2
            Rect(left, 0, left + newW, source.height)
        } else {
            val newH = (source.width / targetRatio).toInt()
            val top = (source.height - newH) / 2
            Rect(0, top, source.width, top + newH)
        }
        val cropped = Bitmap.createBitmap(
            source,
            cropRect.left.coerceAtLeast(0),
            cropRect.top.coerceAtLeast(0),
            cropRect.width().coerceAtMost(source.width),
            cropRect.height().coerceAtMost(source.height)
        )

        val iw = cropped.width
        val ih = cropped.height
        val look = recipe.filmLook
        val k = recipe.lookIntensity.coerceIn(0f, 1f)

        // 2. Apply color matrix & analog overlays to image bitmap
        val developed = createBitmap(iw, ih)
        val imgCanvas = Canvas(developed)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(recipe))
        }
        imgCanvas.drawBitmap(cropped, 0f, 0f, paint)

        val effectiveHalation = (look.halation * k + recipe.halation).coerceIn(0f, 1f)
        val effectiveGlow = recipe.glow.coerceIn(0f, 1f)
        val effectiveVignette = (look.vignette * k + recipe.vignette).coerceIn(0f, 1f)
        val effectiveGrain = (look.grain * k + recipe.grain).coerceIn(0f, 1f)

        // Halation warm red/amber bloom around upper bright region
        if (effectiveHalation > 0.02f) {
            val halPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    iw * 0.55f, ih * 0.35f, maxOf(iw, ih) * 0.65f,
                    intArrayOf(
                        Color.argb((effectiveHalation * 62).toInt(), 230, 82, 58),
                        Color.argb((effectiveHalation * 28).toInt(), 240, 148, 72),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            imgCanvas.drawRect(0f, 0f, iw.toFloat(), ih.toFloat(), halPaint)
        }

        // Dream glow mist
        if (effectiveGlow > 0.02f) {
            val glowPaint = Paint().apply {
                color = Color.argb((effectiveGlow * 45).toInt(), 255, 246, 232)
            }
            imgCanvas.drawRect(0f, 0f, iw.toFloat(), ih.toFloat(), glowPaint)
        }

        // Light leak
        if (recipe.lightLeakStyle != LightLeakStyle.OFF) {
            val colors = when (recipe.lightLeakStyle) {
                LightLeakStyle.AMBER -> intArrayOf(
                    Color.argb(110, 255, 166, 66),
                    Color.argb(40, 255, 112, 52),
                    Color.TRANSPARENT
                )
                LightLeakStyle.CRIMSON -> intArrayOf(
                    Color.argb(120, 224, 62, 48),
                    Color.argb(45, 255, 128, 60),
                    Color.TRANSPARENT
                )
                LightLeakStyle.SUNSET -> intArrayOf(
                    Color.argb(105, 255, 198, 108),
                    Color.argb(55, 235, 95, 112),
                    Color.TRANSPARENT
                )
                LightLeakStyle.OFF -> intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT)
            }
            val leakPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, iw * 0.52f, ih * 0.45f,
                    colors,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            imgCanvas.drawRect(0f, 0f, iw.toFloat(), ih.toFloat(), leakPaint)
        }

        // Vignette
        if (effectiveVignette > 0.02f) {
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    iw / 2f, ih / 2f, maxOf(iw, ih) * 0.72f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((effectiveVignette * 175).toInt(), 8, 8, 10)
                    ),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            imgCanvas.drawRect(0f, 0f, iw.toFloat(), ih.toFloat(), vigPaint)
        }

        // Film grain speckles
        if (effectiveGrain > 0.02f) {
            val rng = Random(record.capturedAtMillis.toInt())
            val dotCount = (effectiveGrain * 18_000).toInt()
            val gPaint = Paint()
            val maxAlpha = (effectiveGrain * 64).toInt().coerceIn(8, 70)
            repeat(dotCount) {
                val x = rng.nextFloat() * iw
                val y = rng.nextFloat() * ih
                val bright = rng.nextBoolean()
                gPaint.color = if (bright) {
                    Color.argb(rng.nextInt(maxAlpha), 248, 244, 236)
                } else {
                    Color.argb(rng.nextInt(maxAlpha), 16, 15, 14)
                }
                val r = if (rng.nextFloat() > 0.85f) 1.8f else 1.1f
                imgCanvas.drawRect(x, y, x + r, y + r, gPaint)
            }
        }

        // Dust & scratches
        if (recipe.dustScratches > 0.03f) {
            val rng = Random((record.id * 31 + 7).toInt())
            val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((recipe.dustScratches * 115).toInt(), 245, 240, 230)
                strokeWidth = maxOf(1f, iw / 700f)
            }
            val lines = (recipe.dustScratches * 9).toInt().coerceAtLeast(1)
            repeat(lines) {
                val x = rng.nextFloat() * iw
                val y = rng.nextFloat() * ih * 0.8f
                val len = ih * (0.04f + rng.nextFloat() * 0.14f)
                imgCanvas.drawLine(x, y, x + (rng.nextFloat() - 0.5f) * 8f, y + len, sPaint)
            }
            repeat((recipe.dustScratches * 22).toInt()) {
                val x = rng.nextFloat() * iw
                val y = rng.nextFloat() * ih
                imgCanvas.drawCircle(x, y, 1.2f + rng.nextFloat() * 2.2f, sPaint)
            }
        }

        // Date stamp
        if (recipe.dateStampStyle != DateStampStyle.OFF) {
            val stampText = formatDateStamp(record.capturedAtMillis)
            val stampColor = when (recipe.dateStampStyle) {
                DateStampStyle.ORANGE -> Color.rgb(255, 122, 47)
                DateStampStyle.AMBER -> Color.rgb(238, 178, 86)
                DateStampStyle.MONO -> Color.rgb(244, 241, 234)
                DateStampStyle.OFF -> Color.TRANSPARENT
            }
            val textSize = min(iw, ih) * 0.042f
            val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                this.textSize = textSize
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                setShadowLayer(textSize * 0.28f, 0f, 0f, Color.argb(140, Color.red(stampColor), Color.green(stampColor), Color.blue(stampColor)))
            }
            imgCanvas.drawText(stampText, iw * 0.93f, ih * 0.94f, stampPaint)
        }

        // 3. Apply Physical Border
        return when (recipe.borderStyle) {
            BorderStyle.PLAIN -> developed
            BorderStyle.WHITE -> wrapMatBorder(developed, "#FAF9F7".toColorInt(), 0.06f, 0.08f, null, null)
            BorderStyle.PAPER -> wrapMatBorder(developed, "#F3EFE6".toColorInt(), 0.07f, 0.11f, null, null)
            BorderStyle.BLACK -> wrapMatBorder(developed, "#101012".toColorInt(), 0.06f, 0.08f, null, null)
            BorderStyle.NEGATIVE -> wrapNegativeStrip(developed, record)
            BorderStyle.SPECS -> wrapMatBorder(
                developed,
                "#F6F3EC".toColorInt(),
                0.065f,
                0.17f,
                record,
                recipe
            )
        }
    }

    private fun wrapMatBorder(
        img: Bitmap,
        bgColor: Int,
        sideRatio: Float,
        bottomRatio: Float,
        record: PhotoRecord?,
        recipe: EditRecipe?
    ): Bitmap {
        val padX = (img.width * sideRatio).toInt()
        val padTop = padX
        val padBottom = (img.height * bottomRatio).toInt()
        val outW = img.width + padX * 2
        val outH = img.height + padTop + padBottom
        val out = createBitmap(outW, outH)
        val c = Canvas(out)
        c.drawColor(bgColor)
        c.drawBitmap(img, padX.toFloat(), padTop.toFloat(), null)

        if (record != null && recipe != null) {
            val primaryText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = "#1E1D1B".toColorInt()
                textSize = outW * 0.028f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = "#6E6B65".toColorInt()
                textSize = outW * 0.021f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
            val centerY = img.height + padTop + padBottom * 0.44f
            val headline = if (recipe.specsCaption.isNotBlank()) {
                recipe.specsCaption.uppercase(Locale.US)
            } else {
                "${recipe.filmLook.displayName.uppercase(Locale.US)}  ·  ${record.lensLabel}"
            }
            c.drawText(headline, outW / 2f, centerY, primaryText)
            c.drawText(record.specsSummary, outW / 2f, centerY + outW * 0.042f, monoPaint)
        }
        return out
    }

    private fun wrapNegativeStrip(img: Bitmap, record: PhotoRecord): Bitmap {
        val padX = (img.width * 0.09f).toInt()
        val padY = (img.height * 0.035f).toInt()
        val outW = img.width + padX * 2
        val outH = img.height + padY * 2
        val out = createBitmap(outW, outH)
        val c = Canvas(out)
        c.drawColor("#0D0D0F".toColorInt())
        c.drawBitmap(img, padX.toFloat(), padY.toFloat(), null)

        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#F4F1EA".toColorInt()
        }
        val holeW = padX * 0.42f
        val holeH = outH * 0.032f
        val count = 11
        val step = outH.toFloat() / count
        for (i in 0 until count) {
            val y = i * step + step * 0.25f
            c.drawRoundRect(RectF(padX * 0.28f, y, padX * 0.28f + holeW, y + holeH), 6f, 6f, holePaint)
            c.drawRoundRect(
                RectF(outW - padX * 0.28f - holeW, y, outW - padX * 0.28f, y + holeH),
                6f, 6f, holePaint
            )
        }

        val edgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#E8A849".toColorInt()
            textSize = outW * 0.019f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        c.drawText("FRAMED 400  ▸  ${record.id % 36 + 1}A", padX.toFloat(), outH - padY * 0.30f, edgeText)
        return out
    }
}
