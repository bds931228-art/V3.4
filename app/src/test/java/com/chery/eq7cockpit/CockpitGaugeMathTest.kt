package com.chery.eq7cockpit

import org.junit.Assert.assertEquals
import org.junit.Test

class CockpitGaugeMathTest {
    @Test fun clampAndRatio() {
        assertEquals(0, CockpitGaugeMath.clampSpeed(-15))
        assertEquals(180, CockpitGaugeMath.clampSpeed(240))
        assertEquals(0.5f, CockpitGaugeMath.speedRatio(90f), 0.001f)
    }

    @Test fun needleAngles() {
        assertEquals(135f, CockpitGaugeMath.needleAngleDeg(0f), 0.01f)
        assertEquals(270f, CockpitGaugeMath.needleAngleDeg(90f), 0.01f)
        assertEquals(405f, CockpitGaugeMath.needleAngleDeg(180f), 0.01f)
    }

    @Test fun reactiveBands() {
        assertEquals(0, CockpitGaugeMath.speedBandIndex(0f, false))
        assertEquals(1, CockpitGaugeMath.speedBandIndex(35f, false))
        assertEquals(2, CockpitGaugeMath.speedBandIndex(70f, false))
        assertEquals(3, CockpitGaugeMath.speedBandIndex(110f, false))
        assertEquals(4, CockpitGaugeMath.speedBandIndex(135f, false))
        assertEquals(4, CockpitGaugeMath.speedBandIndex(50f, true))
    }

    @Test fun scaleAndClimateHelpers() {
        assertEquals(UiScaleMode.LARGE, UiScaleMode.fromKey("unknown"))
        assertEquals(UiScaleMode.XLARGE, UiScaleMode.fromKey("xlarge"))
        assertEquals(-1, CockpitGaugeMath.climateTempBand(18.5f))
        assertEquals(0, CockpitGaugeMath.climateTempBand(22.0f))
        assertEquals(1, CockpitGaugeMath.climateTempBand(26.5f))
        assertEquals("face", CockpitGaugeMath.normalizeAirflowMode("invalid"))
        assertEquals("defrost_feet", CockpitGaugeMath.normalizeAirflowMode("defrost_feet"))
    }
}
