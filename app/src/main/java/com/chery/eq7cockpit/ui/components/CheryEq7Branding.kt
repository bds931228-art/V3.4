package com.chery.eq7cockpit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7cockpit.ui.theme.*

/**
 * Vector Chery Emblem (Geometric A-Crest inside Oval Ring)
 */
@Composable
fun CheryEmblemIcon(
    modifier: Modifier = Modifier,
    accentColor: Color = CockpitCyan
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Outer metallic oval ring
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color.White, accentColor, Color(0xFF90A4AE))
            ),
            topLeft = Offset(w * 0.06f, h * 0.18f),
            size = Size(w * 0.88f, h * 0.64f),
            style = Stroke(width = w * 0.065f)
        )

        // Inner geometric A-pyramid wings
        val leftWing = Path().apply {
            moveTo(cx, h * 0.14f)
            lineTo(w * 0.24f, h * 0.78f)
            lineTo(w * 0.36f, h * 0.78f)
            lineTo(cx, h * 0.34f)
            close()
        }
        val rightWing = Path().apply {
            moveTo(cx, h * 0.14f)
            lineTo(w * 0.76f, h * 0.78f)
            lineTo(w * 0.64f, h * 0.78f)
            lineTo(cx, h * 0.34f)
            close()
        }
        val crossBar = Path().apply {
            moveTo(w * 0.33f, h * 0.57f)
            lineTo(w * 0.67f, h * 0.57f)
            lineTo(w * 0.62f, h * 0.66f)
            lineTo(w * 0.38f, h * 0.66f)
            close()
        }

        drawPath(leftWing, color = Color.White)
        drawPath(rightWing, color = Color.White)
        drawPath(crossBar, color = accentColor)
    }
}

/**
 * Full Chery eQ7 Brand Badge (Emblem + CHERY wordmark + glowing eQ7 tag)
 */
@Composable
fun CheryEq7Badge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (compact) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF132238), Color(0xFF0B1320))
                    )
                )
                .border(1.dp, CockpitCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CheryEmblemIcon(
                modifier = Modifier
                    .width(38.dp)
                    .height(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "CHERY ",
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "eQ7",
                    color = CockpitCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    } else {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF122136), Color(0xFF0B1422))
                    )
                )
                .border(1.dp, CockpitCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CheryEmblemIcon(
                modifier = Modifier
                    .width(34.dp)
                    .height(20.dp)
            )
            Text(
                text = "CHERY",
                color = CockpitTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(CockpitCyan.copy(alpha = 0.18f))
                    .border(1.dp, CockpitCyan.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "eQ7",
                    color = CockpitCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Top-Down Glowing Neon Wireframe of the Chery eQ7 SUV (for TPMS & Vehicle Controls)
 */
@Composable
fun CheryEq7TopDownWireframe(
    modifier: Modifier = Modifier,
    accentColor: Color = CockpitCyan,
    trunkOpen: Boolean = false,
    chargePortOpen: Boolean = false,
    doorsLocked: Boolean = true
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Ambient radial underglow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, h * 0.5f),
                radius = h * 0.52f
            ),
            radius = h * 0.52f,
            center = Offset(cx, h * 0.5f)
        )

        val bodyLeft = w * 0.22f
        val bodyRight = w * 0.78f
        val bodyWidth = bodyRight - bodyLeft

        // 4 Wheels
        val wheelW = w * 0.08f
        val wheelH = h * 0.15f
        val wheelPositions = listOf(
            Offset(bodyLeft - wheelW * 0.55f, h * 0.19f),
            Offset(bodyRight - wheelW * 0.45f, h * 0.19f),
            Offset(bodyLeft - wheelW * 0.55f, h * 0.67f),
            Offset(bodyRight - wheelW * 0.45f, h * 0.67f)
        )
        wheelPositions.forEach { pos ->
            drawRoundRect(
                color = accentColor.copy(alpha = 0.35f),
                topLeft = pos,
                size = Size(wheelW, wheelH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = accentColor,
                topLeft = pos,
                size = Size(wheelW, wheelH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Main SUV Chassis Silhouette
        val bodyPath = Path().apply {
            moveTo(cx, h * 0.04f)
            cubicTo(w * 0.68f, h * 0.04f, bodyRight, h * 0.10f, bodyRight, h * 0.22f)
            lineTo(bodyRight, h * 0.80f)
            cubicTo(bodyRight, h * 0.91f, w * 0.70f, h * 0.95f, cx, h * 0.95f)
            cubicTo(w * 0.30f, h * 0.95f, bodyLeft, h * 0.91f, bodyLeft, h * 0.80f)
            lineTo(bodyLeft, h * 0.22f)
            cubicTo(bodyLeft, h * 0.10f, w * 0.32f, h * 0.04f, cx, h * 0.04f)
            close()
        }

        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.22f),
                    Color(0xFF0C1626),
                    accentColor.copy(alpha = 0.18f)
                )
            )
        )
        drawPath(
            path = bodyPath,
            color = accentColor,
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Side Mirrors
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(bodyLeft - w * 0.11f, h * 0.29f),
            size = Size(w * 0.11f, h * 0.045f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(bodyRight, h * 0.29f),
            size = Size(w * 0.11f, h * 0.045f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Front Windshield & Panoramic Sunroof
        drawRoundRect(
            color = accentColor.copy(alpha = 0.15f),
            topLeft = Offset(bodyLeft + bodyWidth * 0.14f, h * 0.26f),
            size = Size(bodyWidth * 0.72f, h * 0.48f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.65f),
            topLeft = Offset(bodyLeft + bodyWidth * 0.14f, h * 0.26f),
            size = Size(bodyWidth * 0.72f, h * 0.48f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.1.dp.toPx())
        )

        // Hood Aero Sculpting Lines
        drawLine(
            color = accentColor.copy(alpha = 0.5f),
            start = Offset(bodyLeft + bodyWidth * 0.22f, h * 0.09f),
            end = Offset(bodyLeft + bodyWidth * 0.26f, h * 0.24f),
            strokeWidth = 1.1.dp.toPx()
        )
        drawLine(
            color = accentColor.copy(alpha = 0.5f),
            start = Offset(bodyRight - bodyWidth * 0.22f, h * 0.09f),
            end = Offset(bodyRight - bodyWidth * 0.26f, h * 0.24f),
            strokeWidth = 1.1.dp.toPx()
        )

        // Signature Chery eQ7 Front DRL LED Strip & Rear Full-Width Tail Light Bar
        drawLine(
            color = Color.White,
            start = Offset(bodyLeft + bodyWidth * 0.16f, h * 0.075f),
            end = Offset(bodyRight - bodyWidth * 0.16f, h * 0.075f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (trunkOpen) CockpitWarningAmber else CockpitAlertRed,
            start = Offset(bodyLeft + bodyWidth * 0.15f, h * 0.915f),
            end = Offset(bodyRight - bodyWidth * 0.15f, h * 0.915f),
            strokeWidth = if (trunkOpen) 3.5.dp.toPx() else 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Charge Port Glow Indicator (Right Rear Fender)
        if (chargePortOpen) {
            drawCircle(
                color = CockpitEcoGreen,
                radius = 5.dp.toPx(),
                center = Offset(bodyRight + 2.dp.toPx(), h * 0.74f)
            )
        }

        // Door Lock Pulse Indicator
        if (!doorsLocked) {
            drawCircle(
                color = CockpitWarningAmber,
                radius = 4.dp.toPx(),
                center = Offset(cx, h * 0.50f)
            )
        }
    }
}
