package com.zelloD.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DZeloLogo(
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    showText: Boolean = true,
    fontSize: Float = 24f
) {
    val themeBgColor = MaterialTheme.colorScheme.background
    val themeTextColor = MaterialTheme.colorScheme.onBackground

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // High fidelity vector-drawn custom logo
        Canvas(
            modifier = Modifier
                .size(size)
                .aspectRatio(1f)
        ) {
            val w = this.size.width
            val h = this.size.height

            // Custom gradient for the D shape (Lime bright to solid green)
            val logoGradient = Brush.linearGradient(
                colors = listOf(Color(0xFFCCFF00), Color(0xFF66BB00)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )

            // 1. Draw horizontal speed pill-lines on the left
            val pillThickness = h * 0.06f
            val pillRadius = CornerRadius(pillThickness / 2f, pillThickness / 2f)

            // Top pill
            drawRoundRect(
                brush = logoGradient,
                topLeft = Offset(w * 0.05f, h * 0.36f),
                size = Size(w * 0.28f, pillThickness),
                cornerRadius = pillRadius
            )

            // Middle pill (longer)
            drawRoundRect(
                brush = logoGradient,
                topLeft = Offset(w * 0.01f, h * 0.46f),
                size = Size(w * 0.36f, pillThickness),
                cornerRadius = pillRadius
            )

            // Bottom pill
            drawRoundRect(
                brush = logoGradient,
                topLeft = Offset(w * 0.08f, h * 0.56f),
                size = Size(w * 0.25f, pillThickness),
                cornerRadius = pillRadius
            )

            // 2. Draw the outer stylized "D" shape
            val dPath = Path().apply {
                // Outer D outline
                val left = w * 0.35f
                val top = h * 0.16f
                val rightX = w * 0.94f
                val bottom = h * 0.84f
                
                moveTo(left, top)
                lineTo(w * 0.65f, top)
                // Curve to right side
                cubicTo(
                    rightX, top,
                    rightX, bottom,
                    w * 0.65f, bottom
                )
                lineTo(left, bottom)
                // Draw bottom angled step for "D" block look
                lineTo(left, h * 0.76f)
                lineTo(w * 0.40f, h * 0.76f)
                lineTo(w * 0.45f, h * 0.24f)
                lineTo(left, h * 0.24f)
                close()
            }
            drawPath(
                path = dPath,
                brush = logoGradient
            )

            // 3. Draw the inner center hole "counter" of the D
            val holePath = Path().apply {
                val leftHole = w * 0.48f
                val topHole = h * 0.30f
                val rightHole = w * 0.74f
                val bottomHole = h * 0.70f

                moveTo(leftHole, topHole)
                lineTo(w * 0.62f, topHole)
                cubicTo(
                    rightHole, topHole,
                    rightHole, bottomHole,
                    w * 0.62f, bottomHole
                )
                lineTo(leftHole, bottomHole)
                close()
            }
            // Draw hole matching the theme background dynamically
            drawPath(
                path = holePath,
                color = themeBgColor
            )

            // 4. Draw inside the hole: The Download Arrow and Tray
            val arrowLeft = w * 0.53f
            val arrowRight = w * 0.67f
            val arrowMid = (arrowLeft + arrowRight) / 2f
            
            // Draw download tray inside the D counter
            val trayPath = Path().apply {
                val trayY = h * 0.61f
                val trayH = h * 0.08f
                val trayWRight = w * 0.69f
                val trayWLeft = w * 0.51f
                
                moveTo(trayWLeft, trayY - trayH)
                lineTo(trayWLeft, trayY)
                lineTo(trayWRight, trayY)
                lineTo(trayWRight, trayY - trayH)
            }
            drawPath(
                path = trayPath,
                brush = logoGradient,
                style = Stroke(width = w * 0.04f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Draw download arrow in theme text color
            val arrowPath = Path().apply {
                val topY = h * 0.36f
                val stemBottomY = h * 0.53f
                val tipY = h * 0.58f
                val stemWidth = w * 0.045f
                
                // Vertical Stem
                moveTo(arrowMid - stemWidth / 2f, topY)
                lineTo(arrowMid + stemWidth / 2f, topY)
                lineTo(arrowMid + stemWidth / 2f, stemBottomY)
                lineTo(arrowMid - stemWidth / 2f, stemBottomY)
                close()
            }
            drawPath(path = arrowPath, color = themeTextColor)

            // Arrow Tip (V shape)
            val tipPath = Path().apply {
                val stemBottomY = h * 0.50f
                val tipY = h * 0.59f
                
                moveTo(arrowMid - w * 0.08f, stemBottomY)
                lineTo(arrowMid, tipY)
                lineTo(arrowMid + w * 0.08f, stemBottomY)
                close()
            }
            drawPath(path = tipPath, color = themeTextColor)
        }

        if (showText) {
            Spacer(modifier = Modifier.width(8.dp))
            Row {
                Text(
                    text = "D",
                    fontSize = fontSize.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFFCCFF00) // Beautiful brand lime
                )
                Text(
                    text = "-Zelo",
                    fontSize = fontSize.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = themeTextColor
                )
            }
        }
    }
}
