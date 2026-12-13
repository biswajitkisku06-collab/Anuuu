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
