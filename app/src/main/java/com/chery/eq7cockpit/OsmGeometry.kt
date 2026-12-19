package com.chery.eq7cockpit

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

/** A road returned by Overpass with its real geometry (lat, lon pairs). */
data class OsmWay(
    val limitKmh: Int?,
    val name: String?,
    val geometry: List<Pair<Double, Double>>
)

data class OsmMatch(val way: OsmWay, val distanceM: Double)

/**
 * Pure geometry used to pick the road the car is actually on.
 * (Overpass `out center` is NOT enough: the centre of a long road can be far from the car.)
 */
object OsmGeometry {
    private const val M_PER_DEG_LAT = 110_574.0
    private const val M_PER_DEG_LON_EQ = 111_320.0

    data class SegmentHit(val distanceM: Double, val bearingDeg: Double)

    /** Closest distance (metres) from a point to a polyline plus the bearing of the closest segment. */
    fun nearestOnPolyline(lat: Double, lon: Double, pts: List<Pair<Double, Double>>): SegmentHit? {
        if (pts.isEmpty()) return null
        val kx = M_PER_DEG_LON_EQ * cos(Math.toRadians(lat))
        val ky = M_PER_DEG_LAT
        if (pts.size == 1) {
            val dx = (pts[0].second - lon) * kx
            val dy = (pts[0].first - lat) * ky
            return SegmentHit(hypot(dx, dy), Double.NaN)
        }
        var best: SegmentHit? = null
        for (i in 0 until pts.size - 1) {
            val ax = (pts[i].second - lon) * kx
            val ay = (pts[i].first - lat) * ky
            val bx = (pts[i + 1].second - lon) * kx
            val by = (pts[i + 1].first - lat) * ky
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 <= 1e-9) 0.0 else ((-ax * dx - ay * dy) / len2).coerceIn(0.0, 1.0)
            val d = hypot(ax + t * dx, ay + t * dy)
            val current = best
            if (current == null || d < current.distanceM) {
                val bearing = (Math.toDegrees(atan2(dx, dy)) + 360.0) % 360.0
                best = SegmentHit(d, bearing)
            }
        }
        return best
    }

    /** Difference between two bearings ignoring direction of travel (0..90). */
    fun axisDiffDeg(a: Double, b: Double): Double {
        val d = abs(a - b) % 180.0
        return if (d > 90.0) 180.0 - d else d
    }

    /**
     * Picks the most likely road under the car: nearest by real geometry, with a penalty for
     * roads that cross the driving direction (side streets at junctions).
     */
    fun pickBest(
        ways: List<OsmWay>,
        lat: Double,
        lon: Double,
        headingDeg: Float?,
        maxDistM: Double = 40.0,
        headingPenaltyM: Double = 30.0,
        maxAxisDiffDeg: Double = 35.0
    ): OsmMatch? {
        var best: OsmMatch? = null
        var bestScore = Double.MAX_VALUE
        for (w in ways) {
            val hit = nearestOnPolyline(lat, lon, w.geometry) ?: continue
            if (hit.distanceM > maxDistM) continue
            var score = hit.distanceM
            if (headingDeg != null && !hit.bearingDeg.isNaN() &&
                axisDiffDeg(headingDeg.toDouble(), hit.bearingDeg) > maxAxisDiffDeg
            ) {
                score += headingPenaltyM
            }
            if (score < bestScore) {
                bestScore = score
                best = OsmMatch(w, hit.distanceM)
            }
        }
        return best
    }
}
