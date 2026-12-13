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
