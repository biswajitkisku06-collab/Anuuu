package com.example.anu.service

import android.accessibilityservice.AccessibilityService
import android.service.notification.NotificationListenerService
import android.view.accessibility.AccessibilityEvent

class AnuNotificationService : NotificationListenerService()

class AnuAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
