package com.chery.eq7cockpit

import android.location.Location
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.roundToInt

data class Telemetry(
    val speed: Int? = null,
    val soc: Int? = null,
    val range: Int? = null,
    val power: Int? = null,
    val gear: String? = null,
    val outsideTempC: Int? = null,
    val tires: List<Float?> = List(4) { null },
    val source: String = "--",
    val vhalTsrLimit: Int? = null
)

data class AdasState(
    val ldwLeft: Boolean = false,
    val ldwRight: Boolean = false,
    val lkaActive: Boolean = false,
    val bsdLeft: Boolean = false,
    val bsdRight: Boolean = false,
    val accActive: Boolean = false,
    val accSetSpeed: Int = 90,
    val followBars: Int = 2,
    val fcwWarning: Boolean = false,
    val leadCarDistanceM: Int? = null,
    val previewMode: Boolean = true,
    val vhalHintsCount: Int = 0
)

/** GPS course is only meaningful while actually moving. */
fun headingOf(l: Location): Float? =
    if (l.hasBearing() && l.hasSpeed() && l.speed >= 3f) l.bearing else null

fun fresh(l: Location) = SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos <= 3_000_000_000L

fun readTelemetry(p: CarProbe, loc: Location?, mode: Int): Telemetry {
    if (mode == 2) return Telemetry(
        speed = 64,
        soc = 76,
        range = 310,
        power = 18,
        gear = "D",
        outsideTempC = 28,
        tires = listOf(2.4f, 2.4f, 2.3f, 2.3f),
        source = "محاكاة",
        vhalTsrLimit = null
    )
    fun f(id: Int, area: Int = 0) = p.value(id, Float::class.javaObjectType, area) as? Float
    val car = f(0x11600207)?.let { abs(Units.msToKmh(it)) }
    val gps = if (mode == 0) loc?.takeIf { fresh(it) && it.hasSpeed() }?.let { Units.msToKmh(it.speed) } else null
    val level = f(0x11600309)
    val capacity = f(0x11600106)
    val gear = when (p.value(0x11400400, Int::class.javaObjectType) as? Int) {
        4 -> "P"; 2 -> "R"; 1 -> "N"; 8 -> "D"; else -> null
    }
    val temp = f(0x11600703)?.roundToInt()
    return Telemetry(
        speed = (car ?: gps)?.roundToInt(),
        soc = if (level != null && capacity != null) Units.batteryPercent(level, capacity)?.roundToInt() else null,
        range = f(0x11600308)?.let { Units.mToKm(it).roundToInt() },
        power = f(0x1160030C)?.let { Units.mwToKw(it).roundToInt() },
        gear = gear,
        outsideTempC = temp,
        tires = listOf(1, 2, 4, 8).map { a -> f(0x17600309, a)?.let { (Units.kpaToBar(it) * 10).roundToInt() / 10f } },
        source = if (car != null) "السيارة" else if (gps != null) "GPS" else "--",
        vhalTsrLimit = p.readTsrSpeedLimit()
    )
}
