package com.example.anu

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.speech.*
import android.speech.tts.*
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.example.anu.data.AnuPrefs
import com.example.anu.service.*
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.*
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.*
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.*
private val Obsidian = Color(0xFF050811)
private val Cyan = Color(0xFF00E5FF)
private val Violet = Color(0xFF7C4DFF)
private val Magenta = Color(0xFFFF2A85)
private val Ink = Color(0xFFEAF2FF)
private val Muted = Color(0xFF8A97B5)
private const val GEMINI_MODEL = "gemini-3.5-flash-lite"
private const val DEFAULT_VOICE = "EXAVITQu4vr4xnSDxMaL"
private const val PERSONA = "You are ANU, a warm, concise female AI assistant. Reply in the user language (Bengali, Hindi or English). Plain text only."
private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
private val jsonType = "application/json".toMediaType()
data class Msg(val user: Boolean, val text: String, val prompt: String = text, val ok: Boolean = true)

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bar = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Violet, background = Obsidian)) {
                AnuApp(this, resumeTick)
            }
        }
    }
    override fun onResume() { super.onResume(); resumeTick++ }
}
class AnuVoice(private val context: Context, private val prefs: AnuPrefs) {
    var speaking by mutableStateOf(false); private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null; private var player: MediaPlayer? = null; private var ttsReady = false
    private val tts = TextToSpeech(context.applicationContext) { ttsReady = it == TextToSpeech.SUCCESS }
    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { scope.launch { speaking = true } }
            override fun onDone(id: String?) { scope.launch { speaking = false } }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { scope.launch { speaking = false } }
        })
    }
    private val pitch get() = prefs.voicePitch.coerceIn(0.5f, 2f)
    private val speed get() = prefs.voiceSpeed.coerceIn(0.5f, 2f)
    fun speak(text: String) {
        stop()
        val clean = text.replace(Regex("[*_#`]"), "").take(2500)
        val key = prefs.elevenLabsKey.trim()
        if (key.isEmpty()) return speakLocal(clean)
        job = scope.launch {
            try { play(withContext(Dispatchers.IO) { fetch(clean, key) }) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { Toast.makeText(context, "ElevenLabs: ${e.message}", Toast.LENGTH_SHORT).show(); speakLocal(clean) }
        }
    }
    private fun fetch(text: String, key: String): File {
        val voice = prefs.elevenVoiceId.trim().ifEmpty { DEFAULT_VOICE }
        val model = if (text.any { it in '\u0980'..'\u09FF' }) "eleven_multilingual_v2" else "eleven_multilingual_v2"
        val body = JSONObject().put("text", text).put("model_id", model).toString()
        val req = Request.Builder().url("https://api.elevenlabs.io/v1/text-to-speech/$voice")
            .header("xi-api-key", key).header("Accept", "audio/mpeg").post(body.toRequestBody(jsonType)).build()
        return http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code}")
            val bytes = res.body?.bytes() ?: error("empty")
            File.createTempFile("anu", ".mp3", context.cacheDir).apply { writeBytes(bytes) }
        }
    }
    private fun play(file: File) {
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath); setOnCompletionListener { speaking = false; file.delete() }; prepare(); start()
            runCatching { playbackParams = PlaybackParams().setSpeed(speed).setPitch(pitch) }
        }; speaking = true
    }
    private fun speakLocal(text: String) {
        if (!ttsReady) return
        tts.language = Locale("bn", "IN"); tts.setPitch(pitch); tts.setSpeechRate(speed)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "anu")
    }
    fun stop() { job?.cancel(); player?.release(); player = null; tts.stop(); speaking = false }
    fun release() { stop(); tts.shutdown(); scope.cancel() }
}
private suspend fun gemini(key: String, history: List<Msg>): String = withContext(Dispatchers.IO) {
    fun parts(t: String) = JSONArray().put(JSONObject().put("text", t))
    val contents = JSONArray().apply { history.forEach { put(JSONObject().put("role", if (it.user) "user" else "model").put("parts", parts(it.prompt))) } }
    val body = JSONObject().put("system_instruction", JSONObject().put("parts", parts(PERSONA))).put("contents", contents)
    val req = Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent")
        .header("x-goog-api-key", key).post(body.toString().toRequestBody(jsonType)).build()
    http.newCall(req).execute().use { res ->
        val json = JSONObject(res.body?.string().orEmpty())
        if (!res.isSuccessful) error(json.optJSONObject("error")?.optString("message") ?: "HTTP ${res.code}")
        val out = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
        (0 until out.length()).map { out.getJSONObject(it) }.filterNot { it.optBoolean("thought") }.joinToString("") { it.optString("text") }.trim().ifEmpty { error("Empty") }
    }
}

class AnuController(private val context: Context, val prefs: AnuPrefs, private val scope: CoroutineScope) {
    val voice = AnuVoice(context, prefs); val chat = mutableStateListOf<Msg>()
    var thinking by mutableStateOf(false); var listening by mutableStateOf(false); var level by mutableFloatStateOf(0f)
    private var recognizer: SpeechRecognizer? = null
    fun note(t: String) { chat.add(Msg(false, t, ok = false)) }
    fun ask(input: String, shown: String = input) {
        val q = input.trim(); if (q.isEmpty() || thinking) return
        val key = prefs.geminiKey.trim(); if (key.isEmpty()) return note("Add Gemini key in Setup first.")
        chat.add(Msg(true, shown.trim(), q)); thinking = true
        scope.launch {
            try { val r = gemini(key, chat.filter { it.ok }.takeLast(12).dropWhile { !it.user }); chat.add(Msg(false, r)); voice.speak(r) }
            catch (e: CancellationException) { throw e } catch (e: Exception) { note("Gemini error: ${e.message}") } finally { thinking = false }
        }
    }
    fun toggleListening() {
        if (listening) { recognizer?.stopListening(); return }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return note("Speech unavailable")
        voice.stop(); val sr = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { recognizer = it }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(r: Float) { level = (r / 10f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; level = 0f }
            override fun onError(e: Int) { listening = false; level = 0f; note("Tap orb again (code $e)") }
            override fun onResults(res: Bundle?) { listening = false; ask(res?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()) }
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        sr.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN"))
        listening = true
    }
    fun release() { recognizer?.destroy(); voice.release() }
}
private fun Context.granted(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
private fun Context.open(i: Intent, fb: Intent? = null) { runCatching { startActivity(i) }.recoverCatching { startActivity(fb!!) }.onFailure { Toast.makeText(this, "Unavailable", Toast.LENGTH_SHORT).show() } }
private fun Context.overlayIntent() = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
private fun Modifier.glass(r: Dp = 22.dp) = this.clip(RoundedCornerShape(r)).background(Brush.linearGradient(listOf(Color.White.copy(0.09f), Color.White.copy(0.03f)))).border(1.dp, Brush.linearGradient(listOf(Cyan.copy(0.5f), Violet.copy(0.15f), Magenta.copy(0.4f))), RoundedCornerShape(r))

@Composable
fun AnuApp(activity: MainActivity, resumeTick: Int) {
    val scope = rememberCoroutineScope()
    val anu = remember { AnuController(activity, AnuPrefs(activity), scope) }
    DisposableEffect(Unit) { onDispose { anu.release() } }
    val ui = remember { activity.getSharedPreferences("anu_ui", Context.MODE_PRIVATE) }
    var setup by remember { mutableStateOf(!ui.getBoolean("onboarded", false) || anu.prefs.geminiKey.isBlank()) }
    Box(Modifier.fillMaxSize().background(Obsidian).background(Brush.radialGradient(listOf(Violet.copy(0.18f), Color.Transparent), radius = 1100f)).systemBarsPadding().imePadding()) {
        if (setup) SetupScreen(activity, anu, resumeTick) { ui.edit().putBoolean("onboarded", true).apply(); setup = false }
        else HudScreen(activity, anu) { setup = true }
    }
}

@Composable private fun Header(t: String, s: String, a: String, onA: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(t, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Light, letterSpacing = 3.sp); Text(s, color = Cyan, fontSize = 13.sp) }
        Pill(a, Violet, onA)
    }
}
@Composable private fun Pill(l: String, tint: Color, onClick: () -> Unit) {
    Text(l, color = Ink, fontSize = 13.sp, modifier = Modifier.glass(50.dp).background(tint.copy(0.16f)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp))
}
@Composable private fun GlassCard(t: String, d: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(t, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text(d, color = Muted, fontSize = 13.sp); content()
    }
}
@Composable private fun Field(v: String, l: String, sec: Boolean, onC: (String) -> Unit) {
    OutlinedTextField(value = v, onValueChange = onC, label = { Text(l) }, singleLine = true, visualTransformation = if (sec) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
}

@Composable
private fun SetupScreen(context: Context, anu: AnuController, resumeTick: Int, onDone: () -> Unit) {
    var geminiKey by remember { mutableStateOf(anu.prefs.geminiKey) }
    var elevenKey by remember { mutableStateOf(anu.prefs.elevenLabsKey) }
    var voiceId by remember { mutableStateOf(anu.prefs.elevenVoiceId) }
    var refresh by remember { mutableIntStateOf(0) }
    val runtime = remember { buildList { add(Manifest.permission.RECORD_AUDIO); add(Manifest.permission.READ_PHONE_STATE); add(Manifest.permission.READ_CONTACTS); add(Manifest.permission.RECEIVE_SMS); add(Manifest.permission.CALL_PHONE); if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS) }.toTypedArray() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val status = remember(resumeTick, refresh) { Triple(Settings.canDrawOverlays(context), AnuAccessibilityService.instance != null, runtime.count { context.granted(it) }) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header("ANU AI", "Setup and permissions", "Open HUD", onDone)
        GlassCard("Floating Siri orb", if (status.first) "Allowed" else "Lets ANU float over apps") { Pill("Allow overlay", Cyan) { context.open(context.overlayIntent()) } }
        GlassCard("Screen vision", if (status.second) "Running" else "Lets ANU read screen text") { Pill("Open accessibility", Violet) { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        GlassCard("Default assistant", "Choose ANU as digital assistant") { Pill("Choose assistant", Magenta) { context.open(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS), Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) } }
        GlassCard("Phone permissions", "${status.third} of ${runtime.size} granted") { Pill("Grant permissions", Cyan) { ask.launch(runtime) } }
        GlassCard("Gemini AI brain", "Google AI Studio key") {
            Field(geminiKey, "Gemini API key", true) { geminiKey = it }
            Pill("Save Gemini Key", Cyan) { anu.prefs.geminiKey = geminiKey.trim(); Toast.makeText(context, "Gemini key saved", Toast.LENGTH_SHORT).show() }
        }
        GlassCard("ElevenLabs neural voice", "Natural female voice") {
            Field(elevenKey, "ElevenLabs API key", true) { elevenKey = it }
            Field(voiceId, "Voice ID", true) { voiceId = it }
            Pill("Save & Test Voice", Magenta) {
                anu.prefs.elevenLabsKey = elevenKey.trim(); anu.prefs.elevenVoiceId = voiceId.trim()
                anu.voice.speak("নমস্কার, আমি অনু। আমি আপনাকে কীভাবে সাহায্য করতে পারি?")
            }
        }
    }
}

@Composable
private fun HudScreen(activity: MainActivity, anu: AnuController, onSetup: () -> Unit) {
    val scope = rememberCoroutineScope(); val list = rememberLazyListState(); var input by remember { mutableStateOf("") }
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) anu.toggleListening() else anu.note("Mic permission needed") }
    LaunchedEffect(anu.chat.size) { if (anu.chat.isNotEmpty()) list.animateScrollToItem(anu.chat.lastIndex) }

    fun readScreen() {
        val service = AnuAccessibilityService.instance ?: return anu.note("Enable Screen Vision in Setup first.")
        val q = input.ifBlank { "Summarize what is on my screen." }; input = ""
        scope.launch {
            activity.moveTaskToBack(true); delay(1500)
            val screen = service.captureScreenText().orEmpty()
            activity.startActivity(Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NEW_TASK))
            if (screen.isBlank()) anu.note("No readable text found.") else anu.ask("$q\n\nScreen text:\n${screen.take(8000)}", q)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val state = when { anu.listening -> "Listening…"; anu.thinking -> "Thinking…"; anu.voice.speaking -> "Speaking…"; else -> "Tap the orb and talk" }
        Header("ANU AI", state, "Setup", onSetup)
        SiriOrb(active = anu.listening || anu.voice.speaking, busy = anu.thinking, level = anu.level,
            modifier = Modifier.size(if (typing) 110.dp else if (anu.chat.isEmpty()) 260.dp else 175.dp).clip(CircleShape).clickable {
                when { anu.voice.speaking -> anu.voice.stop(); activity.granted(Manifest.permission.RECORD_AUDIO) -> anu.toggleListening(); else -> mic.launch(Manifest.permission.RECORD_AUDIO) }
            }
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔮 Floating Siri Orb", Violet) {
                if (!Settings.canDrawOverlays(activity)) activity.open(activity.overlayIntent())
                else runCatching { activity.startService(Intent(activity, AnuFloatingOrbService::class.java)) }.onFailure { anu.note("Orb error: ${it.message}") }
            }
            Pill("👁 Screen Vision", Cyan) { readScreen() }
            Pill("▶ YouTube", Magenta) { activity.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(anu.chat) { msg ->
                Box(Modifier.fillMaxWidth(), contentAlignment = if (msg.user) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(msg.text, color = if (msg.ok) Ink else Muted, fontSize = 15.sp, modifier = Modifier.widthIn(max = 310.dp).glass(18.dp).background((if (msg.user) Violet else Cyan).copy(0.1f)).padding(14.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).glass(30.dp).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(value = input, onValueChange = { input = it }, maxLines = 3, placeholder = { Text("Ask ANU anything", color = Muted) }, modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, focusedTextColor = Ink, unfocusedTextColor = Ink))
            Pill("Send", Cyan) { if (input.isNotBlank() && !anu.thinking) { anu.ask(input); input = "" } }
        }
    }
}

@Composable
private fun SiriOrb(active: Boolean, busy: Boolean, level: Float, modifier: Modifier) {
    val motion = rememberInfiniteTransition(label = "orb")
    val turn by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "t")
    val phase by motion.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "p")
    val energy by animateFloatAsState(if (active) 0.6f + level * 0.4f else if (busy) 0.45f else 0.15f, label = "e")
    Canvas(modifier) {
        val r = size.minDimension / 2f; val pulse = 1f + 0.04f * sin(phase)
        drawCircle(Brush.radialGradient(listOf(Violet.copy(0.35f + 0.3f * energy), Magenta.copy(0.12f), Color.Transparent), center, r), radius = r * pulse)
        if (active) repeat(3) { i -> val t = (phase / (2 * PI).toFloat() + i / 3f) % 1f; drawCircle(Cyan.copy((1f - t) * 0.6f), r * (0.55f + 0.44f * t), style = Stroke(2.dp.toPx())) }
        listOf(Triple(3, 1f, listOf(Cyan, Violet, Cyan)), Triple(4, -1.6f, listOf(Magenta, Violet, Magenta)), Triple(5, 2f, listOf(Violet, Cyan, Magenta, Violet))).forEach { (waves, spin, colors) ->
            val path = Path()
            for (i in 0..120) {
                val a = i / 120f * (2 * PI).toFloat(); val rad = r * 0.55f * pulse * (1f + 0.18f * energy * sin(waves * a + phase))
                val x = center.x + rad * cos(a); val y = center.y + rad * sin(a)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close(); rotate(turn * spin) { drawPath(path, Brush.sweepGradient(colors, center), alpha = 0.16f); drawPath(path, Brush.sweepGradient(colors, center), style = Stroke(3.dp.toPx())) }
        }
        drawCircle(Brush.radialGradient(listOf(Color.White, Cyan.copy(0.7f), Color.Transparent), center, r * 0.3f), radius = r * 0.3f * (pulse + 0.25f * energy))
    }
}
