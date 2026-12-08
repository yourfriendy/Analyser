package com.yourfriendy.analyser.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Charts read the animation value only inside the draw lambda, so each frame
 * invalidates drawing only (no recomposition) which keeps them smooth.
 */
@Composable
private fun rememberReveal(key: Any, ms: Int = 1000): Animatable<Float, AnimationVector1D> {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(key) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(ms, easing = FastOutSlowInEasing))
    }
    return anim
}

@Composable
fun DonutChart(
    slices: List<Pair<Float, Color>>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier,
) {
    val reveal = rememberReveal(slices)
    val total = slices.sumOf { it.first.toDouble() }.toFloat()
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = reveal.value
            val stroke = size.minDimension * 0.14f
            val d = size.minDimension - stroke
            val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val arcSize = Size(d, d)
            drawArc(
                color = Color(0x14FFFFFF), startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke),
            )
            if (total > 0f) {
                var start = -90f
                for ((v, c) in slices) {
                    val full = v / total * 360f
                    val gap = if (full > 6f) 3f else 0f
                    drawArc(
                        color = c, startAngle = start + gap / 2f,
                        sweepAngle = (full - gap) * r, useCenter = false,
                        topLeft = topLeft, size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Butt),
                    )
                    start += full
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, color = Palette.Text, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(centerBottom, color = Palette.Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun BarChart(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    highlight: Int = -1,
    labels: List<String> = emptyList(),
) {
    val reveal = rememberReveal(values)
    val maxV = max(values.maxOrNull() ?: 0f, 1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size
            if (n == 0) return@Canvas
            val r = reveal.value
            val gap = size.width * 0.012f
            val bw = (size.width - gap * (n - 1)) / n
            val strong = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.45f)))
            val soft = Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.15f)))
            val spread = 6f
            values.forEachIndexed { i, v ->
                val p = ((r * (n + spread) - i) / spread).coerceIn(0f, 1f)
                val h = max(v / maxV * size.height * p, 3f)
                drawRoundRect(
                    brush = if (highlight < 0 || i == highlight) strong else soft,
                    topLeft = Offset(i * (bw + gap), size.height - h),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 3f, bw / 3f),
                )
            }
        }
        AxisLabels(labels, values.size)
    }
}

@Composable
private fun AxisLabels(labels: List<String>, n: Int) {
    if (labels.isEmpty()) return
    if (labels.size == n) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            labels.forEach {
                Text(
                    it, Modifier.weight(1f), color = Palette.Muted, fontSize = 10.sp,
                    textAlign = TextAlign.Center, maxLines = 1,
                )
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, color = Palette.Muted, fontSize = 10.sp, maxLines = 1) }
        }
    }
}

@Composable
fun TrendChart(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    labels: List<String> = emptyList(),
) {
    val reveal = rememberReveal(values, 1200)
    val vals = if (values.size >= 2) values else List(2) { values.firstOrNull() ?: 0f }
    val maxV = max(vals.maxOrNull() ?: 0f, 1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val r = reveal.value
            val w = size.width
            val h = size.height
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(Color(0x12FFFFFF), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            val stepX = w / (vals.size - 1)
            val pts = vals.mapIndexed { i, v ->
                Offset(i * stepX, h * 0.94f - v / maxV * h * 0.82f * r)
            }
            val line = Path()
            line.moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val cx = (p0.x + p1.x) / 2f
                line.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
            val fill = Path()
            fill.addPath(line)
            fill.lineTo(w, h)
            fill.lineTo(0f, h)
            fill.close()
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.40f), Color.Transparent)))
            drawPath(line, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            val last = pts.last()
            drawCircle(color.copy(alpha = 0.3f), 9.dp.toPx(), last)
            drawCircle(color, 4.5.dp.toPx(), last)
        }
        AxisLabels(labels, -1)
    }
}

@Composable
fun HeatMap(grid: IntArray, color: Color, rowLabels: List<String>, modifier: Modifier = Modifier) {
    val reveal = rememberReveal(grid.sum(), 1400)
    val maxV = max(grid.maxOrNull() ?: 0, 1)
    val rowH = 20.dp
    Column(modifier) {
        Row {
            Column(Modifier.width(34.dp)) {
                rowLabels.forEach {
                    Box(Modifier.height(rowH), contentAlignment = Alignment.CenterStart) {
                        Text(it, color = Palette.Muted, fontSize = 10.sp)
                    }
                }
            }
            Canvas(Modifier.fillMaxWidth().height(rowH * 7)) {
                val rv = reveal.value
                val gap = 2.dp.toPx()
                val cw = (size.width - gap * 23) / 24f
                val ch = size.height / 7f - gap
                val corner = CornerRadius(3.dp.toPx())
                for (c in 0 until 24) {
                    val p = ((rv * 32f - c) / 8f).coerceIn(0f, 1f)
                    for (r in 0 until 7) {
                        val v = grid[r * 24 + c]
                        val a = ((0.06f + 0.94f * v / maxV) * p).coerceIn(0.03f, 1f)
                        drawRoundRect(
                            color.copy(alpha = a),
                            topLeft = Offset(c * (cw + gap), r * (ch + gap) + gap / 2f),
                            size = Size(cw, ch),
                            cornerRadius = corner,
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 34.dp, top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { Text(it, color = Palette.Muted, fontSize = 10.sp) }
        }
    }
}
