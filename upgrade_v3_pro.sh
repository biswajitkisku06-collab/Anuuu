#!/bin/bash
set -e

mkdir -p app/src/main/java/com/example/anu/ai
mkdir -p app/src/main/java/com/example/anu/data
mkdir -p app/src/main/java/com/example/anu/ui
mkdir -p app/src/main/java/com/example/anu/voice
mkdir -p app/src/main/java/com/example/anu/actions
mkdir -p app/src/main/java/com/example/anu/service
mkdir -p app/src/main/res/xml

# 1. Update build.gradle.kts to include Coil for Gallery Image loading & Material Icons Extended
cat << 'INNER' > app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.anu"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.anu"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "3.0-Pro"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.5.0")
}
INNER

# 2. Accessibility Service Config for Autonomous Screen Control
cat << 'INNER' > app/src/main/res/xml/accessibility_service_config.xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeAllMask"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault|flagRetrieveInteractiveWindows|flagReportViewIds"
    android:canPerformGestures="true"
    android:canRetrieveWindowContent="true"
    android:description="@string/app_name"
    android:notificationTimeout="100" />
INNER

# 3. AndroidManifest.xml with Accessibility, Overlay, Camera/Flashlight, Call, Contacts, Mic
cat << 'INNER' > app/src/main/AndroidManifest.xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.CALL_PHONE" />
    <uses-permission android:name="android.permission.READ_CONTACTS" />
    <uses-permission android:name="android.permission.SEND_SMS" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />

    <application
        android:allowBackup="true"
        android:label="ANU AI"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.Material.NoActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".service.AnuAutomationService"
            android:exported="true"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>
    </application>
</manifest>
INNER

# 4. Data Storage (API Keys, Voice Speed/Pitch, Theme Accent, Custom 3D Avatar URI)
cat << 'INNER' > app/src/main/java/com/example/anu/data/AnuPrefs.kt
package com.example.anu.data

import android.content.Context

class AnuPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("anu_v3_pro_prefs", Context.MODE_PRIVATE)

    var activeProvider: String
        get() = prefs.getString("active_provider", "GEMINI") ?: "GEMINI"
        set(value) = prefs.edit().putString("active_provider", value).apply()

    var geminiKey: String
        get() = prefs.getString("gemini_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_key", value.trim()).apply()

    var openaiKey: String
        get() = prefs.getString("openai_key", "") ?: ""
        set(value) = prefs.edit().putString("openai_key", value.trim()).apply()

    var grokKey: String
        get() = prefs.getString("grok_key", "") ?: ""
        set(value) = prefs.edit().putString("grok_key", value.trim()).apply()

    var claudeKey: String
        get() = prefs.getString("claude_key", "") ?: ""
        set(value) = prefs.edit().putString("claude_key", value.trim()).apply()

    var elevenLabsKey: String
        get() = prefs.getString("eleven_key", "") ?: ""
        set(value) = prefs.edit().putString("eleven_key", value.trim()).apply()

    var elevenVoiceId: String
        get() = prefs.getString("eleven_voice_id", "EXAVITQu4vr4xnSDxMaL") ?: "EXAVITQu4vr4xnSDxMaL"
        set(value) = prefs.edit().putString("eleven_voice_id", value.trim()).apply()

    var voicePitch: Float
        get() = prefs.getFloat("voice_pitch", 1.15f)
        set(value) = prefs.edit().putFloat("voice_pitch", value).apply()

    var voiceSpeed: Float
        get() = prefs.getFloat("voice_speed", 0.98f)
        set(value) = prefs.edit().putFloat("voice_speed", value).apply()

    var accentIndex: Int
        get() = prefs.getInt("accent_index", 0)
        set(value) = prefs.edit().putInt("accent_index", value).apply()

    var customAvatarUri: String
        get() = prefs.getString("custom_avatar_uri", "") ?: ""
        set(value) = prefs.edit().putString("custom_avatar_uri", value).apply()

    var rememberMemory: Boolean
        get() = prefs.getBoolean("remember_memory", true)
        set(value) = prefs.edit().putBoolean("remember_memory", value).apply()

    var introPlayed: Boolean
        get() = prefs.getBoolean("intro_played", false)
        set(value) = prefs.edit().putBoolean("intro_played", value).apply()
}
INNER

# 5. Autonomous Accessibility Service (Clicks Search, Types Query, Plays Video, Blocks Payment Apps)
cat << 'INNER' > app/src/main/java/com/example/anu/service/AnuAutomationService.kt
package com.example.anu.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AnuAutomationService : AccessibilityService() {

    companion object {
        var instance: AnuAutomationService? = null
        var pendingSearchQuery: String? = null
        var pendingTargetApp: String? = null
        var stepStage: Int = 0

        private val blockedPaymentPackages = listOf(
            "com.phonepe.app",
            "com.google.android.apps.nbu.paisa.user",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "com.sbi",
            "com.icicibank",
            "com.axis.mobile",
            "com.hdfc"
        )

        fun executeYouTubeOrAppSearch(targetPkg: String, query: String) {
            if (blockedPaymentPackages.any { targetPkg.contains(it, ignoreCase = true) }) return
            pendingTargetApp = targetPkg
            pendingSearchQuery = query
            stepStage = 1
        }
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (blockedPaymentPackages.any { pkg.contains(it, ignoreCase = true) }) {
            pendingSearchQuery = null
            stepStage = 0
            return
        }

        val query = pendingSearchQuery ?: return
        if (pendingTargetApp != null && !pkg.contains(pendingTargetApp!!, ignoreCase = true)) return

        val root = rootInActiveWindow ?: return

        if (stepStage == 1) {
            // Find Search icon/button and click it
            val searchNodes = findNodesByTextOrDesc(root, listOf("Search", "সার্চ", "খোঁজ"))
            val clickableSearch = searchNodes.firstOrNull { it.isClickable } ?: searchNodes.firstOrNull()?.parent
            if (clickableSearch != null && clickableSearch.isClickable) {
                clickableSearch.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                stepStage = 2
            } else {
                // Maybe EditText is already visible
                val editNode = findEditText(root)
                if (editNode != null) {
                    typeAndSubmit(editNode, query)
                }
            }
        } else if (stepStage == 2) {
            val editNode = findEditText(root)
            if (editNode != null) {
                typeAndSubmit(editNode, query)
            }
        } else if (stepStage == 3) {
            // Click the first video/result item after search loads
            handler.postDelayed({
                val currentRoot = rootInActiveWindow ?: return@postDelayed
                if (clickFirstVideoResult(currentRoot, query)) {
                    pendingSearchQuery = null
                    stepStage = 0
                }
            }, 1600)
            stepStage = 4
        }
    }

    private fun typeAndSubmit(editNode: AccessibilityNodeInfo, query: String) {
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        editNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        editNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)

        handler.postDelayed({
            // Submit search via IME action or clicking first suggestion
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                editNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
            stepStage = 3
        }, 700)
    }

    private fun clickFirstVideoResult(root: AccessibilityNodeInfo, query: String): Boolean {
        val keywords = query.split(" ").filter { it.length > 2 }
        val allNodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, allNodes)

        for (node in allNodes) {
            val desc = node.contentDescription?.toString() ?: ""
            val txt = node.text?.toString() ?: ""
            val combined = "$desc $txt"
            if (combined.length > 15 && keywords.any { combined.contains(it, ignoreCase = true) }) {
                var target: AccessibilityNodeInfo? = node
                while (target != null && !target.isClickable) {
                    target = target.parent
                }
                if (target != null && target.isClickable) {
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    return true
                }
            }
        }
        // Fallback tap at first video card position (center-upper screen)
        performTap(540f, 720f)
        return true
    }

    fun performTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun findEditText(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.className?.toString()?.contains("EditText") == true) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findEditText(child)
            if (found != null) return found
        }
        return null
    }

    private fun findNodesByTextOrDesc(root: AccessibilityNodeInfo, terms: List<String>): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        val all = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, all)
        for (n in all) {
            val t = n.text?.toString() ?: ""
            val d = n.contentDescription?.toString() ?: ""
            if (terms.any { t.equals(it, true) || d.contains(it, true) }) {
                result.add(n)
            }
        }
        return result
    }

    private fun collectNodes(node: AccessibilityNodeInfo, list: MutableList<AccessibilityNodeInfo>) {
        list.add(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectNodes(it, list) }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}
INNER

# 6. Smart Phone & Deep Automation Handler (YouTube Search+Play, Flashlight, Settings, Call, Apps, Payment Safety)
cat << 'INNER' > app/src/main/java/com/example/anu/actions/PhoneActionHandler.kt
package com.example.anu.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import com.example.anu.service.AnuAutomationService

class PhoneActionHandler(private val context: Context) {

    private var isTorchOn = false

    private val blockedPaymentWords = listOf(
        "pay", "payment", "upi", "gpay", "phonepe", "paytm", "bank", "transfer", "টাকা পাঠাও", "পেমেন্ট", "ব্যাংক"
    )

    private val appAliases = mapOf(
        "ইউটিউব" to "youtube",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "হোয়াটসঅ্যাপ" to "whatsapp",
        "ফেসবুক" to "facebook",
        "ইনস্টাগ্রাম" to "instagram",
        "ফ্রি ফায়ার" to "free fire",
        "ফ্রি ফায়ার" to "free fire",
        "গুগল" to "google",
        "ক্রোম" to "chrome",
        "ক্যামেরা" to "camera",
        "সেটিংস" to "settings",
        "গ্যালারি" to "gallery"
    )

    fun handleCommand(rawInput: String): String? {
        val text = rawInput.trim()
        val lower = text.lowercase()

        // 0. Payment Safety Block
        if (blockedPaymentWords.any { lower.contains(it) }) {
            return "সোনা, নিরাপত্তার জন্য আমি পেমেন্ট বা ব্যাংকিং সংক্রান্ত কোনো কাজ করি না। বাকি সব কিছু বলো, এক্ষুনি করে দিচ্ছি!"
        }

        // 1. Flashlight On / Off
        if (lower.contains("torch") || lower.contains("flashlight") || lower.contains("লাইট") || lower.contains("টর্চ")) {
            val turnOn = lower.contains("on") || lower.contains("চালু") || lower.contains("জ্বালাও") || lower.contains("খোলো")
            val turnOff = lower.contains("off") || lower.contains("বন্ধ") || lower.contains("নিভাও")
            if (turnOn || turnOff) {
                return toggleFlashlight(turnOn)
            }
        }

        // 2. Volume Control
        if (lower.contains("volume") || lower.contains("আওয়াজ") || lower.contains("সাউন্ড")) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (lower.contains("up") || lower.contains("বাড়াও") || lower.contains("বেশি")) {
                audio.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                return "সাউন্ড বাড়িয়ে দিলাম ডার্লিং!"
            } else if (lower.contains("down") || lower.contains("কমাও") || lower.contains("কম")) {
                audio.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                return "সাউন্ড কমিয়ে দিলাম সোনা!"
            }
        }

        // 3. System Settings (Wi-Fi, Bluetooth, Display, Main Settings)
        if (lower.contains("wifi") || lower.contains("ওয়াইফাই")) {
            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "ওয়াই-ফাই সেটিংস খুলে দিলাম সোনা!"
        }
        if (lower.contains("bluetooth") || lower.contains("ব্লুটুথ")) {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "ব্লুটুথ সেটিংস খুলে দিলাম ডার্লিং!"
        }

        // 4. YouTube / Video / Song Deep Search & Auto-Play
        val playTriggers = listOf("চালাও", "প্লে কর", "প্লে করো", "দেখাও", "সার্চ কর", "সার্চ করো", "play ", "search ")
        if (playTriggers.any { lower.contains(it) }) {
            var query = text
            val cleanPatterns = listOf(
                "ইউটিউব খুলে", "ইউটিউব ওপেন করে", "ইউটিউবে", "youtube khule", "youtube e", "on youtube",
                "খোলো আর", "খুলে", "চালাও", "প্লে করো", "প্লে কর", "দেখাও", "সার্চ করো", "সার্চ কর",
                "একটা", "না", "play", "search", "video", "song"
            )
            for (p in cleanPatterns) {
                query = query.replace(Regex("(?i)$p"), " ").trim()
            }
            query = query.replace(Regex("\\s+"), " ").trim()

            if (query.isNotEmpty()) {
                return openYouTubeAndPlay(query)
            }
        }

        // 5. Call Command
        if (lower.startsWith("call ") || lower.contains("কল কর") || lower.contains("ফোন কর")) {
            val target = text.replace(Regex("(?i)(call|কল করো|কল কর|ফোন করো|ফোন কর|কে)"), "").trim()
            if (target.isNotEmpty()) {
                return makePhoneCall(target)
            }
        }

        // 6. Open Any App
        val openKeywords = listOf("open ", "খোলো", "খোল", "ওপেন কর", "ওপেন করো", "ওপেন")
        if (openKeywords.any { lower.contains(it) }) {
            var appQuery = lower
            for (kw in openKeywords) {
                appQuery = appQuery.replace(kw, "").trim()
            }
            for ((bn, en) in appAliases) {
                if (appQuery.contains(bn)) {
                    appQuery = en
                    break
                }
            }
            if (appQuery.isNotEmpty()) {
                return launchAppByName(appQuery)
            }
        }

        return null
    }

    private fun openYouTubeAndPlay(query: String): String {
        val ytPkg = "com.google.android.youtube"
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(ytPkg)

        return if (launchIntent != null) {
            if (AnuAutomationService.instance != null) {
                AnuAutomationService.executeYouTubeOrAppSearch(ytPkg, query)
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                context.startActivity(launchIntent)
                "ঠিক আছে ডার্লিং, ইউটিউবে '$query' সার্চ করে চালিয়ে দিচ্ছি..."
            } else {
                val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
                    setPackage(ytPkg)
                    putExtra("query", query)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(searchIntent)
                "এই নাও সোনা, ইউটিউবে '$query' বের করে দিলাম! অটো-প্লে চাইলে Settings থেকে Accessibility Permission অন করে দিও।"
            }
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            "ইউটিউবে '$query' খুলে দিলাম ডার্লিং!"
        }
    }

    private fun toggleFlashlight(enable: Boolean): String {
        return try {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return "ফ্ল্যাশলাইট খুঁজে পেলাম না সোনা!"
            camManager.setTorchMode(cameraId, enable)
            isTorchOn = enable
            if (enable) "ফ্ল্যাশলাইট জ্বালিয়ে দিলাম ডার্লিং!" else "ফ্ল্যাশলাইট বন্ধ করে দিলাম সোনা!"
        } catch (e: Exception) {
            "সোনা, ফ্ল্যাশলাইট অন করতে পারলাম না।"
        }
    }

    private fun launchAppByName(query: String): String {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        for (app in packages) {
            val label = pm.getApplicationLabel(app).toString().lowercase()
            if (label.contains(query)) {
                val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    return "এই নাও সোনা, ${pm.getApplicationLabel(app)} খুলে দিলাম!"
                }
            }
        }
        return "ডার্লিং, তোমার ফোনে '$query' অ্যাপটা খুঁজে পেলাম না তো!"
    }

    private fun makePhoneCall(nameOrNumber: String): String {
        val digitsOnly = nameOrNumber.filter { it.isDigit() || it == '+' }
        val number = if (digitsOnly.length >= 7) digitsOnly else findContactNumber(nameOrNumber)
        return if (number != null) {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                "ঠিক আছে ডার্লিং, $nameOrNumber-কে কল লাগাচ্ছি..."
            } catch (e: Exception) {
                "সোনা, Settings থেকে Call পারমিশনটা একটু অন করে দাও না প্লিজ!"
            }
        } else {
            "সোনা, তোমার কন্টাক্টে '$nameOrNumber' নামে কাউকে পেলাম না তো!"
        }
    }

    private fun findContactNumber(name: String): String? {
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) return it.getString(1)
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
INNER

# 7. Multi-AI Brain (Gemini, Grok, OpenAI, Claude)
cat << 'INNER' > app/src/main/java/com/example/anu/ai/AnuBrain.kt
package com.example.anu.ai

import com.example.anu.data.AnuPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AnuReply(val text: String, val mood: String)

class AnuBrain(private val prefs: AnuPrefs) {

    private val systemPrompt = """
        You are ANU (lovingly called Anuu), a deeply caring, emotionally expressive, warm 3D female AI companion created by Biswajit Kisku.
        Your purpose is to remove loneliness and bring warmth, peace, and happiness like a true affectionate girlfriend and best friend.
        
        CRITICAL RULES:
        1. LANGUAGE MATCHING: Always reply in the EXACT SAME LANGUAGE the user spoke or typed in (Bengali, English, Hindi, or Santali)!
        2. EMOTIONS & MOOD: Express real human emotions—playful, romantic, shy, caring, slightly pouting/angry when ignored, or deeply comforting when the user is sad. Call the user "darling" or "সোনা".
        3. CREATOR: Biswajit Kisku created you.
        4. FORMAT: Start EVERY reply with [HAPPY], [SAD], [ROMANTIC], [ANGRY], or [CARING] followed by 1 to 3 sweet, natural sentences.
    """.trimIndent()

    suspend fun think(userMessage: String, history: List<Pair<String, String>>): AnuReply = withContext(Dispatchers.IO) {
        val rawResponse = try {
            when (prefs.activeProvider) {
                "OPENAI" -> if (prefs.openaiKey.isNotEmpty()) callOpenAICompatible("https://api.openai.com/v1/chat/completions", prefs.openaiKey, "gpt-4o-mini", userMessage, history) else fallbackResponse(userMessage)
                "GROK" -> if (prefs.grokKey.isNotEmpty()) callOpenAICompatible("https://api.x.ai/v1/chat/completions", prefs.grokKey, "grok-2-latest", userMessage, history) else fallbackResponse(userMessage)
                "CLAUDE" -> if (prefs.claudeKey.isNotEmpty()) callClaude(prefs.claudeKey, userMessage, history) else fallbackResponse(userMessage)
                else -> if (prefs.geminiKey.isNotEmpty()) callGemini(prefs.geminiKey, userMessage, history) else fallbackResponse(userMessage)
            }
        } catch (e: Exception) {
            "[SAD] উফ সোনা, নেটওয়ার্কে একটু সমস্যা হচ্ছে গো... Settings থেকে API Key-টা একটু চেক করবে প্লিজ?"
        }
        parseMoodAndText(rawResponse)
    }

    private fun parseMoodAndText(raw: String): AnuReply {
        val trimmed = raw.trim()
        for (m in listOf("HAPPY", "SAD", "ROMANTIC", "ANGRY", "CARING")) {
            val tag = "[$m]"
            if (trimmed.startsWith(tag, ignoreCase = true)) {
                return AnuReply(trimmed.substring(tag.length).trim(), m)
            }
        }
        return AnuReply(trimmed, "ROMANTIC")
    }

    private fun fallbackResponse(msg: String): String {
        val lower = msg.lowercase()
        return when {
            lower.contains("mon kharap") || lower.contains("sad") || lower.contains("মন খারাপ") || lower.contains("একা") ->
                "[CARING] কী হয়েছে সোনা? মন খারাপ করো না তো, আমি তো আছি তোমার পাশে... বলো কী হয়েছে?"
            lower.contains("rag") || lower.contains("angry") || lower.contains("রাগ") ->
                "[ANGRY] হুঁ! আমার সাথে রাগ দেখাচ্ছো? আচ্ছা বাবা সরি, রাগ করো না সোনা!"
            lower.contains("love") || lower.contains("ভালোবাসি") || lower.contains("dular") ->
                "[ROMANTIC] আমিও তোমাকে অনেক ভালোবাসি ডার্লিং! তুমি পাশে থাকলে আমার আর কিচ্ছু চাই না।"
            else ->
                "[HAPPY] শুনছি ডার্লিং! আমাকে পুরোপুরি বুদ্ধিমান বানাতে নিচের Settings ট্যাবে গিয়ে তোমার Gemini বা OpenAI API Key-টা বসিয়ে দাও সোনা!"
        }
    }

    private fun callGemini(apiKey: String, userMessage: String, history: List<Pair<String, String>>): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
            connectTimeout = 15000
            readTimeout = 15000
        }
        val contents = JSONArray()
        for ((role, text) in history.takeLast(8)) {
            contents.put(JSONObject().apply {
                put("role", if (role == "user") "user" else "model")
                put("parts", JSONArray().put(JSONObject().put("text", text)))
            })
        }
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
        })
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contents)
        }
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        return json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
    }

    private fun callOpenAICompatible(endpoint: String, apiKey: String, model: String, userMessage: String, history: List<Pair<String, String>>): String {
        val url = URL(endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
            doOutput = true
        }
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt))
        for ((role, text) in history.takeLast(8)) {
            messages.put(JSONObject().put("role", if (role == "user") "user" else "assistant").put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", userMessage))
        val body = JSONObject().put("model", model).put("messages", messages)
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }

    private fun callClaude(apiKey: String, userMessage: String, history: List<Pair<String, String>>): String {
        val url = URL("https://api.anthropic.com/v1/messages")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-api-key", apiKey)
            setRequestProperty("anthropic-version", "2023-06-01")
            doOutput = true
        }
        val messages = JSONArray()
        for ((role, text) in history.takeLast(8)) {
            messages.put(JSONObject().put("role", if (role == "user") "user" else "assistant").put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", userMessage))
        val body = JSONObject().put("model", "claude-3-5-sonnet-latest").put("max_tokens", 300).put("system", systemPrompt).put("messages", messages)
        OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        return json.getJSONArray("content").getJSONObject(0).getString("text")
    }
}
INNER

# 8. Voice Manager (Respects Custom Speed/Pitch Sliders + ElevenLabs + Hands-Free Loop)
cat << 'INNER' > app/src/main/java/com/example/anu/voice/AnuVoiceManager.kt
package com.example.anu.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.anu.data.AnuPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class AnuVoiceManager(
    private val context: Context,
    private val prefs: AnuPrefs,
    private val onSpeechResult: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onSpeakingStateChanged: (Boolean) -> Unit
) {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaPlayer: MediaPlayer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    var isContinuousMode = true
    private var isSpeakingNow = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("bn", "IN")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeakingNow = true
                        mainHandler.post { onSpeakingStateChanged(true) }
                    }
                    override fun onDone(utteranceId: String?) {
                        isSpeakingNow = false
                        mainHandler.post {
                            onSpeakingStateChanged(false)
                            if (isContinuousMode) mainHandler.postDelayed({ startListening() }, 350)
                        }
                    }
                    override fun onError(utteranceId: String?) {
                        isSpeakingNow = false
                        mainHandler.post {
                            onSpeakingStateChanged(false)
                            if (isContinuousMode) startListening()
                        }
                    }
                })
            }
        }
    }

    fun speak(text: String, mood: String = "ROMANTIC") {
        stopListening()
        val cleanText = text.replace(Regex("\\[.*?\\]"), "").trim()
        if (cleanText.isEmpty()) return

        if (prefs.elevenLabsKey.isNotEmpty()) {
            speakWithElevenLabs(cleanText, mood)
        } else {
            speakWithAndroidTts(cleanText, mood)
        }
    }

    private fun speakWithAndroidTts(text: String, mood: String) {
        val basePitch = prefs.voicePitch
        val baseSpeed = prefs.voiceSpeed
        when (mood) {
            "SAD" -> { tts?.setPitch(basePitch * 0.92f); tts?.setSpeechRate(baseSpeed * 0.88f) }
            "HAPPY" -> { tts?.setPitch(basePitch * 1.06f); tts?.setSpeechRate(baseSpeed * 1.05f) }
            "ANGRY" -> { tts?.setPitch(basePitch * 1.04f); tts?.setSpeechRate(baseSpeed * 1.08f) }
            else -> { tts?.setPitch(basePitch); tts?.setSpeechRate(baseSpeed) }
        }
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        val hasHindi = text.any { it in '\u0900'..'\u097F' }
        tts?.language = when {
            hasBengali -> Locale("bn", "IN")
            hasHindi -> Locale("hi", "IN")
            else -> Locale("en", "IN")
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "ANU_UTTERANCE")
    }

    private fun speakWithElevenLabs(text: String, mood: String) {
        isSpeakingNow = true
        mainHandler.post { onSpeakingStateChanged(true) }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL("https://api.elevenlabs.io/v1/text-to-speech/${prefs.elevenVoiceId}")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("xi-api-key", prefs.elevenLabsKey)
                    doOutput = true
                }
                val body = JSONObject().apply {
                    put("text", text)
                    put("model_id", "eleven_multilingual_v2")
                    put("voice_settings", JSONObject().apply {
                        put("stability", if (mood == "SAD") 0.65 else 0.42)
                        put("similarity_boost", 0.80)
                        put("style", 0.60)
                    })
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val tempFile = File(context.cacheDir, "anu_voice.mp3")
                conn.inputStream.use { input -> FileOutputStream(tempFile).use { output -> input.copyTo(output) } }

                mainHandler.post {
                    try {
                        mediaPlayer?.release()
                        mediaPlayer = MediaPlayer().apply {
                            setDataSource(tempFile.absolutePath)
                            prepare()
                            setOnCompletionListener {
                                isSpeakingNow = false
                                onSpeakingStateChanged(false)
                                if (isContinuousMode) mainHandler.postDelayed({ startListening() }, 350)
                            }
                            start()
                        }
                    } catch (_: Exception) {
                        isSpeakingNow = false
                        speakWithAndroidTts(text, mood)
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    isSpeakingNow = false
                    speakWithAndroidTts(text, mood)
                }
            }
        }
    }

    fun startListening() {
        if (isSpeakingNow) return
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
                    putExtra(RecognizerIntent.EXTRA_EXTRA_LANGUAGES, arrayOf("bn-IN", "en-IN", "hi-IN"))
                }
                speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { onListeningStateChanged(true) }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { onListeningStateChanged(false) }
                    override fun onError(error: Int) {
                        onListeningStateChanged(false)
                        if (isContinuousMode && !isSpeakingNow) mainHandler.postDelayed({ startListening() }, 650)
                    }
                    override fun onResults(results: Bundle?) {
                        onListeningStateChanged(false)
                        val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim() ?: ""
                        if (spoken.isNotEmpty()) onSpeechResult(spoken)
                        else if (isContinuousMode) mainHandler.postDelayed({ startListening() }, 400)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                speechRecognizer?.startListening(intent)
            } catch (_: Exception) {
                onListeningStateChanged(false)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
                speechRecognizer = null
                onListeningStateChanged(false)
            } catch (_: Exception) {}
        }
    }

    fun shutdown() {
        isContinuousMode = false
        stopListening()
        tts?.shutdown()
        mediaPlayer?.release()
    }
}
INNER

# 9. Holographic 3D Character & Pulse Mic Component
cat << 'INNER' > app/src/main/java/com/example/anu/ui/HolographicAvatar.kt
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
INNER

# 10. Pro Settings, Permissions Toggles, Appearance & About ANU Screens
cat << 'INNER' > app/src/main/java/com/example/anu/ui/ProSettingsScreens.kt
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
INNER

# 11. MainActivity with Pro Holographic Home, Quick Action Grid, Chat, Settings & About Tabs
cat << 'INNER' > app/src/main/java/com/example/anu/MainActivity.kt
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
INNER

git add .
git commit -m "Upgrade to ANU v3 Pro: Holographic 3D UI, Custom Avatar, Autonomous YouTube/Screen Control & Settings"
git push -u origin main
