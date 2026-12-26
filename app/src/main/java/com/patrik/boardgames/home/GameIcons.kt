package com.patrik.boardgames.home

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.runtime.Composable

/** Simple generic line-art symbols for the home screen tiles (no official game art). */
enum class GameIcon { Pyramid, Chip, Die, Cards, Heart, Tower, Tally, Sheet, Generic }

/** Draws [icon] in [color]; [hole] is the tile colour, used to cut pips and details out of filled shapes. */
@Composable
fun GameIconGlyph(icon: GameIcon, color: Color, hole: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // Work in a 24×24 grid so every glyph has the same visual weight.
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        when (icon) {
            GameIcon.Pyramid -> pyramid(color, u)
            GameIcon.Chip -> {
                drawCircle(color, radius = 10f * u, center = p(12f, 12f))
                drawCircle(hole, radius = 6.2f * u, center = p(12f, 12f), style = Stroke(1.6f * u))
                for (i in 0 until 4) rotate(45f + i * 90f, pivot = p(12f, 12f)) {
                    drawRect(hole, topLeft = p(11f, 2f), size = Size(2f * u, 2.6f * u))
                }
            }
            GameIcon.Die -> {
                drawRoundRect(color, p(3f, 3f), Size(18f * u, 18f * u), CornerRadius(4f * u))
                listOf(7.5f to 7.5f, 16.5f to 16.5f, 12f to 12f, 16.5f to 7.5f, 7.5f to 16.5f).forEach { (x, y) ->
                    drawCircle(hole, radius = 1.6f * u, center = p(x, y))
                }
            }
            GameIcon.Cards -> {
                rotate(-14f, pivot = p(12f, 20f)) {
                    drawRoundRect(color, p(5.5f, 3.5f), Size(11f * u, 16f * u), CornerRadius(2f * u), style = stroke)
                }
                rotate(12f, pivot = p(12f, 20f)) {
                    drawRoundRect(hole, p(7.5f, 3f), Size(11f * u, 16f * u), CornerRadius(2f * u))
                    drawRoundRect(color, p(7.5f, 3f), Size(11f * u, 16f * u), CornerRadius(2f * u))
                    drawCircle(hole, radius = 2f * u, center = p(13f, 11f))
                }
            }
            GameIcon.Heart -> {
                val path = Path().apply {
                    moveTo(12f * u, 20.5f * u)
                    cubicTo(5f * u, 15.5f * u, 2.5f * u, 12f * u, 2.5f * u, 8.5f * u)
                    cubicTo(2.5f * u, 5.5f * u, 4.8f * u, 3.5f * u, 7.4f * u, 3.5f * u)
                    cubicTo(9.4f * u, 3.5f * u, 11f * u, 4.6f * u, 12f * u, 6.3f * u)
                    cubicTo(13f * u, 4.6f * u, 14.6f * u, 3.5f * u, 16.6f * u, 3.5f * u)
                    cubicTo(19.2f * u, 3.5f * u, 21.5f * u, 5.5f * u, 21.5f * u, 8.5f * u)
                    cubicTo(21.5f * u, 12f * u, 19f * u, 15.5f * u, 12f * u, 20.5f * u)
                    close()
                }
                drawPath(path, color)
            }
            GameIcon.Tower -> {
                val path = Path().apply {
                    moveTo(5f * u, 21f * u); lineTo(5f * u, 4f * u)
                    lineTo(8f * u, 4f * u); lineTo(8f * u, 6.5f * u)
                    lineTo(10.5f * u, 6.5f * u); lineTo(10.5f * u, 4f * u)
                    lineTo(13.5f * u, 4f * u); lineTo(13.5f * u, 6.5f * u)
                    lineTo(16f * u, 6.5f * u); lineTo(16f * u, 4f * u)
                    lineTo(19f * u, 4f * u); lineTo(19f * u, 21f * u)
                    close()
                }
                drawPath(path, color)
                drawRoundRect(hole, p(9.5f, 14f), Size(5f * u, 7f * u), CornerRadius(2.5f * u))
                drawRect(hole, topLeft = p(11f, 9f), size = Size(2f * u, 3f * u))
            }
            GameIcon.Tally -> {
                for (i in 0 until 4) {
                    val x = 5f + i * 4.2f
                    drawLine(color, p(x, 5f), p(x, 19f), strokeWidth = 2f * u, cap = StrokeCap.Round)
                }
                drawLine(color, p(3f, 16.5f), p(21f, 7.5f), strokeWidth = 2f * u, cap = StrokeCap.Round)
            }
            GameIcon.Sheet -> {
                // A score sheet: header bar and a grid of boxes.
                drawRoundRect(color, p(3f, 2.5f), Size(18f * u, 19f * u), CornerRadius(3f * u))
                for (row in 0 until 3) for (col in 0 until 3) {
                    drawRoundRect(
                        hole, p(5.4f + col * 4.7f, 7.6f + row * 4.1f), Size(3.8f * u, 3.1f * u), CornerRadius(0.7f * u),
                    )
                }
            }
            GameIcon.Generic -> drawCircle(color, radius = 8f * u, center = p(12f, 12f), style = stroke)
        }
    }
}

private fun DrawScope.pyramid(color: Color, u: Float) {
    // Stepped pyramid: four blocks, each narrower than the one below.
    val r = CornerRadius(0.8f * u)
    drawRoundRect(color, Offset(2f * u, 17f * u), Size(20f * u, 4f * u), r)
    drawRoundRect(color, Offset(5f * u, 12.5f * u), Size(14f * u, 3.6f * u), r)
    drawRoundRect(color, Offset(8f * u, 8f * u), Size(8f * u, 3.6f * u), r)
    drawRoundRect(color, Offset(10.5f * u, 3.5f * u), Size(3f * u, 3.6f * u), r)
}
