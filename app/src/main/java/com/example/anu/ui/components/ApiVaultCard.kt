package com.example.anu.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.anu.data.AnuPrefs

@Composable
fun ApiVaultCard(
    prefs: AnuPrefs,
    onVoiceConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    var brainInput by remember { mutableStateOf(prefs.geminiKey) }
    var brainHidden by remember { mutableStateOf(prefs.geminiKey.isNotEmpty()) }

    var elevenInput by remember { mutableStateOf(prefs.elevenLabsKey) }
    var elevenHidden by remember { mutableStateOf(prefs.elevenLabsKey.isNotEmpty()) }

    var voiceIdInput by remember { mutableStateOf(prefs.elevenVoiceId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0E1525), RoundedCornerShape(18.dp))
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "🔐 ANU v4 Pro — Encrypted API Vault",
            color = Color(0xFF00E5FF),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        OutlinedTextField(
            value = brainInput,
            onValueChange = {
                brainInput = it
                brainHidden = false
            },
            label = { Text("Brain AI Key (Gemini / OpenAI / Grok / Claude)") },
            visualTransformation = if (brainHidden) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                when (prefs.activeProvider) {
                    "OPENAI" -> prefs.openaiKey = brainInput
                    "GROK" -> prefs.grokKey = brainInput
                    "CLAUDE" -> prefs.claudeKey = brainInput
                    else -> prefs.geminiKey = brainInput
                }
                brainHidden = true
                onVoiceConfirm("Ho gaya! Key sahi hai, ok main hide karta hoon.")
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B8D4)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save & Hide Brain AI Key", color = Color.Black, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        OutlinedTextField(
            value = elevenInput,
            onValueChange = {
                elevenInput = it
                elevenHidden = false
            },
            label = { Text("ElevenLabs Voice API Key") },
            visualTransformation = if (elevenHidden) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = voiceIdInput,
            onValueChange = { voiceIdInput = it },
            label = { Text("Indian Female Voice ID (Monika Sogam)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                prefs.elevenLabsKey = elevenInput
                prefs.elevenVoiceId = voiceIdInput
                elevenHidden = true
                onVoiceConfirm("Ho gaya! Key sahi hai, ok main hide karta hoon.")
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save & Hide ElevenLabs Key", color = Color.White, fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Siri Orb Overlay", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Screen Vision", fontSize = 11.sp)
            }
        }

        OutlinedButton(
            onClick = {
                context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Set ANU as Default Assistant (Replace Gemini)", fontSize = 12.sp)
        }
    }
}
