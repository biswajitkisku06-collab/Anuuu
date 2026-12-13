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
