package com.example.anu.ui

import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter

@Composable
fun Holographic3DCharacterCard(
    avatarUri: String,
    mood: String,
    isSpeaking: Boolean,
    isListening: Boolean,
    latestBubbleText: String,
    accentColor: Color,
    onPickCustomAvatar: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "holo")
    val floatOffset by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val mouthOpen by infinite.animateFloat(
        initialValue = 4f,
        targetValue = if (isSpeaking) 26f else 4f,
        animationSpec = infiniteRepeatable(tween(170), RepeatMode.Reverse),
        label = "mouth"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(275.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.45f), Color(0xFF1B0B2E), Color(0xFF0E051A))
                )
            )
            .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFF4081), Color(0xFF7C4DFF))), RoundedCornerShape(28.dp))
            .padding(14.dp)
    ) {
        // Floating 3D Character or Custom 3D Girl Photo
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(y = floatOffset.dp)
                .size(185.dp)
                .shadow(24.dp, CircleShape, spotColor = accentColor)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF4A148C), Color(0xFF1A0033))))
                .border(2.dp, Brush.sweepGradient(listOf(Color(0xFFFF4081), Color(0xFF00E5FF), Color(0xFFFF4081))), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarUri.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(Uri.parse(avatarUri)),
                    contentDescription = "3D Anu Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // High-Depth Shaded 3D Holographic Character Render
                Canvas(modifier = Modifier.size(170.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    // Holographic outer aura
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFF4081).copy(alpha = 0.5f), Color.Transparent)),
                        radius = 155f,
                        center = c
                    )
                    // 3D Shaded Face Sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFB2D0), Color(0xFFEC407A), Color(0xFF6A1B9A)),
                            center = Offset(c.x - 30f, c.y - 35f),
                            radius = 150f
                        ),
                        radius = 115f,
                        center = c
                    )
                    // Glossy 3D Highlight
                    drawOval(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(c.x - 65f, c.y - 85f),
                        size = Size(55f, 28f)
                    )
                    // Expressive 3D Eyes
                    drawCircle(Color.White, radius = 17f, center = Offset(c.x - 38f, c.y - 16f))
                    drawCircle(Color.White, radius = 17f, center = Offset(c.x + 38f, c.y - 16f))
                    drawCircle(Color(0xFF1A002B), radius = 9f, center = Offset(c.x - 38f, c.y - 16f))
                    drawCircle(Color(0xFF1A002B), radius = 9f, center = Offset(c.x + 38f, c.y - 16f))
                    drawCircle(Color.White, radius = 3.5f, center = Offset(c.x - 41f, c.y - 20f))
                    drawCircle(Color.White, radius = 3.5f, center = Offset(c.x + 35f, c.y - 20f))

                    // Animated Lip Sync Mouth
                    if (isSpeaking) {
                        drawOval(Color.White, topLeft = Offset(c.x - 18f, c.y + 24f), size = Size(36f, mouthOpen))
                    } else {
                        val p = Path().apply {
                            if (mood == "SAD" || mood == "ANGRY") {
                                moveTo(c.x - 24f, c.y + 40f)
                                quadraticBezierTo(c.x, c.y + 24f, c.x + 24f, c.y + 40f)
                            } else {
                                moveTo(c.x - 26f, c.y + 26f)
                                quadraticBezierTo(c.x, c.y + 50f, c.x + 26f, c.y + 26f)
                            }
                        }
                        drawPath(p, Color.White, style = Stroke(width = 6f, cap = StrokeCap.Round))
                    }
                }
            }
        }

        // Floating Holographic Speech Bubble on Right
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(155.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF2E144D).copy(alpha = 0.88f))
                .border(1.dp, Color(0xFFFF80AB).copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFFF4081), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(mood, color = Color(0xFFFF80AB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = latestBubbleText,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 5,
                lineHeight = 16.sp
            )
        }

        // Button to Upload/Change 3D Character Photo from Gallery
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor)
                .clickable { onPickCustomAvatar() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "3D Avatar", tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("3D Avatar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
