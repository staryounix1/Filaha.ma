package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Zero-permission Android TextToSpeech wrapper for Arabic/French voice readout
 * to improve accessibility for farmers who prefer listening to prices and orders.
 */
class VoiceReadoutHelper(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    val preferred = Locale("ar", "MA")
                    val res = tts?.setLanguage(preferred)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        val arRes = tts?.setLanguage(Locale("ar"))
                        if (arRes == TextToSpeech.LANG_MISSING_DATA || arRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts?.setLanguage(Locale.FRENCH)
                        }
                    }
                    tts?.setSpeechRate(0.92f)
                }
            }
        }
    }

    fun speak(text: String): Boolean {
        val engine = tts ?: return false
        if (!ready || text.isBlank()) return false
        return runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fellah_tts_${System.currentTimeMillis()}")
            true
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}

@Composable
fun rememberVoiceReadout(): VoiceReadoutHelper {
    val context = LocalContext.current
    val helper = remember { VoiceReadoutHelper(context) }
    DisposableEffect(helper) {
        onDispose { helper.shutdown() }
    }
    return helper
}
