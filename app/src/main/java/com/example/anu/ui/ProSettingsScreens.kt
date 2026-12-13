package com.example.anu.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.anu.data.AnuPrefs
import com.example.anu.service.AnuAutomationService

@Composable
fun ProSettingsScreen(
    prefs: AnuPrefs,
    accentColor: Color,
    onAccentChanged: (Int) -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onSaveAndBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedProvider by remember { mutableStateOf(prefs.activeProvider) }
    var geminiKey by remember { mutableStateOf(prefs.geminiKey) }
    var grokKey by remember { mutableStateOf(prefs.grokKey) }
    var openaiKey by remember { mutableStateOf(prefs.openaiKey) }
    var claudeKey by remember { mutableStateOf(prefs.claudeKey) }
    var elevenKey by remember { mutableStateOf(prefs.elevenLabsKey) }
    var voiceSpeed by remember { mutableStateOf(prefs.voiceSpeed) }
    var voicePitch by remember { mutableStateOf(prefs.voicePitch) }
    var rememberMem by remember { mutableStateOf(prefs.rememberMemory) }
    val isAccessibilityEnabled = AnuAutomationService.instance != null

    val accentOptions = listOf(
        Color(0xFF9C27B0),
        Color(0xFFE91E63),
        Color(0xFF2196F3),
        Color(0xFF00BFA5),
        Color(0xFFFF9800)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E051A))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Settings", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Configure AI Brain, Voice & Device Automation", color = Color(0xFFB39DDB), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(14.dp))

        // 1. AI & Voice Settings Card
        GlassCard {
            SectionHeader(Icons.Default.AutoAwesome, "AI Model নির্বাচন করুন", accentColor)
            Spacer(modifier = Modifier.height(10.dp))
            listOf("GEMINI" to "Google Gemini", "GROK" to "Grok (xAI)", "OPENAI" to "OpenAI (ChatGPT)", "CLAUDE" to "Claude AI").forEach { (code, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedProvider == code) accentColor.copy(alpha = 0.3f) else Color(0xFF1A0B2E))
                        .clickable { selectedProvider = code }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    RadioButton(selected = selectedProvider == code, onClick = { selectedProvider = code }, colors = RadioButtonDefaults.colors(selectedColor = accentColor))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ProInput("Gemini API Key", geminiKey) { geminiKey = it }
            ProInput("Grok API Key", grokKey) { grokKey = it }
            ProInput("OpenAI (ChatGPT) API Key", openaiKey) { openaiKey = it }
            ProInput("Claude API Key", claudeKey) { claudeKey = it }
            ProInput("ElevenLabs API Key (Emotional Voice)", elevenKey) { elevenKey = it }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Voice Speed: ${String.format("%.1f", voiceSpeed)}x", color = Color.White, fontSize = 13.sp)
            Slider(value = voiceSpeed, onValueChange = { voiceSpeed = it }, valueRange = 0.7f..1.4f, colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor))

            Text("Voice Pitch: ${String.format("%.1f", voicePitch)}x", color = Color.White, fontSize = 13.sp)
            Slider(value = voicePitch, onValueChange = { voicePitch = it }, valueRange = 0.8f..1.4f, colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Permissions & Full Device Control Toggles
        GlassCard {
            SectionHeader(Icons.Default.Security, "Permissions & Device Control", accentColor)
            Spacer(modifier = Modifier.height(8.dp))

            PermissionToggleRow(
                title = "YouTube & Screen Automation",
                subtitle = if (isAccessibilityEnabled) "Active (YouTube search & play enabled)" else "Tap to enable Accessibility Service",
                checked = isAccessibilityEnabled,
                accentColor = accentColor,
                onToggle = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            )

            PermissionToggleRow(
                title = "Mic, Call & Contacts Permission",
                subtitle = "Allow voice commands, calling & SMS",
                checked = true,
                accentColor = accentColor,
                onToggle = { onRequestRuntimePermissions() }
            )

            PermissionToggleRow(
                title = "Floating Overlay Permission",
                subtitle = "Allow ANU to appear over other apps",
                checked = Settings.canDrawOverlays(context),
                accentColor = accentColor,
                onToggle = {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            )

            PermissionToggleRow(
                title = "Remember My Info (Memory)",
                subtitle = "আমার সম্পর্কে গুরুত্বপূর্ণ তথ্য মনে রাখুন",
                checked = rememberMem,
                accentColor = accentColor,
                onToggle = { rememberMem = !rememberMem }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Appearance Accent Colors
        GlassCard {
            SectionHeader(Icons.Default.Palette, "Appearance & Holographic Glow", accentColor)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                accentOptions.forEachIndexed { idx, color ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (prefs.accentIndex == idx) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable {
                                prefs.accentIndex = idx
                                onAccentChanged(idx)
                            }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                prefs.activeProvider = selectedProvider
                prefs.geminiKey = geminiKey
                prefs.grokKey = grokKey
                prefs.openaiKey = openaiKey
                prefs.claudeKey = claudeKey
                prefs.elevenLabsKey = elevenKey
                prefs.voiceSpeed = voiceSpeed
                prefs.voicePitch = voicePitch
                prefs.rememberMemory = rememberMem
                onSaveAndBack()
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Changes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun AboutAnuScreen(accentColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E051A))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accentColor, Color(0xFFFF4081)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(54.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("ANU ❤️", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Your Personal 3D AI Companion", color = Color(0xFFCE93D8), fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Surface(color = accentColor.copy(alpha = 0.25f), shape = RoundedCornerShape(20.dp)) {
            Text("Version 3.0.0 Pro", color = Color(0xFFFF80AB), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            "“সবসময় আপনার পাশে, স্মার্টভাবে, ভালোবাসায়...” ❤️",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text("Created & Engineered by", color = Color(0xFFB39DDB), fontSize = 12.sp)
        Text("Biswajit Kisku", color = Color(0xFFFF4081), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Powered by Gemini • Grok • OpenAI • Claude • ElevenLabs", color = Color(0xFF9575CD), fontSize = 11.sp)
    }
}

@Composable
private fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF190B2B))
            .border(1.dp, Color(0xFF4A148C), RoundedCornerShape(20.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PermissionToggleRow(title: String, subtitle: String, checked: Boolean, accentColor: Color, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color(0xFFB39DDB), fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accentColor)
        )
    }
}

@Composable
private fun ProInput(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = Color(0xFFCE93D8), fontSize = 12.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFFFF4081),
            unfocusedBorderColor = Color(0xFF4A148C)
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}
