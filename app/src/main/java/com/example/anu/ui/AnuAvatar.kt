package com.example.anu.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun AnuAnimatedAvatar(
    mood: String,
    isListening: Boolean,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "anu_anim")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isListening || isSpeaking) 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 350 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val mouthOpen by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = if (isSpeaking) 22f else 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(220, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mouth"
    )

    val auraColors = when (mood) {
        "ANGRY" -> listOf(Color(0xFFFF3B30), Color(0xFF7A0019))
        "SAD", "CRYING" -> listOf(Color(0xFF4A90E2), Color(0xFF1B2B4B))
        else -> listOf(Color(0xFFFF5E9C), Color(0xFF6B1D5C))
    }

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(195.dp)
                .scale(pulseScale)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColors[0].copy(alpha = 0.45f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Canvas(modifier = Modifier.size(160.dp).scale(pulseScale)) {
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.verticalGradient(auraColors),
                radius = w / 2f
            )

            drawCircle(
                color = Color(0xFFFF9EC4).copy(alpha = 0.45f),
                radius = w * 0.09f,
                center = Offset(w * 0.24f, h * 0.58f)
            )
            drawCircle(
                color = Color(0xFFFF9EC4).copy(alpha = 0.45f),
                radius = w * 0.09f,
                center = Offset(w * 0.76f, h * 0.58f)
            )

            val eyeY = h * 0.44f
            drawCircle(color = Color.White, radius = w * 0.075f, center = Offset(w * 0.34f, eyeY))
            drawCircle(color = Color.White, radius = w * 0.075f, center = Offset(w * 0.66f, eyeY))
            drawCircle(color = Color(0xFF1E1226), radius = w * 0.038f, center = Offset(w * 0.34f, eyeY))
            drawCircle(color = Color(0xFF1E1226), radius = w * 0.038f, center = Offset(w * 0.66f, eyeY))

            val browPath = Path()
            when (mood) {
                "ANGRY" -> {
                    browPath.moveTo(w * 0.24f, h * 0.31f)
                    browPath.lineTo(w * 0.42f, h * 0.36f)
                    browPath.moveTo(w * 0.76f, h * 0.31f)
                    browPath.lineTo(w * 0.58f, h * 0.36f)
                }
                "SAD", "CRYING" -> {
                    browPath.moveTo(w * 0.24f, h * 0.36f)
                    browPath.lineTo(w * 0.42f, h * 0.31f)
                    browPath.moveTo(w * 0.76f, h * 0.36f)
                    browPath.lineTo(w * 0.58f, h * 0.31f)
                }
                else -> {
                    browPath.moveTo(w * 0.25f, h * 0.33f)
                    browPath.quadraticBezierTo(w * 0.34f, h * 0.29f, w * 0.42f, h * 0.33f)
                    browPath.moveTo(w * 0.58f, h * 0.33f)
                    browPath.quadraticBezierTo(w * 0.66f, h * 0.29f, w * 0.75f, h * 0.33f)
                }
            }
            drawPath(browPath, Color.White, style = Stroke(width = 6f, cap = StrokeCap.Round))

            if (mood == "CRYING") {
                drawOval(
                    color = Color(0xFF80D8FF),
                    topLeft = Offset(w * 0.31f, h * 0.53f),
                    size = Size(14f, 26f)
                )
                drawOval(
                    color = Color(0xFF80D8FF),
                    topLeft = Offset(w * 0.63f, h * 0.53f),
                    size = Size(14f, 26f)
                )
            }

            if (isSpeaking) {
                drawOval(
                    color = Color.White,
                    topLeft = Offset(w * 0.43f, h * 0.63f),
                    size = Size(w * 0.14f, mouthOpen)
                )
            } else {
                val mouthPath = Path()
                if (mood == "HAPPY") {
                    mouthPath.moveTo(w * 0.38f, h * 0.64f)
                    mouthPath.quadraticBezierTo(w * 0.50f, h * 0.76f, w * 0.62f, h * 0.64f)
                } else {
                    mouthPath.moveTo(w * 0.40f, h * 0.70f)
                    mouthPath.quadraticBezierTo(w * 0.50f, h * 0.62f, w * 0.60f, h * 0.70f)
                }
                drawPath(mouthPath, Color.White, style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
        }
    }
}
