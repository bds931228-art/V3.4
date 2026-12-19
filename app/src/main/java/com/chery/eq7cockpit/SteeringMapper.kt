package com.chery.eq7cockpit

import android.content.SharedPreferences
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class SteeringAction(
    val prefKey: String,
    val labelAr: String,
    val labelEn: String
) {
    MEDIA_NEXT("media_next", "المقطع التالي", "Next Track"),
    MEDIA_PREV("media_prev", "المقطع السابق", "Previous Track"),
    MEDIA_PLAY_PAUSE("media_toggle", "تشغيل / إيقاف", "Play / Pause"),
    OPEN_HOME("open_home", "الشاشة الرئيسية", "Open Home"),
    OPEN_ADAS("open_adas", "القيادة شبه الذاتية", "Open ADAS"),
    OPEN_CAMERA("open_camera", "الكاميرات 360°", "Open Cameras"),
    OPEN_NAV("open_nav", "الملاحة والخريطة", "Open Map"),
    VOICE_CMD("voice_cmd", "أمر صوتي", "Voice Command"),
    TOGGLE_THEME("toggle_theme", "تبديل ليلي / نهاري", "Toggle Night/Day"),
    ENTER_PIP("enter_pip", "وضع نافذة مصغّرة", "Enter PiP");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

class SteeringMapper(private val prefs: SharedPreferences) {
    var learningAction by mutableStateOf<SteeringAction?>(null)
    var lastCapturedKey by mutableStateOf("--")
        private set
    val recentKeys = mutableListOf<String>()

    private val customBindings = mutableMapOf<SteeringAction, Int>()

    init {
        load()
    }

    private fun load() {
        customBindings.clear()
        SteeringAction.values().forEach { act ->
            val code = prefs.getInt("steer_key_${act.prefKey}", -1)
            if (code >= 0) customBindings[act] = code
        }
    }

    fun recordRawKey(keyCode: Int) {
        val name = KeyEvent.keyCodeToString(keyCode)
        lastCapturedKey = "$name ($keyCode)"
        recentKeys.add(lastCapturedKey)
        if (recentKeys.size > 120) recentKeys.removeAt(0)
    }

    fun bindLearnedKey(action: SteeringAction, keyCode: Int) {
        // Clear any other action currently using this exact keyCode
        customBindings.entries.removeAll { it.value == keyCode && it.key != action }
        customBindings[action] = keyCode
        val edit = prefs.edit()
        SteeringAction.values().forEach { act ->
            val bound = customBindings[act] ?: -1
            edit.putInt("steer_key_${act.prefKey}", bound)
        }
        edit.apply()
        learningAction = null
    }

    fun resolveAction(keyCode: Int): SteeringAction? {
        customBindings.entries.firstOrNull { it.value == keyCode }?.let { return it.key }
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> SteeringAction.MEDIA_NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> SteeringAction.MEDIA_PREV
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> SteeringAction.MEDIA_PLAY_PAUSE
            KeyEvent.KEYCODE_VOICE_ASSIST -> SteeringAction.VOICE_CMD
            else -> null
        }
    }

    fun bindingLabel(action: SteeringAction, isArabic: Boolean): String {
        val custom = customBindings[action]
        if (custom != null) return KeyEvent.keyCodeToString(custom)
        return when (action) {
            SteeringAction.MEDIA_NEXT -> "MEDIA_NEXT"
            SteeringAction.MEDIA_PREV -> "MEDIA_PREVIOUS"
            SteeringAction.MEDIA_PLAY_PAUSE -> "PLAY_PAUSE"
            SteeringAction.VOICE_CMD -> "VOICE_ASSIST"
            else -> if (isArabic) "غير مرتبط" else "Unbound"
        }
    }

    fun resetAll() {
        customBindings.clear()
        val edit = prefs.edit()
        SteeringAction.values().forEach { edit.remove("steer_key_${it.prefKey}") }
        edit.apply()
        learningAction = null
    }
}
