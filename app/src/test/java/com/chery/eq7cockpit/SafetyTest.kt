package com.chery.eq7cockpit

import org.junit.Assert.*
import org.junit.Test

class SafetyTest {
    @Test fun units() {
        assertEquals(36f, Units.msToKmh(10f), 0.01f)
        assertEquals(50f, Units.batteryPercent(30000f, 60000f)!!, 0.01f)
        assertNull(Units.batteryPercent(1f, 0f))
        assertEquals(2f, Units.mwToKw(2_000_000f), 0.01f)
        assertEquals(1.5f, Units.mToKm(1500f), 0.01f)
        assertEquals(2.4f, Units.kpaToBar(240f), 0.01f)
    }

    @Test fun openRules() {
        assertTrue(Safety.canOpen(4, 0f, 100, 100, false))
        assertFalse(Safety.canOpen(8, 0f, 100, 100, false))
        assertFalse(Safety.canOpen(4, 1f, 100, 100, false))
        assertFalse(Safety.canOpen(4, null, 100, 100, false))
        assertFalse(Safety.canOpen(4, 0f, 3001, 100, false))
        assertFalse(Safety.canOpen(4, 0f, 100, 100, true))
    }

    @Test fun speedLimitParser() {
        assertEquals(80, SpeedLimitParser.parseMaxSpeed("80"))
        assertEquals(100, SpeedLimitParser.parseMaxSpeed("100 km/h"))
        assertEquals(97, SpeedLimitParser.parseMaxSpeed("60 mph"))
        assertEquals(50, SpeedLimitParser.parseMaxSpeed("IQ:urban"))
        assertEquals(90, SpeedLimitParser.parseMaxSpeed("rural"))
        assertEquals(120, SpeedLimitParser.parseMaxSpeed("motorway"))
        assertNull(SpeedLimitParser.parseMaxSpeed("none"))
        assertNull(SpeedLimitParser.parseMaxSpeed("signals"))
        assertNull(SpeedLimitParser.parseMaxSpeed("   "))
        assertNull(SpeedLimitParser.parseMaxSpeed("250"))
    }

    @Test fun geoHaversine() {
        val zero = GeoMath.haversineKm(36.1911, 44.0092, 36.1911, 44.0092)
        assertEquals(0.0, zero, 0.0001)
        // Roughly 1 degree latitude ~= 111.19 km
        val oneDeg = GeoMath.haversineKm(36.0, 44.0, 37.0, 44.0)
        assertTrue(oneDeg in 110.5..112.0)
    }

    @Test fun voiceCommandParser() {
        assertEquals(VoiceCommand.OpenTab(2), VoiceCommandParser.parse("افتح القيادة شبه الذاتية"))
        assertEquals(VoiceCommand.OpenTab(5), VoiceCommandParser.parse("open map"))
        assertEquals(VoiceCommand.OpenTab(7), VoiceCommandParser.parse("الرحلات"))
        assertEquals(VoiceCommand.SetSpeedLimit(100), VoiceCommandParser.parse("غير حد السرعة إلى 100"))
        assertEquals(VoiceCommand.SetSpeedLimit(60), VoiceCommandParser.parse("speed limit 60"))
        assertEquals(VoiceCommand.Media("next"), VoiceCommandParser.parse("المقطع التالي"))
        assertEquals(VoiceCommand.Media("pause"), VoiceCommandParser.parse("pause"))
        assertEquals(VoiceCommand.EnterPip, VoiceCommandParser.parse("وضع نافذة مصغر"))
        assertEquals(VoiceCommand.ToggleTheme, VoiceCommandParser.parse("الوضع الليلي"))
        assertEquals(VoiceCommand.Unknown, VoiceCommandParser.parse("hello world xyz"))
    }

    @Test fun tripCsvFormatter() {
        val rec = TripRecord(
            id = 1L,
            startMs = 1_700_000_000_000L,
            endMs = 1_700_000_600_000L,
            distanceKm = 12.34,
            maxSpeedKmh = 95,
            avgSpeedKmh = 52,
            startSoc = 80,
            endSoc = 75,
            isSimulated = false,
            note = "Test \"quoted\""
        )
        val csv = TripCsvFormatter.format(listOf(rec))
        assertTrue(csv.startsWith("\uFEFFid,start_time"))
        assertTrue(csv.contains("12.34"))
        assertTrue(csv.contains("\"Test \"\"quoted\"\"\""))
    }
}
