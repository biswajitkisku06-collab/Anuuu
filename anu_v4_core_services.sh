#!/bin/bash
set -e

mkdir -p app/src/main/java/com/example/anu/automation
mkdir -p app/src/main/java/com/example/anu/service
mkdir -p app/src/main/res/xml

# 1. Smart Multi-Language Command Parser & Device Controller
cat << 'INNER' > app/src/main/java/com/example/anu/automation/AnuCommandParser.kt
package com.example.anu.automation

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.widget.Toast
import com.example.anu.service.AnuAccessibilityService
import java.util.Locale

class AnuCommandParser(private val context: Context) {

    private val blockedBankingPackages = listOf(
        "com.google.android.apps.nbu.paisa.user", // GPay
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.sbi.lotusintouch",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc"
    )

    fun handleCommand(rawText: String, onSpeak: (String) -> Unit, onScreenReadRequest: (String) -> Unit): Boolean {
        val text = rawText.lowercase(Locale.getDefault()).trim()

        // 1. Live Screen Vision / OCR Reader
        if (text.contains("screen dekho") || text.contains("স্ক্রিন দেখো") ||
            text.contains("ki lekha ache") || text.contains("কী লেখা আছে") ||
            text.contains("read screen") || text.contains("what is on my screen")) {
            val screenText = AnuAccessibilityService.instance?.captureScreenText().orEmpty()
            if (screenText.isBlank()) {
                onSpeak("Darling, স্ক্রিন পড়ার জন্য আগে Accessibility সার্ভিসটা চালু করে দাও।")
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                onScreenReadRequest(screenText)
            }
            return true
        }

        // 2. YouTube Open & Direct Search/Play (Bangla, Banglish, English)
        if (text.contains("youtube") || text.contains("ইউটিউব")) {
            val query = text
                .replace("youtube", "")
                .replace("ইউটিউব", "")
                .replace("open koro", "")
                .replace("kholo", "")
                .replace("খোলো", "")
                .replace("open", "")
                .replace("chalao", "")
                .replace("চালাও", "")
                .replace("search", "")
                .replace("সার্চ", "")
                .replace(" e ", " ")
                .replace(" তে ", " ")
                .trim()

            openOrSearchYouTube(query, onSpeak)
            return true
        }

        // 3. In-Call Controls (Receive, Cut, Speaker, Mute, Merge/Conference)
        if (text.contains("call receive") || text.contains("কল রিসিভ") || text.contains("phone dhoro") || text.contains("answer call")) {
            controlCall("ANSWER", onSpeak)
            return true
        }
        if (text.contains("call cut") || text.contains("কল কাটো") || text.contains("phone kato") || text.contains("end call")) {
            controlCall("END", onSpeak)
            return true
        }
        if (text.contains("speaker on") || text.contains("loudspeaker") || text.contains("স্পিকার অন")) {
            setSpeakerphone(true, onSpeak)
            return true
        }
        if (text.contains("speaker off") || text.contains("স্পিকার অফ")) {
            setSpeakerphone(false, onSpeak)
            return true
        }
        if (text.contains("mute call") || text.contains("মিউট করো") || text == "mute") {
            setMicMute(true, onSpeak)
            return true
        }
        if (text.contains("unmute") || text.contains("আনমিউট")) {
            setMicMute(false, onSpeak)
            return true
        }
        if (text.contains("merge call") || text.contains("conference") || text.contains("কনফারেন্স")) {
            AnuAccessibilityService.instance?.clickNodeByText("Merge")
            onSpeak("ঠিক আছে, কল মার্জ বা কনফারেন্স করার চেষ্টা করছি।")
            return true
        }

        // 4. Flashlight Control
        if (text.contains("flashlight on") || text.contains("torch on") || text.contains("টর্চ জ্বালাও") || text.contains("ফ্ল্যাশলাইট অন")) {
            toggleFlashlight(true, onSpeak)
            return true
        }
        if (text.contains("flashlight off") || text.contains("torch off") || text.contains("টর্চ বন্ধ") || text.contains("ফ্ল্যাশলাইট অফ")) {
            toggleFlashlight(false, onSpeak)
            return true
        }

        // 5. Volume Control
        if (text.contains("volume up") || text.contains("ভলিউম বাড়াও") || text.contains("আওয়াজ বাড়াও")) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            onSpeak("ভলিউম বাড়িয়ে দিলাম।")
            return true
        }
        if (text.contains("volume down") || text.contains("ভলিউম কমাও") || text.contains("আওয়াজ কমাও")) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            onSpeak("ভলিউম কমিয়ে দিলাম।")
            return true
        }

        // 6. System Settings (Wi-Fi, Bluetooth, Mobile Data, Brightness, Default Assistant)
        if (text.contains("wifi") || text.contains("ওয়াইফাই")) {
            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            onSpeak("Wi-Fi সেটিংস খুলে দিয়েছি।")
            return true
        }
        if (text.contains("bluetooth") || text.contains("ব্লুটুথ")) {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            onSpeak("Bluetooth সেটিংস খুলে দিয়েছি।")
            return true
        }
        if (text.contains("mobile data") || text.contains("নেট অন") || text.contains("ডেটা")) {
            context.startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            onSpeak("মোবাইল ডেটা সেটিংস খুলে দিলাম।")
            return true
        }
        if (text.contains("default assistant") || text.contains("ডিফল্ট অ্যাসিস্ট্যান্ট")) {
            context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            onSpeak("এখান থেকে Digital Assistant হিসেবে ANU সিলেক্ট করে নাও।")
            return true
        }

        // 7. Alarm Setup
        if (text.contains("alarm") || text.contains("অ্যালার্ম")) {
            val numbers = Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()
            val hour = numbers.getOrNull(0) ?: 7
            val minute = numbers.getOrNull(1) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            onSpeak("$hour টা $minute মিনিটে অ্যালার্ম সেট করে দিয়েছি।")
            return true
        }

        // 8. Generic App Launcher (Excluding Banking/Payment Apps)
        if (text.startsWith("open ") || text.endsWith(" open koro") || text.endsWith(" kholo") || text.endsWith(" খোলো")) {
            val appName = text
                .removePrefix("open ")
                .removeSuffix(" open koro")
                .removeSuffix(" kholo")
                .removeSuffix(" খোলো")
                .trim()
            if (appName.isNotEmpty()) {
                return launchAppByName(appName, onSpeak)
            }
        }

        return false
    }

    private fun openOrSearchYouTube(query: String, onSpeak: (String) -> Unit) {
        val ytPackage = "com.google.android.youtube"
        val pm = context.packageManager
        try {
            if (query.isBlank()) {
                val launchIntent = pm.getLaunchIntentForPackage(ytPackage)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    onSpeak("YouTube খুলে দিয়েছি।")
                } else {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    onSpeak("ব্রাউজারে YouTube খুলছি।")
                }
            } else {
                val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
                    setPackage(ytPackage)
                    putExtra("query", query)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(searchIntent)
                onSpeak("YouTube-এ $query সার্চ করে চালাচ্ছি।")
                AnuAccessibilityService.instance?.scheduleAutoPlayFirstVideo()
            }
        } catch (_: Exception) {
            val webSearch = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webSearch)
            onSpeak("YouTube-এ $query খুলছি।")
        }
    }

    private fun launchAppByName(targetName: String, onSpeak: (String) -> Unit): Boolean {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, 0)
        for (resolveInfo in apps) {
            val pkg = resolveInfo.activityInfo.packageName
            val label = resolveInfo.loadLabel(pm).toString().lowercase(Locale.getDefault())
            if (label.contains(targetName) || targetName.contains(label)) {
                if (blockedBankingPackages.contains(pkg) || label.contains("bank") || label.contains("pay") || label.contains("upi")) {
                    onSpeak("সিকিউরিটির কারণে আমি কোনো ব্যাংকিং বা পেমেন্ট অ্যাপ ওপেন করি না।")
                    return true
                }
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    onSpeak("${resolveInfo.loadLabel(pm)} খুলে দিয়েছি।")
                    return true
                }
            }
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun controlCall(action: String, onSpeak: (String) -> Unit) {
        try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (action == "ANSWER") {
                telecom.acceptRingingCall()
                onSpeak("কল রিসিভ করেছি।")
            } else {
                telecom.endCall()
                onSpeak("কল কেটে দিয়েছি।")
            }
        } catch (_: Exception) {
            onSpeak("কল কন্ট্রোল করার জন্য Phone পারমিশন দাও।")
        }
    }

    @Suppress("DEPRECATION")
    private fun setSpeakerphone(enable: Boolean, onSpeak: (String) -> Unit) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.mode = AudioManager.MODE_IN_CALL
        audio.isSpeakerphoneOn = enable
        onSpeak(if (enable) "লাউডস্পিকার অন করেছি।" else "লাউডস্পিকার অফ করেছি।")
    }

    private fun setMicMute(mute: Boolean, onSpeak: (String) -> Unit) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.isMicrophoneMute = mute
        onSpeak(if (mute) "কল মিউট করেছি।" else "কল আনমিউট করেছি।")
    }

    private fun toggleFlashlight(enable: Boolean, onSpeak: (String) -> Unit) {
        try {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList.firstOrNull() ?: return
            camManager.setTorchMode(cameraId, enable)
            onSpeak(if (enable) "ফ্ল্যাশলাইট জ্বালিয়ে দিয়েছি।" else "ফ্ল্যাশলাইট বন্ধ করে দিয়েছি।")
        } catch (_: Exception) {
            onSpeak("ফ্ল্যাশলাইট চালু করা যাচ্ছে না।")
        }
    }

    fun sendSmsDirect(phoneNumber: String, message: String, onSpeak: (String) -> Unit) {
        try {
            @Suppress("DEPRECATION")
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            onSpeak("মেসেজ পাঠানো হয়ে গেছে, Darling।")
        } catch (_: Exception) {
            Toast.makeText(context, "SMS permission needed", Toast.LENGTH_SHORT).show()
            onSpeak("SMS পাঠানোর পারমিশন দেওয়া নেই।")
        }
    }
}
INNER

# 2. Accessibility Service for Screen Vision (OCR) & YouTube Auto-Play
cat << 'INNER' > app/src/main/java/com/example/anu/service/AnuAccessibilityService.kt
package com.example.anu.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AnuAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AnuAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive listener ready for on-demand screen reading and automation
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun captureScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        collectTextRecursive(root, sb)
        return sb.toString().trim()
    }

    private fun collectTextRecursive(node: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (node == null) return
        val txt = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (!txt.isNullOrEmpty()) sb.append(txt).append("\n")
        else if (!desc.isNullOrEmpty()) sb.append(desc).append("\n")

        for (i in 0 until node.childCount) {
            collectTextRecursive(node.getChild(i), sb)
        }
    }

    fun clickNodeByText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = root.findAccessibilityNodeInfosByText(query)
        for (node in nodes) {
            var current: AccessibilityNodeInfo? = node
            while (current != null) {
                if (current.isClickable) {
                    return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                current = current.parent
            }
        }
        return false
    }

    fun scheduleAutoPlayFirstVideo() {
        Handler(Looper.getMainLooper()).postDelayed({
            val root = rootInActiveWindow ?: return@postDelayed
            clickFirstVideoNode(root)
        }, 2600)
    }

    private fun clickFirstVideoNode(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val desc = node.contentDescription?.toString().orEmpty()
        if (node.isClickable && desc.length > 15 && !desc.contains("Search", ignoreCase = true)) {
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
        for (i in 0 until node.childCount) {
            if (clickFirstVideoNode(node.getChild(i))) return true
        }
        return false
    }
}
INNER

# 3. Incoming SMS & Call Broadcast Receiver
cat << 'INNER' > app/src/main/java/com/example/anu/service/AnuCallSmsReceiver.kt
package com.example.anu.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.TelephonyManager

class AnuCallSmsReceiver : BroadcastReceiver() {

    companion object {
        var lastSmsSenderNumber: String = ""
        var lastSmsSenderName: String = ""
        var awaitingSmsReplyConfirmation: Boolean = false
        var awaitingSmsReplyBody: Boolean = false
        var onIncomingEventSpeak: ((String) -> Unit)? = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION -> {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                val fullBody = messages.joinToString("") { it.messageBody ?: "" }
                val sender = messages.firstOrNull()?.originatingAddress ?: "Unknown"
                val contactName = resolveContactName(context, sender)

                lastSmsSenderNumber = sender
                lastSmsSenderName = contactName
                awaitingSmsReplyConfirmation = true
                awaitingSmsReplyBody = false

                val announcement = "Darling, $contactName থেকে মেসেজ এসেছে— $fullBody। আমি কি রিপ্লাই দেব?"
                onIncomingEventSpeak?.invoke(announcement)
            }

            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    @Suppress("DEPRECATION")
                    val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: "অজানা নম্বর"
                    val callerName = resolveContactName(context, incomingNumber)
                    onIncomingEventSpeak?.invoke("Darling, $callerName কল করছে। কল রিসিভ করবো না কাটবো?")
                }
            }
        }
    }

    private fun resolveContactName(context: Context, phoneNumber: String): String {
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else phoneNumber
            } ?: phoneNumber
        } catch (_: Exception) {
            phoneNumber
        }
    }
}
INNER

# 4. Accessibility & Assistant XML Configs
cat << 'INNER' > app/src/main/res/xml/anu_accessibility_config.xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault|flagRetrieveInteractiveWindows|flagReportViewIds"
    android:canRetrieveWindowContent="true"
    android:description="@string/app_name"
    android:notificationTimeout="100" />
INNER

cat << 'INNER' > app/src/main/res/xml/anu_assist_service.xml
<?xml version="1.0" encoding="utf-8"?>
<voice-interaction-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:sessionService="com.example.anu.service.AnuAssistantSessionService"
    android:recognitionService="com.example.anu.service.AnuAssistantSessionService"
    android:supportsAssist="true"
    android:supportsLaunchVoiceAssistFromKeyguard="true" />
INNER

echo "✅ Part 1 (Core Services, Call/SMS, Screen Vision & Command Parser) Created!"
