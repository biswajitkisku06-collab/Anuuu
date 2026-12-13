package com.example.anu

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.anu.actions.PhoneActionHandler
import com.example.anu.ui.AnuAnimatedAvatar
import com.example.anu.ui.SetupScreen
import com.example.anu.voice.AnuVoiceManager

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AnuApp()
        }
    }
}

@Composable
fun AnuApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("anu_prefs", Context.MODE_PRIVATE) }
    var isSetupDone by remember { mutableStateOf(prefs.getBoolean("setup_done", false)) }

    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var currentMood by remember { mutableStateOf("HAPPY") }
    var inputText by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf(
            ChatMessage("হ্যালো বুবু! কেমন আছো সোনা? খেয়েছ তো?", isUser = false)
        )
    }

    val actionHandler = remember { PhoneActionHandler(context) }
    lateinit var voiceManager: AnuVoiceManager

    fun processUserMessage(userText: String) {
        messages.add(ChatMessage(userText, isUser = true))
        val lower = userText.lowercase()

        when {
            lower.startsWith("call ") || lower.contains("কল কর") -> {
                val target = userText.replace("call", "", true)
                    .replace("কল করো", "")
                    .replace("কল কর", "")
                    .replace("কে", "")
                    .trim()
                val reply = actionHandler.makeCall(target)
                currentMood = "HAPPY"
                messages.add(ChatMessage(reply, isUser = false))
                voiceManager.speak(reply)
            }

            lower.startsWith("open ") || lower.contains("খোলো") || lower.contains("ওপেন কর") -> {
                val appName = userText.replace("open", "", true)
                    .replace("খোলো", "")
                    .replace("ওপেন করো", "")
                    .replace("ওপেন কর", "")
                    .trim()
                val reply = actionHandler.openApp(appName)
                currentMood = "HAPPY"
                messages.add(ChatMessage(reply, isUser = false))
                voiceManager.speak(reply)
            }

            lower.startsWith("sms ") -> {
                val parts = userText.removePrefix("sms ").removePrefix("SMS ").split(":", limit = 2)
                if (parts.size == 2) {
                    val reply = actionHandler.sendSms(parts[0].trim(), parts[1].trim())
                    currentMood = "HAPPY"
                    messages.add(ChatMessage(reply, isUser = false))
                    voiceManager.speak(reply)
                } else {
                    val hint = "বুবু, এভাবে লেখো: sms নাম: মেসেজ"
                    messages.add(ChatMessage(hint, isUser = false))
                    voiceManager.speak(hint)
                }
            }

            lower.contains("রাগ") || lower.contains("বকা") -> {
                currentMood = "CRYING"
                val reply = "আমার কুচুপুচু রাগ করেছে? সরি বুবু, আর এমন হবে না। আগে লক্ষ্মী ছেলের মতো খেয়ে নাও তো!"
                messages.add(ChatMessage(reply, isUser = false))
                voiceManager.speak(reply)
            }

            else -> {
                currentMood = "HAPPY"
                val reply = "শুনছি darling! এখন আমাকে কল করতে, SMS পাঠাতে বা যেকোনো অ্যাপ খুলতে বলো সোনা।"
                messages.add(ChatMessage(reply, isUser = false))
                voiceManager.speak(reply)
            }
        }
    }

    voiceManager = remember {
        AnuVoiceManager(
            context = context,
            onSpeechResult = { spokenText -> processUserMessage(spokenText) },
            onListeningStateChanged = { listening -> isListening = listening },
            onSpeakingStateChanged = { speaking -> isSpeaking = speaking }
        )
    }

    DisposableEffect(Unit) {
        onDispose { voiceManager.destroy() }
    }

    if (!isSetupDone) {
        SetupScreen(
            onSpeakPrompt = { prompt -> voiceManager.speak(prompt) },
            onSetupComplete = {
                prefs.edit().putBoolean("setup_done", true).apply()
                isSetupDone = true
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF180E24), Color(0xFF281433), Color(0xFF100A17))
                    )
                )
                .padding(16.dp)
        ) {
            Text(
                text = "ANU • v1",
                color = Color(0xFFFF6BA8),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnuAnimatedAvatar(
                    mood = currentMood,
                    isListening = isListening,
                    isSpeaking = isSpeaking
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) Color(0xFFFF4D8D) else Color(0xFF2D1E3E),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = msg.text,
                                color = Color.White,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("বুবু কিছু বলো...", color = Color.Gray) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF4D8D),
                        unfocusedBorderColor = Color(0xFF4A3563)
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val text = inputText
                            inputText = ""
                            processUserMessage(text)
                        }
                    },
                    modifier = Modifier.size(48.dp).background(Color(0xFF3B2652), CircleShape)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }

                IconButton(
                    onClick = { voiceManager.startListening() },
                    modifier = Modifier.size(52.dp).background(
                        if (isListening) Color.Red else Color(0xFFFF4D8D),
                        CircleShape
                    )
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Speak", tint = Color.White)
                }
            }
        }
    }
}
