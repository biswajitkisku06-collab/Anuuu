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
