package com.superreader.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.superreader.app.ui.theme.BankBlue
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft

@Composable
fun NfcCardMark(
    modifier: Modifier = Modifier,
    color: Color = Pine,
    fill: Color = PineSoft
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.024f
        val cardW = size.width * 0.52f
        val cardH = cardW * 0.62f
        val radius = CornerRadius(cardH * 0.13f)

        rotate(-11f, pivot = Offset(size.width * 0.60f, size.height * 0.34f)) {
            drawRoundRect(
                color = fill.copy(alpha = 0.55f),
                topLeft = Offset(size.width * 0.36f, size.height * 0.06f),
                size = Size(cardW, cardH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = color.copy(alpha = 0.30f),
                topLeft = Offset(size.width * 0.36f, size.height * 0.06f),
                size = Size(cardW, cardH),
                cornerRadius = radius,
                style = Stroke(stroke * 0.8f)
            )
        }

        rotate(-2f, pivot = Offset(size.width * 0.48f, size.height * 0.50f)) {
            drawRoundRect(
                color = color.copy(alpha = 0.08f),
                topLeft = Offset(size.width * 0.22f, size.height * 0.20f),
                size = Size(cardW, cardH),
                cornerRadius = radius
            )
        }

        val frontLeft = size.width * 0.05f
        val frontTop = size.height * 0.34f
        rotate(5f, pivot = Offset(frontLeft + cardW / 2f, frontTop + cardH / 2f)) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(cardW, cardH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(cardW, cardH),
                cornerRadius = radius,
                style = Stroke(stroke)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(frontLeft + stroke * 1.6f, frontTop + stroke * 1.6f),
                size = Size(cardW * 0.34f, cardH * 0.09f),
                cornerRadius = CornerRadius(cardH * 0.045f)
            )

            val chipW = cardW * 0.17f
            val chipH = cardH * 0.17f
            val chipLeft = frontLeft + cardW * 0.12f
            val chipTop = frontTop + cardH * 0.32f
            drawRoundRect(
                color = fill,
                topLeft = Offset(chipLeft, chipTop),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(chipH * 0.25f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(chipLeft, chipTop),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(chipH * 0.25f),
                style = Stroke(stroke * 0.7f)
            )
            drawLine(
                color,
                Offset(chipLeft, chipTop + chipH * 0.5f),
                Offset(chipLeft + chipW, chipTop + chipH * 0.5f),
                stroke * 0.5f
            )

            val lineY = frontTop + cardH * 0.74f
            drawLine(
                color.copy(alpha = 0.35f),
                Offset(frontLeft + cardW * 0.12f, lineY),
                Offset(frontLeft + cardW * 0.44f, lineY),
                stroke * 0.7f,
                cap = StrokeCap.Round
            )
            drawLine(
                color.copy(alpha = 0.20f),
                Offset(frontLeft + cardW * 0.12f, lineY + cardH * 0.10f),
                Offset(frontLeft + cardW * 0.62f, lineY + cardH * 0.10f),
                stroke * 0.7f,
                cap = StrokeCap.Round
            )
        }

        val centerY = size.height * 0.52f
        val startX = size.width * 0.70f
        repeat(3) { index ->
            val arcSize = size.minDimension * (0.12f + index * 0.11f)
            drawArc(
                color = color.copy(alpha = 0.85f - index * 0.22f),
                startAngle = -46f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(startX - arcSize * 0.35f, centerY - arcSize / 2f),
                size = Size(arcSize, arcSize),
                style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun NfcWaves(
    modifier: Modifier = Modifier,
    color: Color = Pine,
    accent: Color = Pine
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.055f
        val center = Offset(size.width * 0.30f, size.height / 2f)
        repeat(4) { index ->
            val radius = size.minDimension * (0.13f + index * 0.105f)
            drawArc(
                color = color.copy(alpha = 1f - index * 0.18f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        drawCircle(accent, radius = stroke * 0.95f, center = center)
    }
}

@Composable
fun BankCardMark(modifier: Modifier = Modifier, color: Color = BankBlue) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.045f
        val cardW = size.width * 0.68f
        val cardH = size.height * 0.46f
        val left = (size.width - cardW) / 2f
        val top = size.height * 0.18f
        drawRoundRect(
            color = color.copy(alpha = 0.10f),
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(cardH * 0.12f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(cardH * 0.12f),
            style = Stroke(stroke)
        )
        drawRect(
            color = color,
            topLeft = Offset(left, top + cardH * 0.28f),
            size = Size(cardW, cardH * 0.13f)
        )
        drawCircle(
            color = color,
            radius = cardH * 0.12f,
            center = Offset(left + cardW * 0.22f, top + cardH * 0.66f)
        )
        drawLine(
            color = color,
            start = Offset(left + cardW * 0.42f, top + cardH * 0.66f),
            end = Offset(left + cardW * 0.78f, top + cardH * 0.66f),
            strokeWidth = stroke
        )
    }
}
