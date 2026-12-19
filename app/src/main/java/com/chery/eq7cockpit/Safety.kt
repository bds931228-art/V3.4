package com.chery.eq7cockpit

import kotlin.math.*

object Units {
    fun msToKmh(v: Float) = v * 3.6f
    fun batteryPercent(levelWh: Float, capacityWh: Float): Float? =
        if (capacityWh > 0f && levelWh >= 0f) (levelWh / capacityWh * 100f).coerceAtMost(100f) else null
    fun mwToKw(v: Float) = v / 1_000_000f
    fun mToKm(v: Float) = v / 1000f
    fun kpaToBar(v: Float) = v / 100f
}

object Safety {
    const val PARK = 4
    const val MAX_AGE_MS = 3000L

    /** Speed (km/h) from which configuration screens are locked for the driver. */
    const val MOVING_KMH = 5

    /** Strict gate (real Park + real 0 speed + fresh data). Reserved for any future actuation. */
    fun canOpen(gear: Int?, speed: Float?, gearAge: Long, speedAge: Long, simulated: Boolean) =
        !simulated && gear == PARK && speed == 0f &&
            gearAge in 0..MAX_AGE_MS && speedAge in 0..MAX_AGE_MS

    /**
     * True when the car is really moving. Unknown speed does NOT lock (many head units do not
     * expose gear/speed), and simulation never locks.
     */
    fun isMoving(speedKmh: Int?, simulated: Boolean): Boolean =
        !simulated && speedKmh != null && speedKmh >= MOVING_KMH
}

object Overspeed {
    /** Small tolerance so speedometer/GPS rounding does not trigger warnings. */
    const val TOLERANCE_KMH = 3

    /** With hysteresis: once over, stay over until speed drops back to the limit itself. */
    fun isOver(speed: Int?, limit: Int?, wasOver: Boolean = false): Boolean {
        if (speed == null || limit == null) return false
        return if (wasOver) speed > limit else speed > limit + TOLERANCE_KMH
    }
}

object SpeedLimitParser {
    private val numRegex = Regex("^(\\d{1,3})")

    /** Parses OpenStreetMap maxspeed tag into km/h (supports mph and common urban/rural aliases). */
    fun parseMaxSpeed(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim().lowercase()
        if (s == "none" || s == "signals" || s == "variable") return null
        if (s.endsWith(":urban") || s == "urban") return 50
        if (s.endsWith(":rural") || s == "rural") return 90
        if (s.endsWith(":motorway") || s == "motorway") return 120
        val num = numRegex.find(s)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        if (num <= 0 || num > 220) return null
        return if (s.contains("mph")) (num * 1.60934).roundToInt() else num
    }
}

object GeoMath {
    private const val EARTH_RADIUS_KM = 6371.0
    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        return 2 * EARTH_RADIUS_KM * asin(min(1.0, sqrt(a)))
    }
}

sealed class VoiceCommand {
    data class OpenTab(val tabIndex: Int) : VoiceCommand()
    data class Media(val action: String) : VoiceCommand()
    data class SetSpeedLimit(val kmh: Int) : VoiceCommand()
    object EnterPip : VoiceCommand()
    object ToggleTheme : VoiceCommand()
    object Unknown : VoiceCommand()
}

object VoiceCommandParser {
    private val digitsRegex = Regex("(\\d{2,3})")

    fun parse(raw: String): VoiceCommand {
        val t = raw.trim().lowercase()
        if (t.isBlank()) return VoiceCommand.Unknown
        if (t.contains("سرعة") || t.contains("حد") || t.contains("speed limit") || t.contains("limit")) {
            val n = digitsRegex.find(t)?.groupValues?.get(1)?.toIntOrNull()
            if (n != null && n in 20..180) return VoiceCommand.SetSpeedLimit(n)
        }
        return when {
            t.contains("رئيس") || t.contains("home") -> VoiceCommand.OpenTab(0)
            t.contains("تحكم") || t.contains("تكييف") || t.contains("control") -> VoiceCommand.OpenTab(1)
            t.contains("حارة") || t.contains("حارات") || t.contains("ذاتي") || t.contains("adas") || t.contains("lane") -> VoiceCommand.OpenTab(2)
            t.contains("كاميرا") || t.contains("خلفي") || t.contains("360") || t.contains("camera") -> VoiceCommand.OpenTab(3)
            t.contains("فحص") || t.contains("إطار") || t.contains("اطار") || t.contains("tpms") || t.contains("diag") -> VoiceCommand.OpenTab(4)
            t.contains("خريط") || t.contains("ملاح") || t.contains("map") || t.contains("nav") -> VoiceCommand.OpenTab(5)
            t.contains("طاق") || t.contains("بطاري") || t.contains("energy") || t.contains("battery") -> VoiceCommand.OpenTab(6)
            t.contains("رحل") || t.contains("سجل") || t.contains("trip") -> VoiceCommand.OpenTab(7)
            t.contains("إعداد") || t.contains("اعداد") || t.contains("settings") -> VoiceCommand.OpenTab(8)
            t.contains("تال") || t.contains("next") -> VoiceCommand.Media("next")
            t.contains("سابق") || t.contains("prev") -> VoiceCommand.Media("prev")
            t.contains("توقف") || t.contains("ايقاف") || t.contains("أوقف") || t.contains("pause") || t.contains("stop") -> VoiceCommand.Media("pause")
            t.contains("تشغيل") || t.contains("شغل") || t.contains("play") -> VoiceCommand.Media("play")
            t.contains("عائم") || t.contains("مصغر") || t.contains("pip") || t.contains("hud") -> VoiceCommand.EnterPip
            t.contains("ليلي") || t.contains("نهار") || t.contains("theme") || t.contains("dark") || t.contains("light") -> VoiceCommand.ToggleTheme
            else -> VoiceCommand.Unknown
        }
    }
}
