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
