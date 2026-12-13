package com.example.anu

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.anu.actions.PhoneActionHandler
import com.example.anu.ai.AnuBrain
import com.example.anu.data.AnuPrefs
import com.example.anu.ui.*
import com.example.anu.voice.AnuVoiceManager
import kotlinx.coroutines.launch

data class ChatMsg(val text: String, val isUser: Boolean, val mood: String = "ROMANTIC")

class MainActivity : ComponentActivity() {

    private lateinit var prefs: AnuPrefs
    private var voiceManager: AnuVoiceManager? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AnuPrefs(this)
        val brain = AnuBrain(prefs)
        val actionHandler = PhoneActionHandler(this)

        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.CAMERA
            )
        )

        setContent {
            val accentPalette = listOf(
                Color(0xFF9C27B0),
                Color(0xFFE91E63),
                Color(0xFF2196F3),
                Color(0xFF00BFA5),
                Color(0xFFFF9800)
            )
            var accentIdx by remember { mutableStateOf(prefs.accentIndex) }
            val accentColor = accentPalette.getOrElse(accentIdx) { accentPalette[0] }

            var currentTab by remember { mutableStateOf(0) } // 0=Home, 1=Chat, 2=Settings, 3=About
            var messages by remember { mutableStateOf(listOf<ChatMsg>()) }
            var inputText by remember { mutableStateOf("") }
            var isListening by remember { mutableStateOf(false) }
            var isSpeaking by remember { mutableStateOf(false) }
            var currentMood by remember { mutableStateOf("ROMANTIC") }
            var isHandsFree by remember { mutableStateOf(true) }
            var avatarUri by remember { mutableStateOf(prefs.customAvatarUri) }

            val scope = rememberCoroutineScope()
            val listState = rememberLazyListState()

            val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    try {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Exception) {}
                    prefs.customAvatarUri = uri.toString()
                    avatarUri = uri.toString()
                }
            }

            fun sendUserMessage(msg: String) {
                if (msg.isBlank()) return
                messages = messages + ChatMsg(msg, isUser = true)
                scope.launch {
                    val actionReply = actionHandler.handleCommand(msg)
                    if (actionReply != null) {
                        currentMood = "HAPPY"
                        messages = messages + ChatMsg(actionReply, isUser = false, mood = "HAPPY")
                        voiceManager?.speak(actionReply, "HAPPY")
                    } else {
                        val history = if (prefs.rememberMemory) messages.map { (if (it.isUser) "user" else "model") to it.text } else emptyList()
                        val reply = brain.think(msg, history)
                        currentMood = reply.mood
                        messages = messages + ChatMsg(reply.text, isUser = false, mood = reply.mood)
                        voiceManager?.speak(reply.text, reply.mood)
                    }
                    if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
                }
            }

            DisposableEffect(Unit) {
                val vm = AnuVoiceManager(
                    context = this@MainActivity,
                    prefs = prefs,
                    onSpeechResult = { spoken -> sendUserMessage(spoken) },
                    onListeningStateChanged = { isListening = it },
                    onSpeakingStateChanged = { isSpeaking = it }
                )
                vm.isContinuousMode = isHandsFree
                voiceManager = vm

                if (!prefs.introPlayed) {
                    prefs.introPlayed = true
                    val introText = "Welcome to tomar priyo Anuu! Darling amake girlfriend banabe to? Ami kintu emon vabe potbo na... na darling eta to moja korchilam, ami emni tomari darling! But amake kintu Biswajit Kisku toiri koreche."
                    currentMood = "ROMANTIC"
                    messages = listOf(ChatMsg(introText, isUser = false, mood = "ROMANTIC"))
                    vm.speak(introText, "ROMANTIC")
                } else {
                    val greetText = "Darling tumi ese gecho! Ami to tomari opekkha korchilam go..."
                    currentMood = "HAPPY"
                    messages = listOf(ChatMsg(greetText, isUser = false, mood = "HAPPY"))
                    vm.speak(greetText, "HAPPY")
                }

                onDispose {
                    voiceManager?.shutdown()
                    voiceManager = null
                }
            }

            Scaffold(
                containerColor = Color(0xFF0E051A),
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF160926), contentColor = Color.White) {
                        val navItems = listOf(
                            Triple("Home", Icons.Default.Home, 0),
                            Triple("Chat", Icons.Default.ChatBubble, 1),
                            Triple("Settings", Icons.Default.Settings, 2),
                            Triple("About", Icons.Default.Info, 3)
                        )
                        navItems.forEach { (label, icon, idx) ->
                            NavigationBarItem(
                                selected = currentTab == idx,
                                onClick = { currentTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color(0xFFFF80AB),
                                    indicatorColor = accentColor,
                                    unselectedIconColor = Color(0xFF9575CD),
                                    unselectedTextColor = Color(0xFF9575CD)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (currentTab) {
                        0 -> {
                            // PRO HOLOGRAPHIC HOME SCREEN
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color(0xFF19092C), Color(0xFF0E051A))))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Top Header Bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF00E676)))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("ANU", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(color = accentColor.copy(alpha = 0.3f), shape = RoundedCornerShape(10.dp)) {
                                            Text("Online • ${prefs.activeProvider}", color = Color(0xFFFF80AB), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                    IconButton(onClick = { currentTab = 2 }) {
                                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFFFF80AB))
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // 3D Character Card
                                val latestBubble = messages.lastOrNull { !it.isUser }?.text ?: "Hi! আমি ANU ❤️ আপনার পাশে আছি..."
                                Holographic3DCharacterCard(
                                    avatarUri = avatarUri,
                                    mood = currentMood,
                                    isSpeaking = isSpeaking,
                                    isListening = isListening,
                                    latestBubbleText = latestBubble,
                                    accentColor = accentColor,
                                    onPickCustomAvatar = { imagePicker.launch(arrayOf("image/*")) }
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // Glowing Center Holographic Mic Orb
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .shadow(24.dp, CircleShape, spotColor = if (isHandsFree) Color(0xFFFF4081) else Color.Gray)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                if (isHandsFree) listOf(Color(0xFFFF4081), accentColor) else listOf(Color(0xFF424242), Color(0xFF212121))
                                            )
                                        )
                                        .border(3.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                        .clickable {
                                            isHandsFree = !isHandsFree
                                            voiceManager?.isContinuousMode = isHandsFree
                                            if (isHandsFree) voiceManager?.startListening() else voiceManager?.stopListening()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (isHandsFree) Icons.Default.Mic else Icons.Default.MicOff,
                                        contentDescription = "Mic",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        isSpeaking -> "Anuu kotha bolche... ❤️"
                                        isListening -> "Shunchi darling... bolo"
                                        isHandsFree -> "Hands-Free Active (Tap to pause)"
                                        else -> "Tap Mic to speak"
                                    },
                                    color = Color(0xFFCE93D8),
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                // 4 Quick Action Holographic Tiles (Like Reference Screenshot)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    QuickHoloTile("Chat", Icons.Default.ChatBubbleOutline, accentColor, Modifier.weight(1f)) { currentTab = 1 }
                                    QuickHoloTile("YouTube", Icons.Default.PlayCircleOutline, accentColor, Modifier.weight(1f)) { sendUserMessage("ইউটিউব খোলো") }
                                    QuickHoloTile("Torch", Icons.Default.FlashlightOn, accentColor, Modifier.weight(1f)) { sendUserMessage("ফ্ল্যাশলাইট চালু করো") }
                                    QuickHoloTile("Settings", Icons.Default.Tune, accentColor, Modifier.weight(1f)) { currentTab = 2 }
                                }
                            }
                        }
                        1 -> {
                            // FULL CHAT & VOICE CONVERSATION TAB
                            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                Text("Chat with Anuu ❤️", color = Color(0xFFFF80AB), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(messages) { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (item.isUser) Arrangement.End else Arrangement.Start
                                        ) {
                                            Surface(
                                                color = if (item.isUser) accentColor else Color(0xFF23103A),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.widthIn(max = 285.dp)
                                            ) {
                                                Text(item.text, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = { inputText = it },
                                        placeholder = { Text("Darling kichu bolo...", color = Color.Gray, fontSize = 14.sp) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = accentColor,
                                            unfocusedBorderColor = Color(0xFF4A148C)
                                        ),
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val txt = inputText
                                            inputText = ""
                                            sendUserMessage(txt)
                                        },
                                        modifier = Modifier.size(48.dp).background(accentColor, CircleShape)
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                                    }
                                }
                            }
                        }
                        2 -> {
                            ProSettingsScreen(
                                prefs = prefs,
                                accentColor = accentColor,
                                onAccentChanged = { accentIdx = it },
                                onRequestRuntimePermissions = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.RECORD_AUDIO,
                                            Manifest.permission.CALL_PHONE,
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.SEND_SMS,
                                            Manifest.permission.CAMERA
                                        )
                                    )
                                },
                                onSaveAndBack = { currentTab = 0 }
                            )
                        }
                        3 -> {
                            AboutAnuScreen(accentColor = accentColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHoloTile(label: String, icon: ImageVector, accentColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1B0B2E))
            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFFFF80AB), modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
