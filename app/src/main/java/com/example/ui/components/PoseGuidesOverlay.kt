package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PoseCatalog
import com.example.data.PoseCategory
import com.example.data.PoseGuide
import com.example.ui.theme.AmberGold
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Graphite
import com.example.ui.theme.Hairline
import com.example.ui.theme.Obsidian
import com.example.ui.theme.SilverMist
import com.example.ui.theme.WarmIvory

@Composable
fun PoseGuideCanvas(
    poseId: String,
    modifier: Modifier = Modifier,
    color: Color = WarmIvory,
    opacity: Float = 0.72f,
    mirrored: Boolean = false,
    strokeWidthDp: Float = 2.6f
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(
            width = strokeWidthDp * density,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val drawColor = color.copy(alpha = opacity.coerceIn(0.1f, 1f))
        val softColor = color.copy(alpha = (opacity * 0.4f).coerceIn(0.05f, 0.5f))

        withTransform({
            if (mirrored) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
            }
        }) {
            drawPoseGeometry(poseId, drawColor, softColor, stroke)
        }
    }
}

private fun DrawScope.drawPoseGeometry(
    poseId: String,
    line: Color,
    soft: Color,
    stroke: Stroke
) {
    val w = size.width
    val h = size.height
    fun pt(x: Float, y: Float) = Offset(w * x, h * y)

    when (poseId) {
        "p_shoulder" -> {
            drawCircle(line, radius = w * 0.11f, center = pt(0.50f, 0.30f), style = stroke)
            val body = Path().apply {
                moveTo(w * 0.25f, h * 0.85f)
                quadraticTo(w * 0.28f, h * 0.48f, w * 0.46f, h * 0.44f)
                lineTo(w * 0.64f, h * 0.49f)
                quadraticTo(w * 0.78f, h * 0.56f, w * 0.76f, h * 0.85f)
            }
            drawPath(body, line, style = stroke)
            drawLine(soft, pt(0.32f, 0.52f), pt(0.68f, 0.62f), strokeWidth = stroke.width * 0.7f)
        }

        "p_profile" -> {
            val head = Path().apply {
                moveTo(w * 0.48f, h * 0.20f)
                cubicTo(w * 0.64f, h * 0.20f, w * 0.68f, h * 0.30f, w * 0.66f, h * 0.35f)
                lineTo(w * 0.71f, h * 0.38f)
                lineTo(w * 0.65f, h * 0.41f)
                quadraticTo(w * 0.62f, h * 0.47f, w * 0.53f, h * 0.48f)
                quadraticTo(w * 0.42f, h * 0.46f, w * 0.40f, h * 0.32f)
                quadraticTo(w * 0.40f, h * 0.22f, w * 0.48f, h * 0.20f)
            }
            drawPath(head, line, style = stroke)
            val torso = Path().apply {
                moveTo(w * 0.44f, h * 0.48f)
                lineTo(w * 0.42f, h * 0.58f)
                quadraticTo(w * 0.26f, h * 0.66f, w * 0.26f, h * 0.88f)
                moveTo(w * 0.56f, h * 0.48f)
                lineTo(w * 0.58f, h * 0.58f)
                quadraticTo(w * 0.72f, h * 0.66f, w * 0.70f, h * 0.88f)
            }
            drawPath(torso, line, style = stroke)
        }

        "p_close" -> {
            drawOval(
                line,
                topLeft = pt(0.32f, 0.20f),
                size = Size(w * 0.36f, h * 0.34f),
                style = stroke
            )
            val hand = Path().apply {
                moveTo(w * 0.28f, h * 0.86f)
                quadraticTo(w * 0.29f, h * 0.62f, w * 0.38f, h * 0.50f)
                lineTo(w * 0.43f, h * 0.46f)
                moveTo(w * 0.58f, h * 0.54f)
                quadraticTo(w * 0.74f, h * 0.64f, w * 0.78f, h * 0.86f)
            }
            drawPath(hand, line, style = stroke)
            drawLine(soft, pt(0.42f, 0.35f), pt(0.58f, 0.35f), strokeWidth = stroke.width * 0.6f)
        }

        "p_seated_tilt" -> {
            drawCircle(line, radius = w * 0.10f, center = pt(0.56f, 0.28f), style = stroke)
            val form = Path().apply {
                moveTo(w * 0.22f, h * 0.86f)
                lineTo(w * 0.38f, h * 0.54f)
                quadraticTo(w * 0.48f, h * 0.42f, w * 0.62f, h * 0.46f)
                lineTo(w * 0.76f, h * 0.68f)
                lineTo(w * 0.62f, h * 0.86f)
            }
            drawPath(form, line, style = stroke)
            drawLine(soft, pt(0.10f, 0.18f), pt(0.40f, 0.50f), strokeWidth = stroke.width * 0.5f)
            drawLine(soft, pt(0.10f, 0.30f), pt(0.32f, 0.58f), strokeWidth = stroke.width * 0.5f)
        }

        "c_latte" -> {
            // Tabletop cup + saucer + plate flatlay composition guide
            drawCircle(line, radius = w * 0.16f, center = pt(0.36f, 0.60f), style = stroke)
            drawCircle(soft, radius = w * 0.10f, center = pt(0.36f, 0.60f), style = stroke)
            drawOval(line, topLeft = pt(0.52f, 0.36f), size = Size(w * 0.32f, h * 0.22f), style = stroke)
            drawRoundRect(
                soft,
                topLeft = pt(0.18f, 0.20f),
                size = Size(w * 0.26f, h * 0.18f),
                style = stroke
            )
        }

        "c_table" -> {
            drawCircle(line, radius = w * 0.09f, center = pt(0.50f, 0.28f), style = stroke)
            val shoulders = Path().apply {
                moveTo(w * 0.26f, h * 0.64f)
                quadraticTo(w * 0.30f, h * 0.42f, w * 0.50f, h * 0.42f)
                quadraticTo(w * 0.70f, h * 0.42f, w * 0.74f, h * 0.64f)
            }
            drawPath(shoulders, line, style = stroke)
            drawLine(line, pt(0.12f, 0.66f), pt(0.88f, 0.66f), strokeWidth = stroke.width)
            drawRoundRect(soft, topLeft = pt(0.42f, 0.60f), size = Size(w * 0.16f, h * 0.06f), style = stroke)
        }

        "c_toast" -> {
            val glass = Path().apply {
                moveTo(w * 0.38f, h * 0.30f)
                lineTo(w * 0.62f, h * 0.30f)
                lineTo(w * 0.58f, h * 0.64f)
                lineTo(w * 0.42f, h * 0.64f)
                close()
            }
            drawPath(glass, line, style = stroke)
            val hand = Path().apply {
                moveTo(w * 0.34f, h * 0.88f)
                lineTo(w * 0.42f, h * 0.64f)
                moveTo(w * 0.66f, h * 0.88f)
                lineTo(w * 0.58f, h * 0.64f)
                moveTo(w * 0.60f, h * 0.46f)
                quadraticTo(w * 0.74f, h * 0.52f, w * 0.70f, h * 0.68f)
            }
            drawPath(hand, line, style = stroke)
        }

        "f_stride" -> {
            drawCircle(line, radius = w * 0.065f, center = pt(0.50f, 0.19f), style = stroke)
            val body = Path().apply {
                moveTo(w * 0.50f, h * 0.26f)
                lineTo(w * 0.50f, h * 0.56f)
                // Arms
                moveTo(w * 0.38f, h * 0.34f)
                lineTo(w * 0.50f, h * 0.31f)
                lineTo(w * 0.63f, h * 0.46f)
                // Striding legs
                moveTo(w * 0.50f, h * 0.56f)
                lineTo(w * 0.36f, h * 0.86f)
                moveTo(w * 0.50f, h * 0.56f)
                lineTo(w * 0.64f, h * 0.84f)
            }
            drawPath(body, line, style = stroke)
        }

        "f_lean" -> {
            drawLine(soft, pt(0.24f, 0.14f), pt(0.24f, 0.88f), strokeWidth = stroke.width * 0.7f)
            drawCircle(line, radius = w * 0.065f, center = pt(0.40f, 0.22f), style = stroke)
            val figure = Path().apply {
                moveTo(w * 0.38f, h * 0.29f)
                lineTo(w * 0.36f, h * 0.55f)
                lineTo(w * 0.52f, h * 0.86f)
                moveTo(w * 0.36f, h * 0.55f)
                lineTo(w * 0.44f, h * 0.70f)
                lineTo(w * 0.35f, h * 0.86f)
                moveTo(w * 0.38f, h * 0.36f)
                lineTo(w * 0.52f, h * 0.48f)
            }
            drawPath(figure, line, style = stroke)
        }

        "f_low" -> {
            drawLine(soft, pt(0.18f, 0.88f), pt(0.42f, 0.20f), strokeWidth = stroke.width * 0.5f)
            drawLine(soft, pt(0.82f, 0.88f), pt(0.58f, 0.20f), strokeWidth = stroke.width * 0.5f)
            drawCircle(line, radius = w * 0.06f, center = pt(0.50f, 0.22f), style = stroke)
            val figure = Path().apply {
                moveTo(w * 0.40f, h * 0.35f)
                lineTo(w * 0.50f, h * 0.30f)
                lineTo(w * 0.62f, h * 0.42f)
                moveTo(w * 0.50f, h * 0.30f)
                lineTo(w * 0.50f, h * 0.58f)
                lineTo(w * 0.36f, h * 0.88f)
                moveTo(w * 0.50f, h * 0.58f)
                lineTo(w * 0.64f, h * 0.88f)
            }
            drawPath(figure, line, style = stroke)
        }

        "f_sit" -> {
            // Stairs diagonal
            val stairs = Path().apply {
                moveTo(w * 0.16f, h * 0.78f)
                lineTo(w * 0.42f, h * 0.78f)
                lineTo(w * 0.42f, h * 0.62f)
                lineTo(w * 0.70f, h * 0.62f)
                lineTo(w * 0.70f, h * 0.46f)
                lineTo(w * 0.88f, h * 0.46f)
            }
            drawPath(stairs, soft, style = stroke)
            drawCircle(line, radius = w * 0.065f, center = pt(0.52f, 0.26f), style = stroke)
            val body = Path().apply {
                moveTo(w * 0.50f, h * 0.33f)
                lineTo(w * 0.52f, h * 0.56f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.30f, h * 0.86f)
                moveTo(w * 0.52f, h * 0.56f)
                lineTo(w * 0.46f, h * 0.68f)
                lineTo(w * 0.56f, h * 0.86f)
            }
            drawPath(body, line, style = stroke)
        }

        "m_classic" -> {
            drawRoundRect(
                soft,
                topLeft = pt(0.14f, 0.10f),
                size = Size(w * 0.72f, h * 0.80f),
                style = stroke
            )
            drawCircle(line, radius = w * 0.08f, center = pt(0.46f, 0.28f), style = stroke)
            // Phone rect near chest
            drawRoundRect(
                line,
                topLeft = pt(0.48f, 0.40f),
                size = Size(w * 0.11f, h * 0.13f),
                style = stroke
            )
            val body = Path().apply {
                moveTo(w * 0.30f, h * 0.86f)
                quadraticTo(w * 0.32f, h * 0.46f, w * 0.46f, h * 0.42f)
                moveTo(w * 0.64f, h * 0.86f)
                quadraticTo(w * 0.65f, h * 0.58f, w * 0.59f, h * 0.46f)
            }
            drawPath(body, line, style = stroke)
        }

        "m_crop" -> {
            drawRoundRect(
                soft,
                topLeft = pt(0.18f, 0.08f),
                size = Size(w * 0.64f, h * 0.84f),
                style = stroke
            )
            drawCircle(line, radius = w * 0.06f, center = pt(0.50f, 0.20f), style = stroke)
            drawRoundRect(
                line,
                topLeft = pt(0.46f, 0.28f),
                size = Size(w * 0.08f, h * 0.09f),
                style = stroke
            )
            val fig = Path().apply {
                moveTo(w * 0.40f, h * 0.36f)
                lineTo(w * 0.60f, h * 0.36f)
                lineTo(w * 0.58f, h * 0.58f)
                lineTo(w * 0.42f, h * 0.58f)
                close()
                moveTo(w * 0.44f, h * 0.58f)
                lineTo(w * 0.38f, h * 0.88f)
                moveTo(w * 0.56f, h * 0.58f)
                lineTo(w * 0.64f, h * 0.88f)
            }
            drawPath(fig, line, style = stroke)
        }

        "t_horizon" -> {
            drawLine(soft, pt(0.08f, 0.66f), pt(0.92f, 0.66f), strokeWidth = stroke.width * 0.8f)
            drawCircle(line, radius = w * 0.06f, center = pt(0.66f, 0.44f), style = stroke)
            val body = Path().apply {
                moveTo(w * 0.66f, h * 0.50f)
                lineTo(w * 0.66f, h * 0.72f)
                moveTo(w * 0.56f, h * 0.56f)
                lineTo(w * 0.76f, h * 0.56f)
                moveTo(w * 0.66f, h * 0.72f)
                lineTo(w * 0.59f, h * 0.88f)
                moveTo(w * 0.66f, h * 0.72f)
                lineTo(w * 0.73f, h * 0.88f)
            }
            drawPath(body, line, style = stroke)
        }

        "t_arch" -> {
            val arch = Path().apply {
                moveTo(w * 0.22f, h * 0.88f)
                lineTo(w * 0.22f, h * 0.40f)
                quadraticTo(w * 0.50f, h * 0.06f, w * 0.78f, h * 0.40f)
                lineTo(w * 0.78f, h * 0.88f)
            }
            drawPath(arch, soft, style = stroke)
            drawCircle(line, radius = w * 0.06f, center = pt(0.50f, 0.46f), style = stroke)
            drawLine(line, pt(0.50f, 0.52f), pt(0.50f, 0.74f), strokeWidth = stroke.width)
            drawLine(line, pt(0.50f, 0.74f), pt(0.43f, 0.88f), strokeWidth = stroke.width)
            drawLine(line, pt(0.50f, 0.74f), pt(0.57f, 0.88f), strokeWidth = stroke.width)
        }

        "t_balcony" -> {
            drawLine(soft, pt(0.08f, 0.58f), pt(0.92f, 0.58f), strokeWidth = stroke.width)
            drawLine(soft, pt(0.24f, 0.58f), pt(0.24f, 0.88f), strokeWidth = stroke.width * 0.7f)
            drawLine(soft, pt(0.52f, 0.58f), pt(0.52f, 0.88f), strokeWidth = stroke.width * 0.7f)
            drawLine(soft, pt(0.80f, 0.58f), pt(0.80f, 0.88f), strokeWidth = stroke.width * 0.7f)
            drawCircle(line, radius = w * 0.065f, center = pt(0.42f, 0.34f), style = stroke)
            val body = Path().apply {
                moveTo(w * 0.40f, h * 0.41f)
                lineTo(w * 0.38f, h * 0.66f)
                lineTo(w * 0.34f, h * 0.88f)
                moveTo(w * 0.40f, h * 0.46f)
                lineTo(w * 0.58f, h * 0.58f)
            }
            drawPath(body, line, style = stroke)
        }

        "d_walk" -> {
            // Two side-by-side walking figures
            listOf(0.38f, 0.60f).forEachIndexed { idx, cx ->
                val headY = if (idx == 0) 0.25f else 0.28f
                drawCircle(line, radius = w * 0.06f, center = pt(cx, headY), style = stroke)
                val p = Path().apply {
                    moveTo(w * cx, h * (headY + 0.06f))
                    lineTo(w * cx, h * 0.58f)
                    lineTo(w * (cx - 0.07f), h * 0.86f)
                    moveTo(w * cx, h * 0.58f)
                    lineTo(w * (cx + 0.08f), h * 0.86f)
                }
                drawPath(p, line, style = stroke)
            }
        }

        "d_laugh" -> {
            drawCircle(line, radius = w * 0.08f, center = pt(0.40f, 0.34f), style = stroke)
            drawCircle(line, radius = w * 0.08f, center = pt(0.58f, 0.36f), style = stroke)
            val shoulders = Path().apply {
                moveTo(w * 0.18f, h * 0.86f)
                quadraticTo(w * 0.22f, h * 0.50f, w * 0.42f, h * 0.46f)
                quadraticTo(w * 0.54f, h * 0.48f, w * 0.64f, h * 0.48f)
                quadraticTo(w * 0.80f, h * 0.54f, w * 0.82f, h * 0.86f)
            }
            drawPath(shoulders, line, style = stroke)
        }

        else -> {
            drawCircle(line, radius = w * 0.10f, center = pt(0.50f, 0.32f), style = stroke)
            drawArc(
                line,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = pt(0.24f, 0.48f),
                size = Size(w * 0.52f, h * 0.52f),
                style = stroke
            )
        }
    }
}

@Composable
fun PosePickerSheet(
    selectedPose: PoseGuide?,
    opacity: Float,
    mirrored: Boolean,
    onSelectPose: (PoseGuide?) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onToggleMirror: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeCategory by remember { mutableStateOf(PoseCategory.PORTRAIT) }
    val filteredPoses = remember(activeCategory) {
        PoseCatalog.allPoses.filter { it.category == activeCategory }
    }

    Surface(
        color = Charcoal,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Hairline,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Hairline)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Pose Guides",
                        style = MaterialTheme.typography.headlineSmall,
                        color = WarmIvory
                    )
                    Text(
                        text = selectedPose?.tip ?: "Select an on-camera guide overlay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedPose != null) {
                        IconButton(
                            onClick = onToggleMirror,
                            modifier = Modifier.testTag("pose_mirror_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flip,
                                contentDescription = "Mirror pose guide",
                                tint = if (mirrored) AmberGold else WarmIvory
                            )
                        }
                        Surface(
                            onClick = { onSelectPose(null) },
                            color = Graphite,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("pose_clear_button")
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmIvory,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pose_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close pose guides",
                            tint = SilverMist
                        )
                    }
                }
            }

            if (selectedPose != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "OPACITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist
                    )
                    Slider(
                        value = opacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0.25f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberGold,
                            activeTrackColor = AmberGold,
                            inactiveTrackColor = Hairline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(opacity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PoseCategory.entries.forEach { category ->
                    val selected = category == activeCategory
                    Surface(
                        onClick = { activeCategory = category },
                        shape = CircleShape,
                        color = if (selected) AmberGold else Graphite,
                        modifier = Modifier.testTag("pose_cat_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Obsidian else WarmIvory,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                items(filteredPoses, key = { it.id }) { pose ->
                    val isSelected = selectedPose?.id == pose.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) AmberGold.copy(alpha = 0.14f) else Obsidian)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) AmberGold else Hairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelectPose(if (isSelected) null else pose)
                            }
                            .padding(8.dp)
                            .testTag("pose_item_${pose.id}")
                    ) {
                        PoseGuideCanvas(
                            poseId = pose.id,
                            color = if (isSelected) AmberGold else WarmIvory,
                            opacity = 0.88f,
                            strokeWidthDp = 1.9f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.95f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pose.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) AmberGold else SilverMist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
