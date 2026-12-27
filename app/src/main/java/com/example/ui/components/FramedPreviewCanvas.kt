package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BorderStyle
import com.example.data.DateStampStyle
import com.example.data.EditRecipe
import com.example.data.LightLeakStyle
import com.example.data.PhotoRecord
import com.example.processing.ImageProcessor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DateStampOrange
import com.example.ui.theme.FilmBlack
import com.example.ui.theme.GalleryWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PaperMat
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.WarmIvory
import java.io.File
import java.util.Locale
import kotlin.random.Random

@Composable
fun FramedPhotoPreview(
    record: PhotoRecord,
    recipe: EditRecipe,
    modifier: Modifier = Modifier,
    showOriginal: Boolean = false,
    compactMode: Boolean = false
) {
    val activeRecipe = if (showOriginal) EditRecipe(cropAspect = recipe.cropAspect) else recipe
    val colorMatrix = remember(activeRecipe) {
        ColorMatrix(ImageProcessor.buildComposeColorMatrixValues(activeRecipe))
    }
    val borderStyle = if (showOriginal) BorderStyle.PLAIN else recipe.borderStyle

    val imageModel: Any? = remember(record.filePath, record.sampleResId) {
        record.filePath?.let { File(it) } ?: record.sampleResId
    }
    val previewPainter = if (LocalInspectionMode.current && record.sampleResId != null) {
        painterResource(record.sampleResId)
    } else {
        null
    }

    val matColor = when (borderStyle) {
        BorderStyle.WHITE -> GalleryWhite
        BorderStyle.PAPER -> PaperMat
        BorderStyle.BLACK -> FilmBlack
        BorderStyle.NEGATIVE -> Color(0xFF0C0C0E)
        BorderStyle.SPECS -> Color(0xFFF6F3EC)
        BorderStyle.PLAIN -> Color.Transparent
    }

    val sidePad = when (borderStyle) {
        BorderStyle.PLAIN -> 0.dp
        BorderStyle.NEGATIVE -> if (compactMode) 10.dp else 22.dp
        BorderStyle.PAPER -> if (compactMode) 8.dp else 20.dp
        BorderStyle.SPECS -> if (compactMode) 8.dp else 18.dp
        else -> if (compactMode) 6.dp else 16.dp
    }
    val bottomPad = when (borderStyle) {
        BorderStyle.PLAIN -> 0.dp
        BorderStyle.SPECS -> if (compactMode) 22.dp else 56.dp
        BorderStyle.PAPER -> if (compactMode) 12.dp else 32.dp
        BorderStyle.NEGATIVE -> if (compactMode) 8.dp else 18.dp
        else -> if (compactMode) 10.dp else 24.dp
    }

    Box(
        modifier = modifier
            .then(
                if (borderStyle != BorderStyle.PLAIN && !compactMode) {
                    Modifier.shadow(16.dp, RoundedCornerShape(4.dp))
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(if (borderStyle == BorderStyle.PLAIN) 10.dp else 3.dp))
            .background(matColor)
    ) {
        if (borderStyle == BorderStyle.NEGATIVE) {
            FilmSprocketOverlay(modifier = Modifier.matchParentSize(), compact = compactMode)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = sidePad, end = sidePad, top = sidePad, bottom = 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(activeRecipe.cropAspect.ratio)
                    .clip(RoundedCornerShape(if (borderStyle == BorderStyle.PLAIN) 10.dp else 1.dp))
            ) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = record.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    colorFilter = ColorFilter.colorMatrix(colorMatrix),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Live analog overlays (halation, light leaks, grain, vignette, dust)
                AnalogFxOverlay(
                    recipe = activeRecipe,
                    seed = record.capturedAtMillis,
                    modifier = Modifier.fillMaxSize()
                )

                // Nostalgic date stamp
                if (activeRecipe.dateStampStyle != DateStampStyle.OFF && !compactMode) {
                    val stampColor = when (activeRecipe.dateStampStyle) {
                        DateStampStyle.ORANGE -> DateStampOrange
                        DateStampStyle.AMBER -> AmberGold
                        DateStampStyle.MONO -> WarmIvory
                        DateStampStyle.OFF -> Color.Transparent
                    }
                    Text(
                        text = ImageProcessor.formatDateStamp(record.capturedAtMillis),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.5.sp,
                        color = stampColor,
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(
                                color = stampColor.copy(alpha = 0.7f),
                                offset = Offset.Zero,
                                blurRadius = 10f
                            )
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 12.dp)
                    )
                }
            }

            if (borderStyle == BorderStyle.SPECS) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomPad)
                        .padding(horizontal = 8.dp)
                ) {
                    val headline = if (recipe.specsCaption.isNotBlank()) {
                        recipe.specsCaption.uppercase(Locale.US)
                    } else {
                        "${recipe.filmLook.displayName.uppercase(Locale.US)}  ·  ${record.lensLabel}"
                    }
                    Text(
                        text = headline,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = if (compactMode) 6.5.sp else 11.sp,
                        letterSpacing = if (compactMode) 0.5.sp else 1.8.sp,
                        color = Color(0xFF1F1E1C),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    if (!compactMode) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = record.specsSummary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.1.sp,
                            color = Color(0xFF6B6862),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            } else if (borderStyle == BorderStyle.NEGATIVE && !compactMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FRAMED ${recipe.filmLook.stockCode}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.4.sp,
                        color = AmberGold
                    )
                    Text(
                        text = "▸ ${(record.id % 36) + 1}A",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.2.sp,
                        color = AmberGold.copy(alpha = 0.8f)
                    )
                }
            } else if (bottomPad > 0.dp) {
                Spacer(modifier = Modifier.height(bottomPad))
            }
        }
    }
}

@Composable
fun AnalogFxOverlay(
    recipe: EditRecipe,
    modifier: Modifier = Modifier,
    seed: Long = 42L
) {
    val look = recipe.filmLook
    val k = recipe.lookIntensity.coerceIn(0f, 1f)
    val effectiveHalation = (look.halation * k + recipe.halation).coerceIn(0f, 1f)
    val effectiveVignette = (look.vignette * k + recipe.vignette).coerceIn(0f, 1f)
    val effectiveGrain = (look.grain * k + recipe.grain).coerceIn(0f, 1f)
    val effectiveGlow = recipe.glow.coerceIn(0f, 1f)

    val grainPoints = remember(seed, (effectiveGrain * 10).toInt()) {
        val rng = Random(seed.toInt())
        val count = (effectiveGrain * 340).toInt()
        List(count) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (effectiveHalation > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE6523A).copy(alpha = effectiveHalation * 0.24f),
                        Color(0xFFF09448).copy(alpha = effectiveHalation * 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.56f, h * 0.34f),
                    radius = maxOf(w, h) * 0.65f
                )
            )
        }

        if (effectiveGlow > 0.02f) {
            drawRect(color = Color(0xFFFFF6E8).copy(alpha = effectiveGlow * 0.18f))
        }

        if (recipe.lightLeakStyle != LightLeakStyle.OFF) {
            val leakColors = when (recipe.lightLeakStyle) {
                LightLeakStyle.AMBER -> listOf(
                    Color(0xFFFFA642).copy(alpha = 0.42f),
                    Color(0xFFFF7034).copy(alpha = 0.16f),
                    Color.Transparent
                )
                LightLeakStyle.CRIMSON -> listOf(
                    Color(0xFFE03E30).copy(alpha = 0.44f),
                    Color(0xFFFF803C).copy(alpha = 0.18f),
                    Color.Transparent
                )
                LightLeakStyle.SUNSET -> listOf(
                    Color(0xFFFFC66C).copy(alpha = 0.38f),
                    Color(0xFFEB5F70).copy(alpha = 0.22f),
                    Color.Transparent
                )
                LightLeakStyle.OFF -> emptyList()
            }
            if (leakColors.isNotEmpty()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = leakColors,
                        start = Offset.Zero,
                        end = Offset(w * 0.58f, h * 0.48f)
                    )
                )
            }
        }

        if (effectiveVignette > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF060608).copy(alpha = effectiveVignette * 0.68f)
                    ),
                    center = Offset(w / 2f, h / 2f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }

        if (grainPoints.isNotEmpty()) {
            val alpha = (effectiveGrain * 0.28f).coerceIn(0.04f, 0.28f)
            grainPoints.forEach { (nx, ny, bright) ->
                drawCircle(
                    color = if (bright) WarmIvory.copy(alpha = alpha) else Color.Black.copy(alpha = alpha),
                    radius = 1.1.dp.toPx(),
                    center = Offset(nx * w, ny * h)
                )
            }
        }

        if (recipe.dustScratches > 0.04f) {
            val rng = Random((seed * 7).toInt())
            val scratchColor = WarmIvory.copy(alpha = recipe.dustScratches * 0.45f)
            val lines = (recipe.dustScratches * 5).toInt().coerceAtLeast(1)
            repeat(lines) {
                val x = rng.nextFloat() * w
                val y = rng.nextFloat() * h * 0.7f
                val len = h * (0.06f + rng.nextFloat() * 0.14f)
                drawLine(scratchColor, Offset(x, y), Offset(x + 2f, y + len), strokeWidth = 0.8.dp.toPx())
            }
            repeat((recipe.dustScratches * 10).toInt()) {
                drawCircle(
                    scratchColor,
                    radius = (0.7f + rng.nextFloat() * 1.1f).dp.toPx(),
                    center = Offset(rng.nextFloat() * w, rng.nextFloat() * h)
                )
            }
        }
    }
}

@Composable
private fun FilmSprocketOverlay(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Canvas(modifier = modifier) {
        val count = if (compact) 7 else 11
        val step = size.height / count
        val holeW = if (compact) 4.5.dp.toPx() else 9.dp.toPx()
        val holeH = if (compact) 6.dp.toPx() else 12.dp.toPx()
        val inset = if (compact) 2.5.dp.toPx() else 6.5.dp.toPx()
        val corner = CornerRadius(if (compact) 1.dp.toPx() else 2.5.dp.toPx())
        for (i in 0 until count) {
            val y = i * step + (step - holeH) / 2f
            drawRoundRect(
                color = WarmIvory.copy(alpha = 0.92f),
                topLeft = Offset(inset, y),
                size = Size(holeW, holeH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = WarmIvory.copy(alpha = 0.92f),
                topLeft = Offset(size.width - inset - holeW, y),
                size = Size(holeW, holeH),
                cornerRadius = corner
            )
        }
    }
}
