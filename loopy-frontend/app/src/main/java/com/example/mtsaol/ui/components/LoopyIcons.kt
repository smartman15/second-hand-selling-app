package com.example.mtsaol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun ChatBubbleIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.085f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // 1. Balon chat depan (kiri atas, ekor di kiri bawah)
        val frontPath = Path().apply {
            moveTo(w * 0.14f, h * 0.24f)
            lineTo(w * 0.14f, h * 0.62f)
            lineTo(w * 0.25f, h * 0.62f)
            lineTo(w * 0.22f, h * 0.76f)
            lineTo(w * 0.36f, h * 0.62f)
            lineTo(w * 0.64f, h * 0.62f)
            lineTo(w * 0.64f, h * 0.24f)
            close()
        }

        // Gambar balon depan dengan sudut membulat halus
        val frontRounded = Path().apply {
            val r = w * 0.10f
            // Mulai dari atas kiri setelah radius
            moveTo(w * 0.14f + r, h * 0.20f)
            lineTo(w * 0.66f - r, h * 0.20f)
            quadraticTo(w * 0.66f, h * 0.20f, w * 0.66f, h * 0.20f + r)
            lineTo(w * 0.66f, h * 0.58f - r)
            quadraticTo(w * 0.66f, h * 0.58f, w * 0.66f - r, h * 0.58f)
            // Ekor bawah kiri
            lineTo(w * 0.36f, h * 0.58f)
            lineTo(w * 0.23f, h * 0.70f)
            lineTo(w * 0.25f, h * 0.58f)
            lineTo(w * 0.14f + r, h * 0.58f)
            quadraticTo(w * 0.14f, h * 0.58f, w * 0.14f, h * 0.58f - r)
            lineTo(w * 0.14f, h * 0.20f + r)
            quadraticTo(w * 0.14f, h * 0.20f, w * 0.14f + r, h * 0.20f)
            close()
        }
        drawPath(path = frontRounded, color = tint, style = stroke)

        // 2. Balon chat belakang (kanan bawah, ekor di kanan bawah)
        val backRounded = Path().apply {
            val r = w * 0.10f
            // Mulai dari sisi kanan balon depan (sambungan garis)
            moveTo(w * 0.66f, h * 0.36f)
            lineTo(w * 0.86f - r, h * 0.36f)
            quadraticTo(w * 0.86f, h * 0.36f, w * 0.86f, h * 0.36f + r)
            lineTo(w * 0.86f, h * 0.72f - r)
            quadraticTo(w * 0.86f, h * 0.72f, w * 0.86f - r, h * 0.72f)
            // Ekor bawah kanan
            lineTo(w * 0.75f, h * 0.72f)
            lineTo(w * 0.77f, h * 0.84f)
            lineTo(w * 0.64f, h * 0.72f)
            lineTo(w * 0.40f + r, h * 0.72f)
            quadraticTo(w * 0.40f, h * 0.72f, w * 0.40f, h * 0.72f - r)
            lineTo(w * 0.40f, h * 0.58f)
        }
        drawPath(path = backRounded, color = tint, style = stroke)
    }
}

@Composable
fun ClockOutlineIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = minOf(w, h) * 0.42f
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )
        // Jarum vertikal (12)
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.50f, h * 0.26f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        // Jarum horizontal kanan (3)
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.68f, h * 0.52f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ExploreCompassIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.9.dp.toPx()
        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.40f
        drawCircle(
            color = tint,
            radius = radius,
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = strokeWidth)
        )
        val needle = Path().apply {
            moveTo(w * 0.64f, h * 0.36f)
            lineTo(w * 0.55f, h * 0.55f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w * 0.45f, h * 0.45f)
            close()
        }
        drawPath(
            path = needle,
            color = tint,
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}