package com.chery.eq7cockpit

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class VoiceAssistant(private val context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    var enabled: Boolean = true
    var currentLang: AppLanguage = AppLanguage.AR

    private var lastOverspeedMs: Long = 0L
    private var lastAdasMs: Long = 0L
    private var lastBatteryMs: Long = 0L

    // Spoken alerts are navigation-style prompts: they duck music instead of talking over it.
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val speechAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest: AudioFocusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttrs)
            .setOnAudioFocusChangeListener { }
            .build()
    @Volatile private var currentUtteranceId: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Throwable) {
            ready = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            try {
                tts?.setAudioAttributes(speechAttrs)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) = abandonFocusFor(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = abandonFocusFor(utteranceId)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = abandonFocusFor(utteranceId)
                })
            } catch (_: Throwable) {
            }
            applyLanguage(currentLang)
        } else {
            ready = false
        }
    }

    fun applyLanguage(lang: AppLanguage) {
        currentLang = lang
        val engine = tts ?: return
        if (!ready) return
        try {
            val target = if (lang == AppLanguage.AR) Locale("ar") else Locale.US
            val res = engine.setLanguage(target)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
            engine.setSpeechRate(0.95f)
        } catch (_: Throwable) {
        }
    }

    fun speakNow(text: String) {
        if (!enabled || !ready || text.isBlank()) return
        try {
            val id = "eq7_${System.currentTimeMillis()}"
            currentUtteranceId = id
            audioManager?.requestAudioFocus(focusRequest)
            val r = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
            if (r != TextToSpeech.SUCCESS) abandonFocusFor(id)
        } catch (_: Throwable) {
        }
    }

    /** Releases focus only for the utterance that is still the latest (a flushed one must not drop it). */
    private fun abandonFocusFor(id: String?) {
        if (id != null && id == currentUtteranceId) {
            try {
                audioManager?.abandonAudioFocusRequest(focusRequest)
            } catch (_: Throwable) {
            }
        }
    }

    fun alertOverspeed(limit: Int, s: CockpitStrings) {
        val now = System.currentTimeMillis()
        if (now - lastOverspeedMs < 12_000L) return
        lastOverspeedMs = now
        speakNow("${s.overspeedAlertPrefix} $limit ${s.overspeedAlertSuffix}")
    }

    fun alertAdas(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastAdasMs < 10_000L) return
        lastAdasMs = now
        speakNow(message)
    }

    fun alertLowBattery(soc: Int, isArabic: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastBatteryMs < 120_000L) return
        lastBatteryMs = now
        val msg = if (isArabic) "تنبيه: مستوى البطارية منخفض، $soc بالمئة"
        else "Alert: low battery, $soc percent remaining"
        speakNow(msg)
    }

    fun createVoiceCommandIntent(lang: AppLanguage): Intent? {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == AppLanguage.AR) "ar-SA" else "en-US")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (lang == AppLanguage.AR) "تحدث بأمر المقصورة…" else "Speak cockpit command…"
            )
        }
        return try {
            if (intent.resolveActivity(context.packageManager) != null) intent else null
        } catch (_: Throwable) {
            null
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
            audioManager?.abandonAudioFocusRequest(focusRequest)
        } catch (_: Throwable) {
        }
        tts = null
        ready = false
    }
}
