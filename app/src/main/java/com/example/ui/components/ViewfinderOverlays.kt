package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.data.GridMode
import com.example.data.TargetFrameRect
import com.example.ui.theme.AlignedGreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Obsidian
import com.example.ui.theme.WarmIvory
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun CompositionGridOverlay(
    gridMode: GridMode,
    horizonRollDegrees: Float,
    showHorizonLevel: Boolean,
    modifier: Modifier = Modifier
) {
    val smoothedRoll by animateFloatAsState(
        targetValue = horizonRollDegrees,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.8f),
        label = "horizon_roll"
    )
    val isLevel = abs(smoothedRoll) < 1.2f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = WarmIvory.copy(alpha = 0.24f)
        val strokePx = 0.8f * density

        when (gridMode) {
            GridMode.OFF -> Unit
            GridMode.THIRDS -> {
                drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokePx)
                drawLine(lineColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokePx)
                drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokePx)
                drawLine(lineColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokePx)
            }
            GridMode.GOLDEN -> {
                val phi = 0.382f
                drawLine(lineColor, Offset(w * phi, 0f), Offset(w * phi, h), strokePx)
                drawLine(lineColor, Offset(w * (1f - phi), 0f), Offset(w * (1f - phi), h), strokePx)
                drawLine(lineColor, Offset(0f, h * phi), Offset(w, h * phi), strokePx)
                drawLine(lineColor, Offset(0f, h * (1f - phi)), Offset(w, h * (1f - phi)), strokePx)
            }
            GridMode.CROSS -> {
                val crossLen = min(w, h) * 0.08f
                val cx = w / 2f
                val cy = h / 2f
                drawLine(WarmIvory.copy(alpha = 0.45f), Offset(cx - crossLen, cy), Offset(cx + crossLen, cy), strokePx * 1.4f)
                drawLine(WarmIvory.copy(alpha = 0.45f), Offset(cx, cy - crossLen), Offset(cx, cy + crossLen), strokePx * 1.4f)
                drawCircle(lineColor, radius = crossLen * 0.65f, center = Offset(cx, cy), style = Stroke(strokePx))
            }
        }

        // Real hardware accelerometer horizon level
        if (showHorizonLevel) {
            val cx = w / 2f
            val cy = h / 2f
            val barHalf = min(w, h) * 0.16f
            val refColor = if (isLevel) AmberGold else WarmIvory.copy(alpha = 0.42f)

            // Fixed side reference ticks
            drawLine(refColor, Offset(cx - barHalf - 16f, cy), Offset(cx - barHalf - 4f, cy), 1.6f * density, StrokeCap.Round)
            drawLine(refColor, Offset(cx + barHalf + 4f, cy), Offset(cx + barHalf + 16f, cy), 1.6f * density, StrokeCap.Round)

            // Tilting center bar
            rotate(degrees = -smoothedRoll.coerceIn(-35f, 35f), pivot = Offset(cx, cy)) {
                drawLine(
                    color = if (isLevel) AmberGold else WarmIvory.copy(alpha = 0.68f),
                    start = Offset(cx - barHalf * 0.72f, cy),
                    end = Offset(cx + barHalf * 0.72f, cy),
                    strokeWidth = if (isLevel) 2.2f * density else 1.4f * density,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun TargetFrameOverlay(
    targetFrame: TargetFrameRect?,
    alignmentScore: Float, // 0f..1f
    isDrawMode: Boolean,
    onFrameDrawn: (TargetFrameRect) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    val frameColor = when {
        alignmentScore >= 0.85f -> AmberGold
        targetFrame?.isAiGenerated == true -> WarmIvory
        else -> AmberGold.copy(alpha = 0.9f)
    }

    val boxModifier = if (isDrawMode) {
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        dragStart = start
                        dragCurrent = start
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragCurrent = change.position
                    },
                    onDragEnd = {
                        val s = dragStart
                        val e = dragCurrent
                        if (s != null && e != null && size.width > 0 && size.height > 0) {
                            val left = (min(s.x, e.x) / size.width).coerceIn(0.03f, 0.75f)
                            val top = (min(s.y, e.y) / size.height).coerceIn(0.03f, 0.75f)
                            val right = (max(s.x, e.x) / size.width).coerceIn(left + 0.2f, 0.97f)
                            val bottom = (max(s.y, e.y) / size.height).coerceIn(top + 0.2f, 0.97f)
                            onFrameDrawn(
                                TargetFrameRect(
                                    left = left,
                                    top = top,
                                    right = right,
                                    bottom = bottom,
                                    isAiGenerated = false,
                                    label = "Custom Frame"
                                )
                            )
                        }
                        dragStart = null
                        dragCurrent = null
                    },
                    onDragCancel = {
                        dragStart = null
                        dragCurrent = null
                    }
                )
            }
    } else {
        modifier.fillMaxSize()
    }

    Box(modifier = boxModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val activeRect = if (dragStart != null && dragCurrent != null) {
                val s = dragStart!!
                val e = dragCurrent!!
                Rect(min(s.x, e.x), min(s.y, e.y), max(s.x, e.x), max(s.y, e.y))
            } else if (targetFrame != null) {
                Rect(
                    left = targetFrame.left * w,
                    top = targetFrame.top * h,
                    right = targetFrame.right * w,
                    bottom = targetFrame.bottom * h
                )
            } else {
                null
            }

            if (activeRect != null) {
                // Dim outside frame slightly for pure optical focus
                val scrim = Obsidian.copy(alpha = if (alignmentScore >= 0.85f) 0.28f else 0.42f)
                drawRect(scrim, Offset.Zero, Size(w, activeRect.top.coerceAtLeast(0f)))
                drawRect(scrim, Offset(0f, activeRect.bottom), Size(w, (h - activeRect.bottom).coerceAtLeast(0f)))
                drawRect(scrim, Offset(0f, activeRect.top), Size(activeRect.left.coerceAtLeast(0f), activeRect.height))
                drawRect(
                    scrim,
                    Offset(activeRect.right, activeRect.top),
                    Size((w - activeRect.right).coerceAtLeast(0f), activeRect.height)
                )

                // Hairline dashed inner border
                drawRect(
                    color = frameColor.copy(alpha = 0.42f),
                    topLeft = activeRect.topLeft,
                    size = activeRect.size,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                )

                // Signature machined corner brackets
                drawCornerBrackets(
                    rect = activeRect,
                    color = if (alignmentScore >= 0.88f) AlignedGreen else frameColor,
                    bracketLength = min(activeRect.width, activeRect.height) * 0.16f,
                    strokePx = 3.dp.toPx()
                )

                // Center alignment target reticle dot
                val cx = activeRect.center.x
                val cy = activeRect.center.y
                val targetColor = if (alignmentScore >= 0.88f) AlignedGreen else frameColor
                drawCircle(
                    color = targetColor,
                    radius = if (alignmentScore >= 0.88f) 6.dp.toPx() else 4.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = targetColor.copy(alpha = 0.35f),
                    radius = 14.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(1.2.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawCornerBrackets(
    rect: Rect,
    color: Color,
    bracketLength: Float,
    strokePx: Float
) {
    val l = bracketLength.coerceIn(18.dp.toPx(), 46.dp.toPx())
    val cap = StrokeCap.Round
    // Top-left
    drawLine(color, rect.topLeft, Offset(rect.left + l, rect.top), strokePx, cap)
    drawLine(color, rect.topLeft, Offset(rect.left, rect.top + l), strokePx, cap)
    // Top-right
    drawLine(color, rect.topRight, Offset(rect.right - l, rect.top), strokePx, cap)
    drawLine(color, rect.topRight, Offset(rect.right, rect.top + l), strokePx, cap)
    // Bottom-left
    drawLine(color, rect.bottomLeft, Offset(rect.left + l, rect.bottom), strokePx, cap)
    drawLine(color, rect.bottomLeft, Offset(rect.left, rect.bottom - l), strokePx, cap)
    // Bottom-right
    drawLine(color, rect.bottomRight, Offset(rect.right - l, rect.bottom), strokePx, cap)
    drawLine(color, rect.bottomRight, Offset(rect.right, rect.bottom - l), strokePx, cap)
}
