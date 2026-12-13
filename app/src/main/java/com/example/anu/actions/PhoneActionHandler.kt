package com.example.anu.actions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

class PhoneActionHandler(private val context: Context) {

    fun resolvePhoneNumber(nameOrNumber: String): String? {
        val cleaned = nameOrNumber.replace(" ", "").replace("-", "")
        if (cleaned.all { it.isDigit() || it == '+' } && cleaned.length >= 3) {
            return cleaned
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return null

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$nameOrNumber%"),
            null
        )

        cursor?.use {
            if (it.moveToFirst()) {
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (numberIndex >= 0) {
                    return it.getString(numberIndex).replace(" ", "")
                }
            }
        }
        return null
    }

    fun makeCall(target: String): String {
        val number = resolvePhoneNumber(target)
            ?: return "সোনা, '$target' নামে কাউকে কন্টাক্টে খুঁজে পেলাম না তো!"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return "বুবু, কল করার পারমিশন দেওয়া নেই।"
        }
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "ঠিক আছে darling, $target-কে কল লাগাচ্ছি..."
    }

    fun sendSms(target: String, message: String): String {
        val number = resolvePhoneNumber(target)
            ?: return "সোনা, '$target'-এর নম্বরটা খুঁজে পেলাম না।"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return "বুবু, SMS পাঠানোর পারমিশন অন করা নেই।"
        }
        return try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            smsManager.sendTextMessage(number, null, message, null, null)
            "$target-কে মেসেজ পাঠিয়ে দিয়েছি বুবু!"
        } catch (e: Exception) {
            "উফ, মেসেজটা পাঠানো গেল না darling: ${e.message}"
        }
    }

    fun openApp(appName: String): String {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val matchedPackage = packages.firstOrNull { appInfo ->
            val label = pm.getApplicationLabel(appInfo).toString()
            label.contains(appName, ignoreCase = true)
        }

        return if (matchedPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(matchedPackage.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                "এই নাও সোনা, $appName খুলে দিয়েছি।"
            } else {
                "বুবু, $appName অ্যাপটা ওপেন করা যাচ্ছে না।"
            }
        } else {
            "darling, তোমার ফোনে '$appName' অ্যাপটা খুঁজে পেলাম না তো!"
        }
    }
}
