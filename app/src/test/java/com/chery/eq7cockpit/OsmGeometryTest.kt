package com.chery.eq7cockpit

import org.junit.Assert.*
import org.junit.Test

class OsmGeometryTest {
    // 0.001 deg lat ≈ 110.6 m ; 0.001 deg lon at lat 36 ≈ 90 m
    private val lat = 36.0
    private val lon = 44.0

    // Long east-west road passing ~10 m north of the car (long: its "centre" is ~1 km away).
    private val mainRoad = OsmWay(
        limitKmh = 100, name = "Main",
        geometry = listOf(lat + 0.00009 to lon - 0.02, lat + 0.00009 to lon + 0.02)
    )

    // Short north-south side street whose centre is only ~25 m from the car.
    private val sideStreet = OsmWay(
        limitKmh = 30, name = "Side",
        geometry = listOf(lat + 0.0001 to lon + 0.00025, lat + 0.0006 to lon + 0.00025)
    )

    @Test fun distanceToLongRoadUsesGeometryNotCentre() {
        val hit = OsmGeometry.nearestOnPolyline(lat, lon, mainRoad.geometry)!!
        assertTrue(hit.distanceM in 8.0..12.0)
        assertEquals(90.0, hit.bearingDeg, 0.5) // east
    }

    @Test fun picksNearestRealRoad() {
        val m = OsmGeometry.pickBest(listOf(sideStreet, mainRoad), lat, lon, null)!!
        // Main road is ~10 m away, side street ~22 m away
        assertEquals("Main", m.way.name)
        assertEquals(100, m.way.limitKmh)
    }

    @Test fun headingPenalisesCrossingRoad() {
        // A crossing road that is slightly closer than the road we drive on
        val crossing = OsmWay(50, "Cross", listOf(lat - 0.001 to lon + 0.00005, lat + 0.001 to lon + 0.00005))
        val driving = OsmWay(90, "Drive", listOf(lat + 0.00018 to lon - 0.01, lat + 0.00018 to lon + 0.01))
        val noHeading = OsmGeometry.pickBest(listOf(crossing, driving), lat, lon, null)!!
        assertEquals("Cross", noHeading.way.name)
        val east = OsmGeometry.pickBest(listOf(crossing, driving), lat, lon, 90f)!!
        assertEquals("Drive", east.way.name)
    }

    @Test fun nearestRoadWithoutLimitIsNotSkipped() {
        // The road we are on has no maxspeed tag; a farther parallel road does.
        val untagged = OsmWay(null, "Mine", listOf(lat + 0.00005 to lon - 0.01, lat + 0.00005 to lon + 0.01))
        val parallel = OsmWay(60, "Parallel", listOf(lat + 0.00030 to lon - 0.01, lat + 0.00030 to lon + 0.01))
        val m = OsmGeometry.pickBest(listOf(parallel, untagged), lat, lon, null)!!
        assertEquals("Mine", m.way.name)
        assertNull(m.way.limitKmh)
    }

    @Test fun farRoadsAreIgnored() {
        val far = OsmWay(60, "Far", listOf(lat + 0.01 to lon - 0.01, lat + 0.01 to lon + 0.01))
        assertNull(OsmGeometry.pickBest(listOf(far), lat, lon, null))
        assertNull(OsmGeometry.pickBest(emptyList(), lat, lon, null))
    }

    @Test fun axisDiffIgnoresDirection() {
        assertEquals(0.0, OsmGeometry.axisDiffDeg(90.0, 270.0), 0.001)
        assertEquals(10.0, OsmGeometry.axisDiffDeg(5.0, 175.0), 0.001)
        assertEquals(90.0, OsmGeometry.axisDiffDeg(0.0, 90.0), 0.001)
    }

    @Test fun overspeedToleranceAndHysteresis() {
        assertFalse(Overspeed.isOver(83, 80))        // within tolerance
        assertTrue(Overspeed.isOver(84, 80))         // beyond tolerance
        assertTrue(Overspeed.isOver(82, 80, true))   // stays over until back to the limit
        assertFalse(Overspeed.isOver(80, 80, true))
        assertFalse(Overspeed.isOver(null, 80))
        assertFalse(Overspeed.isOver(120, null))
    }

    @Test fun movingLock() {
        assertTrue(Safety.isMoving(5, false))
        assertFalse(Safety.isMoving(4, false))
        assertFalse(Safety.isMoving(null, false)) // unknown speed never locks
        assertFalse(Safety.isMoving(100, true))   // simulation never locks
    }
}
