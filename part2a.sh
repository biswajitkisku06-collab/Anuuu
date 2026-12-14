#!/bin/bash
set -e

mkdir -p app/src/main/java/com/example/anu/service

cat << 'INNER' > app/src/main/java/com/example/anu/service/AnuFloatingOrbService.kt
package com.example.anu.service

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.anu.MainActivity

class AnuFloatingOrbService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingContainer: FrameLayout? = null
    private var pulseAnimator: ObjectAnimator? = null

    companion object {
        const val CHANNEL_ID = "anu_v4_copilot_channel"
        var onOrbTapped: (() -> Unit)? = null
        var isAppInForeground: Boolean = true
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ANU v4 Pro Co-Pilot Active")
            .setContentText("ব্যাকগ্রাউন্ড ভয়েস ও কল/SMS অ্যাসিস্ট্যান্ট চালু আছে")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()

        startForeground(1004, notification)
        setupSiriGlowingOrb()
    }

    private fun setupSiriGlowingOrb() {
        if (!Settings.canDrawOverlays(this)) return
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val sizePx = (74 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this)

        val outerGlow = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#FF00E5FF"),
                    Color.parseColor("#FF7C4DFF"),
                    Color.parseColor("#FFFF4081")
                )
            ).apply {
                shape = GradientDrawable.OVAL
            }
            alpha = 0.85f
        }

        val innerCore = TextView(this).apply {
            text = "ANU"
            setTextColor(Color.WHITE)
            textSize = 12f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#CC0A0E1A"))
                setStroke(4, Color.parseColor("#FF00E5FF"))
            }
        }

        val pad = (10 * resources.displayMetrics.density).toInt()
        container.addView(outerGlow, FrameLayout.LayoutParams(sizePx, sizePx))
        container.addView(innerCore, FrameLayout.LayoutParams(sizePx - pad * 2, sizePx - pad * 2, Gravity.CENTER))

        pulseAnimator = ObjectAnimator.ofPropertyValuesHolder(
            outerGlow,
            PropertyValuesHolder.ofFloat("scaleX", 0.88f, 1.14f),
            PropertyValuesHolder.ofFloat("scaleY", 0.88f, 1.14f),
            PropertyValuesHolder.ofFloat("rotation", 0f, 360f)
        ).apply {
            duration = 2400
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            sizePx, sizePx, layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (42 * resources.displayMetrics.density).toInt()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY - (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (Math.abs(event.rawX - initialTouchX) < 12 && Math.abs(event.rawY - initialTouchY) < 12) {
                        onOrbTapped?.invoke()
                    }
                    true
                }
                else -> false
            }
        }

        floatingContainer = container
        windowManager?.addView(container, params)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "ANU Co-Pilot Background", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        pulseAnimator?.cancel()
        floatingContainer?.let { windowManager?.removeView(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
INNER

cat << 'INNER' > app/src/main/java/com/example/anu/service/AnuAssistantSessionService.kt
package com.example.anu.service

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import com.example.anu.MainActivity

class AnuAssistantSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return object : VoiceInteractionSession(this) {
            override fun onShow(args: Bundle?, showFlags: Int) {
                super.onShow(args, showFlags)
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("TRIGGER_VOICE_LISTEN", true)
                }
                context.startActivity(launch)
                hide()
            }
        }
    }
}

class AnuVoiceInteractionService : VoiceInteractionService()
INNER

echo "✅ Part 2A Done!"
