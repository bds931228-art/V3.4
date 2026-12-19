package com.chery.eq7cockpit

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object CockpitPalette {
    val BgDark = Color(0xFF060D15)
    val BgMid = Color(0xFF0B1A2A)
    val GlassTop = Color(0xCC122638)
    val GlassBottom = Color(0xCC0A1623)
    val GlassBorder = Color(0x5529CFFF)
    val GlassBorderSoft = Color(0x337EC8E3)
    val Cyan = Color(0xFF1ED6FF)
    val CyanSoft = Color(0x331ED6FF)
    val Emerald = Color(0xFF22E58B)
    val EmeraldSoft = Color(0x3322E58B)
    val Amber = Color(0xFFFFB74D)
    val Red = Color(0xFFFF4D4F)
    val TextPrimary = Color(0xFFF2F9FF)
    val TextMuted = Color(0xFF8EAAC0)
    val LightBg = Color(0xFFEAF1F7)
    val LightGlassTop = Color(0xF0FFFFFF)
    val LightGlassBottom = Color(0xE0F2F7FC)
    val LightBorder = Color(0x330B5F7A)
    val LightText = Color(0xFF0F2130)
    val LightMuted = Color(0xFF536D82)
}

@Immutable
data class CockpitThemeColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val border: Color,
    val borderSoft: Color,
    val text: Color,
    val muted: Color,
    val cyan: Color,
    val emerald: Color,
    val amber: Color,
    val red: Color
) {
    companion object {
        fun of(dark: Boolean) = if (dark) CockpitThemeColors(
            isDark = true,
            bgTop = CockpitPalette.BgMid,
            bgBottom = CockpitPalette.BgDark,
            glassTop = CockpitPalette.GlassTop,
            glassBottom = CockpitPalette.GlassBottom,
            border = CockpitPalette.GlassBorder,
            borderSoft = CockpitPalette.GlassBorderSoft,
            text = CockpitPalette.TextPrimary,
            muted = CockpitPalette.TextMuted,
            cyan = CockpitPalette.Cyan,
            emerald = CockpitPalette.Emerald,
            amber = CockpitPalette.Amber,
            red = CockpitPalette.Red
        ) else CockpitThemeColors(
            isDark = false,
            bgTop = CockpitPalette.LightBg,
            bgBottom = Color(0xFFD6E4F0),
            glassTop = CockpitPalette.LightGlassTop,
            glassBottom = CockpitPalette.LightGlassBottom,
            border = CockpitPalette.LightBorder,
            borderSoft = Color(0x220B5F7A),
            text = CockpitPalette.LightText,
            muted = CockpitPalette.LightMuted,
            cyan = Color(0xFF0088B8),
            emerald = Color(0xFF0E9F6E),
            amber = Color(0xFFD97706),
            red = Color(0xFFDC2626)
        )
    }
}

enum class UiScaleMode(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val percentLabel: String,
    val textFactor: Float,
    val iconFactor: Float,
    val spaceFactor: Float
) {
    MEDIUM("medium", "متوسط", "Medium", "100%", 1.00f, 1.00f, 1.00f),
    LARGE("large", "كبير", "Large", "118%", 1.18f, 1.24f, 1.10f),
    XLARGE("xlarge", "كبير جداً", "Extra Large", "134%", 1.34f, 1.40f, 1.18f);

    companion object {
        fun fromKey(key: String?): UiScaleMode =
            values().firstOrNull { it.key == key } ?: LARGE
    }
}

val LocalUiScale = staticCompositionLocalOf { UiScaleMode.LARGE }

@Composable
fun ssp(base: Float): TextUnit = (base * LocalUiScale.current.textFactor).sp

@Composable
fun ssp(base: Int): TextUnit = (base.toFloat() * LocalUiScale.current.textFactor).sp

@Composable
fun sdp(base: Float): Dp = (base * LocalUiScale.current.spaceFactor).dp

@Composable
fun sdp(base: Int): Dp = (base.toFloat() * LocalUiScale.current.spaceFactor).dp

@Composable
fun idp(base: Float): Dp = (base * LocalUiScale.current.iconFactor).dp

@Composable
fun idp(base: Int): Dp = (base.toFloat() * LocalUiScale.current.iconFactor).dp

/** Pure helper functions testable via JUnit. */
object CockpitGaugeMath {
    const val DEFAULT_MAX_SPEED_KMH = 180

    fun clampSpeed(speedKmh: Int, maxSpeedKmh: Int = DEFAULT_MAX_SPEED_KMH): Int =
        speedKmh.coerceIn(0, maxSpeedKmh)

    fun speedRatio(speedKmh: Float, maxSpeedKmh: Int = DEFAULT_MAX_SPEED_KMH): Float =
        (speedKmh / maxSpeedKmh.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    /** 135° bottom-left (0 km/h) to 405° bottom-right (180 km/h), sweeping 270° clockwise. */
    fun needleAngleDeg(speedKmh: Float, maxSpeedKmh: Int = DEFAULT_MAX_SPEED_KMH): Float =
        135f + 270f * speedRatio(speedKmh, maxSpeedKmh)

    /**
     * Reactive lighting band:
     * 0 = Idle (cyan), 1 = Eco/City (emerald),
     * 2 = Cruise (bright cyan), 3 = Fast (amber), 4 = High/Overspeed (pulsing red)
     */
    fun speedBandIndex(speedKmh: Float, overspeed: Boolean): Int = when {
        overspeed || speedKmh > 120f -> 4
        speedKmh > 95f -> 3
        speedKmh > 55f -> 2
        speedKmh > 5f -> 1
        else -> 0
    }

    fun climateTempBand(tempC: Float): Int = when {
        tempC <= 20.0f -> -1
        tempC >= 25.0f -> 1
        else -> 0
    }

    fun normalizeAirflowMode(mode: String?): String = when (mode) {
        "face", "face_feet", "feet", "defrost_feet" -> mode
        else -> "face"
    }
}

fun speedReactiveColor(
    speedKmh: Float,
    speedLimitKmh: Int,
    overspeed: Boolean,
    colors: CockpitThemeColors
): Color {
    if (overspeed) return colors.red
    val s = speedKmh.coerceAtLeast(0f)
    val base = when {
        s <= 8f -> colors.cyan
        s <= 45f -> lerp(colors.cyan, colors.emerald, ((s - 8f) / 37f).coerceIn(0f, 1f))
        s <= 75f -> lerp(colors.emerald, colors.cyan, ((s - 45f) / 30f).coerceIn(0f, 1f))
        s <= 115f -> lerp(colors.cyan, colors.amber, ((s - 75f) / 40f).coerceIn(0f, 1f))
        s <= 145f -> lerp(colors.amber, colors.red, ((s - 115f) / 30f).coerceIn(0f, 1f))
        else -> colors.red
    }
    return if (speedLimitKmh > 0 && s > speedLimitKmh) {
        lerp(base, colors.red, ((s - speedLimitKmh) / 15f).coerceIn(0.35f, 1f))
    } else {
        base
    }
}

fun climateAccentColor(tempC: Float, colors: CockpitThemeColors): Color = when {
    tempC <= 18.5f -> colors.cyan
    tempC <= 22.0f -> lerp(colors.cyan, colors.emerald, ((tempC - 18.5f) / 3.5f).coerceIn(0f, 1f))
    tempC <= 25.5f -> lerp(colors.emerald, colors.amber, ((tempC - 22.0f) / 3.5f).coerceIn(0f, 1f))
    else -> lerp(colors.amber, colors.red, ((tempC - 25.5f) / 4.5f).coerceIn(0f, 1f))
}

@Immutable
data class UiTripRecord(
    val id: String,
    val dateLabel: String,
    val routeTitle: String,
    val distanceKm: Float,
    val durationMin: Int,
    val avgSpeed: Int,
    val maxSpeed: Int,
    val efficiencyKwh: Float,
    val speedSeries: List<Float>,
    val powerSeries: List<Float>
)

@Immutable
data class UiKeyBinding(
    val id: String,
    val buttonLabelAr: String,
    val buttonLabelEn: String,
    val keyCode: Int,
    val actionId: String
)

@Immutable
data class CockpitUiState(
    val isArabic: Boolean = true,
    val themeMode: String = "dark",
    val uiScaleMode: UiScaleMode = UiScaleMode.LARGE,
    val settingsSubTab: Int = 0,
    val dataSource: String = "demo",
    val isDark: Boolean = true,
    val showSplash: Boolean = true,
    val selectedTab: Int = 0,
    val speedKmh: Int = 0,
    val speedLimitKmh: Int = 80,
    val speedLimitSource: String = "OSM",
    val manualLimitKmh: Int = 80,
    val overspeedEnabled: Boolean = true,
    val overspeedToleranceKmh: Int = 5,
    val overspeedSnoozedUntilMs: Long = 0L,
    val gear: String = "P",
    val driveMode: String = "ECO",
    val socPercent: Int = 84,
    val rangeKm: Int = 412,
    val batteryTempC: Int = 28,
    val outsideTempC: Int = 24,
    val coolantTempC: Int = 34,
    val voltage12v: Float = 13.8f,
    val powerKw: Float = 14.2f,
    val sohPercent: Int = 97,
    val chargeLimitPercent: Int = 80,
    val acPowerOn: Boolean = true,
    val acCompressorOn: Boolean = true,
    val acAutoMode: Boolean = true,
    val acSyncOn: Boolean = true,
    val acEcoMode: Boolean = false,
    val acAirflowMode: String = "face",
    val acLeftTemp: Float = 22.0f,
    val acRightTemp: Float = 22.0f,
    val seatHeatOn: Boolean = false,
    val seatHeatLeftLevel: Int = 0,
    val seatHeatRightLevel: Int = 0,
    val seatVentLeftLevel: Int = 0,
    val seatVentRightLevel: Int = 0,
    val steeringHeatOn: Boolean = false,
    val rearVentsOn: Boolean = true,
    val ionizerOn: Boolean = true,
    val fanLevel: Int = 2,
    val recircOn: Boolean = true,
    val defrostFrontOn: Boolean = false,
    val defrostRearOn: Boolean = false,
    val doorsLocked: Boolean = true,
    val lightsAuto: Boolean = true,
    val wifiConnected: Boolean = true,
    val networkLabel: String = "5G",
    val clockText: String = "14:32",
    val vhalConnected: Boolean = false,
    val vhalPropertyCount: Int = 0,
    val adasPropertyCount: Int = 0,
    val vhalStatusText: String = "لم يبدأ",
    val telemetrySource: String = "محاكاة",
    val liveSpeedAvailable: Boolean = false,
    val liveSocAvailable: Boolean = false,
    val liveRangeAvailable: Boolean = false,
    val liveGearAvailable: Boolean = false,
    val liveOutsideTempAvailable: Boolean = false,
    val livePowerAvailable: Boolean = false,
    val liveTiresAvailable: Boolean = false,
    val liveTsrLimitKmh: Int? = null,
    val missingPermissionsCount: Int = 0,
    val probeLog: List<String> = emptyList(),
    val tiresBar: List<Float> = listOf(2.4f, 2.4f, 2.3f, 2.4f),
    val tiresTemp: List<Int> = listOf(31, 31, 30, 31),
    val adasStates: Map<String, Boolean> = mapOf(
        "LKA" to true, "ACC" to true, "BSD" to true,
        "AEB" to true, "TSR" to true, "FCW" to true
    ),
    val mediaSource: String = "Bluetooth",
    val mediaTitle: String = "طريق السفر",
    val mediaArtist: String = "موسيقى هادئة للقيادة",
    val mediaPlaying: Boolean = false,
    val mediaProgress: Float = 0.36f,
    val mediaShuffle: Boolean = false,
    val mediaRepeat: Boolean = false,
    val mediaVolume: Float = 0.65f,
    val showVoiceOverlay: Boolean = false,
    val voiceStatusText: String = "جارِ الاستماع…",
    val voiceTranscript: String = "«ابحث عن أقرب محطة شحن سريع»",
    val showInAppHud: Boolean = false,
    val hudOverlayEnabled: Boolean = false,
    val autoStartEnabled: Boolean = true,
    val voiceAlertsEnabled: Boolean = true,
    val lockWhileDriving: Boolean = false,
    val tripRecording: Boolean = false,
    val autoRecordTrips: Boolean = true,
    val currentTripDistKm: Float = 18.4f,
    val currentTripMin: Int = 22,
    val currentTripAvgSpeed: Int = 50,
    val currentTripMaxSpeed: Int = 92,
    val currentTripEff: Float = 14.2f,
    val odometerKm: Int = 14280,
    val co2SavedKg: Float = 2140f,
    val trips: List<UiTripRecord> = defaultTrips(),
    val activeTripId: String = "T1",
    val keyBindings: List<UiKeyBinding> = defaultKeyBindings(),
    val learningBindingId: String? = null,
    val cameraLens: String = "360°",
    val navQuery: String = "",
    val navTurnText: String = "بعد 300 م انعطف يميناً",
    val navStreet: String = "طريق الملك فهد",
    val navEtaMin: Int = 18,
    val navRemainingKm: Float = 14.2f,
    val showEvChargers: Boolean = true,
    val showHexDialog: Boolean = false,
    val showSpeedDialog: Boolean = false,
    val statusBanner: String? = null
)

fun defaultTrips(): List<UiTripRecord> = listOf(
    UiTripRecord(
        id = "T1", dateLabel = "اليوم • 08:15", routeTitle = "المنزل ← المكتب",
        distanceKm = 18.4f, durationMin = 24, avgSpeed = 46, maxSpeed = 88, efficiencyKwh = 13.8f,
        speedSeries = listOf(0f, 32f, 54f, 68f, 88f, 72f, 45f, 62f, 40f, 0f),
        powerSeries = listOf(5f, 24f, 18f, 34f, -14f, 20f, -18f, 15f, -8f, 0f)
    ),
    UiTripRecord(
        id = "T2", dateLabel = "أمس • 17:40", routeTitle = "المكتب ← محطة الشحن",
        distanceKm = 27.6f, durationMin = 35, avgSpeed = 52, maxSpeed = 102, efficiencyKwh = 14.9f,
        speedSeries = listOf(0f, 40f, 75f, 102f, 94f, 60f, 48f, 78f, 35f, 0f),
        powerSeries = listOf(8f, 30f, 38f, 22f, -16f, 14f, 26f, -12f, -6f, 0f)
    ),
    UiTripRecord(
        id = "T3", dateLabel = "قبل يومين • 11:05", routeTitle = "جولة وسط المدينة",
        distanceKm = 12.1f, durationMin = 21, avgSpeed = 34, maxSpeed = 64, efficiencyKwh = 12.7f,
        speedSeries = listOf(0f, 25f, 42f, 64f, 52f, 30f, 48f, 55f, 20f, 0f),
        powerSeries = listOf(4f, 18f, 12f, -10f, 16f, -14f, 20f, -16f, 6f, 0f)
    )
)

fun defaultKeyBindings(): List<UiKeyBinding> = listOf(
    UiKeyBinding("voice", "زر الصوت", "Voice Button", 231, "VOICE"),
    UiKeyBinding("next", "زر التالي", "Next Track", 87, "NEXT"),
    UiKeyBinding("mute", "زر كتم الصوت", "Mute Button", 164, "HUD"),
    UiKeyBinding("menu", "زر القائمة", "Menu Button", 82, "HOME")
)

@Composable
fun GlassCard(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    accentBorder: Color? = null,
    contentPadding: PaddingValues? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedPadding = contentPadding ?: PaddingValues(sdp(12))
    val base = modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom)))
        .border(1.dp, accentBorder ?: colors.border, shape)
        .let { if (onClick != null) it.clickable { onClick() } else it }
        .padding(resolvedPadding)
    Column(modifier = base, content = content)
}

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    fontSizeBase: Float = 11.5f,
    iconSizeBase: Float = 15f,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    val bgAlpha = if (selected) 0.30f else 0.14f
    val borderAlpha = if (selected) 0.95f else 0.55f
    Row(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = bgAlpha))
            .border(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = borderAlpha), shape)
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .heightIn(min = sdp(32))
            .padding(horizontal = sdp(11), vertical = sdp(5)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sdp(5))
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(idp(iconSizeBase)))
        }
        Text(
            text = label,
            color = if (colors.isDark) colors.text else if (selected) accent else colors.text,
            fontSize = ssp(fontSizeBase),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Eq7ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    colors: CockpitThemeColors,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = sdp(4), vertical = sdp(6)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = sdp(8))) {
            Text(title, color = colors.text, fontSize = ssp(13), fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.muted, fontSize = ssp(11))
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.cyan,
                uncheckedThumbColor = colors.muted,
                uncheckedTrackColor = colors.borderSoft
            )
        )
    }
}

@Composable
fun MetallicCheryMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val chrome = Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFF9CB4C9), Color(0xFFE7F2FA), Color(0xFF566B7D)),
            start = Offset.Zero,
            end = Offset(w, h)
        )
        drawOval(
            brush = chrome,
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(w * 0.88f, h * 0.72f),
            style = Stroke(width = h * 0.11f)
        )
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.28f, h * 0.76f)
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.76f)
            moveTo(w * 0.36f, h * 0.56f)
            lineTo(w * 0.64f, h * 0.56f)
        }
        drawPath(path, brush = chrome, style = Stroke(width = h * 0.10f, cap = StrokeCap.Round))
    }
}

@Composable
fun CockpitSpeedLimitSign(
    limit: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp,
    onClick: (() -> Unit)? = null
) {
    val borderWidth = (sizeDp.value * 0.105f).coerceAtLeast(3.5f).dp
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.White)
            .border(borderWidth, Color(0xFFE53935), CircleShape)
            .let { if (onClick != null) it.clickable { onClick() } else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = limit.toString(),
            color = Color(0xFF101418),
            fontSize = (sizeDp.value * 0.34f).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Analog needle speedometer with smooth spring physics and speed-reactive ambient lighting:
 * - Outer radial aura & reactive bezel glow
 * - Inner dial lighting wash scaling with speed
 * - Multi-pass illuminated LED arc & caution band above road limit
 * - Fading comet trail wedge behind the moving needle
 * - Progressive illuminated ticks and major scale numerals
 * - Luminous tapered needle + brushed hub cap with glowing core
 * - High-speed / overspeed pulse above 120 km/h or beyond street limit
 */
@Composable
fun AnalogSpeedometerGauge(
    speedKmh: Int,
    speedLimitKmh: Int,
    isArabic: Boolean,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    overspeedActive: Boolean = false,
    maxSpeedKmh: Int = CockpitGaugeMath.DEFAULT_MAX_SPEED_KMH,
    sizeDp: Dp = 186.dp
) {
    val clampedTarget = CockpitGaugeMath.clampSpeed(speedKmh, maxSpeedKmh).toFloat()
    val animatedSpeed by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessLow
        ),
        label = "analogNeedleSpeed"
    )
    val speedRatio = CockpitGaugeMath.speedRatio(animatedSpeed, maxSpeedKmh)
    val targetReactiveColor = speedReactiveColor(animatedSpeed, speedLimitKmh, overspeedActive, colors)
    val reactiveColor by animateColorAsState(
        targetValue = targetReactiveColor,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "reactiveGlowColor"
    )

    val inf = rememberInfiniteTransition(label = "speedGlowPulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speedPulse"
    )
    val glowStrength = if (overspeedActive || animatedSpeed > 120f) {
        0.58f + 0.42f * pulse
    } else {
        0.24f + 0.58f * speedRatio
    }

    val measurer = rememberTextMeasurer()
    val numberFontSp = (sizeDp.value * 0.062f).coerceIn(7.5f, 14f).sp
    val readoutFontSp = (sizeDp.value * 0.165f).coerceIn(18f, 40f).sp
    val unitFontSp = (sizeDp.value * 0.058f).coerceIn(8f, 13f).sp
    val unitLabel = if (isArabic) "كم/س" else "km/h"

    val dialFaceInner = if (colors.isDark) Color(0xFF0A1724) else Color(0xFFF6FAFF)
    val dialFaceOuter = if (colors.isDark) Color(0xFF050C14) else Color(0xFFDCE8F4)
    val hubFill = if (colors.isDark) Color(0xFF132638) else Color(0xFF23394D)
    val tickBaseColor = if (colors.isDark) Color(0xFF47627A) else Color(0xFF8AA2B7)
    val needleCoreColor = if (colors.isDark) Color.White else Color(0xFF0F2130)
    val darkGlowBoost = if (colors.isDark) 1.0f else 0.65f

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val outerR = size.minDimension * 0.49f
            val dialR = size.minDimension * 0.44f

            // Layer 1: Speed-reactive ambient radial aura behind dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        reactiveColor.copy(alpha = (0.38f * glowStrength * darkGlowBoost).coerceIn(0f, 0.58f)),
                        reactiveColor.copy(alpha = (0.14f * glowStrength * darkGlowBoost).coerceIn(0f, 0.25f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR * 1.08f
                ),
                radius = outerR * 1.08f,
                center = center
            )

            // Layer 2: Dial face, reactive wash, and metallic bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dialFaceInner, dialFaceOuter),
                    center = Offset(cx, cy - dialR * 0.12f),
                    radius = dialR * 1.15f
                ),
                radius = dialR,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        reactiveColor.copy(alpha = (0.22f * glowStrength * darkGlowBoost).coerceIn(0f, 0.34f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = dialR * 0.92f
                ),
                radius = dialR * 0.92f,
                center = center
            )
            drawCircle(
                color = reactiveColor.copy(alpha = (0.28f * glowStrength * darkGlowBoost).coerceIn(0f, 0.42f)),
                radius = dialR,
                center = center,
                style = Stroke(width = size.minDimension * 0.036f)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(
                        reactiveColor.copy(alpha = 0.80f),
                        colors.border,
                        reactiveColor.copy(alpha = 0.55f)
                    )
                ),
                radius = dialR,
                center = center,
                style = Stroke(width = size.minDimension * 0.018f)
            )

            // Layer 3: Arc track geometry (135° to 405°, sweep 270°)
            val arcStroke = size.minDimension * 0.048f
            val arcRadius = dialR - arcStroke * 1.05f
            val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            if (speedLimitKmh in 1 until maxSpeedKmh) {
                val limitRatio = speedLimitKmh.toFloat() / maxSpeedKmh.toFloat()
                drawArc(
                    color = colors.red.copy(alpha = 0.26f),
                    startAngle = 135f + 270f * limitRatio,
                    sweepAngle = 270f * (1f - limitRatio),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke * 0.78f, cap = StrokeCap.Butt)
                )
            }

            drawArc(
                color = colors.borderSoft.copy(alpha = 0.55f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Layer 4: Multi-pass illuminated reactive progress arc
            val activeSweep = (270f * speedRatio).coerceAtLeast(1.5f)
            drawArc(
                color = reactiveColor.copy(alpha = ((0.22f * glowStrength + 0.08f) * darkGlowBoost).coerceIn(0f, 0.40f)),
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke * 2.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = reactiveColor.copy(alpha = ((0.36f * glowStrength + 0.14f) * darkGlowBoost).coerceIn(0f, 0.56f)),
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke * 1.45f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(colors.cyan.copy(alpha = 0.88f), reactiveColor),
                    start = Offset(cx - arcRadius, cy + arcRadius * 0.5f),
                    end = Offset(cx + arcRadius, cy - arcRadius * 0.4f)
                ),
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke * 0.88f, cap = StrokeCap.Round)
            )

            // Layer 5: Fading comet glow trail following behind the needle
            val needleAngleDeg = CockpitGaugeMath.needleAngleDeg(animatedSpeed, maxSpeedKmh)
            if (animatedSpeed > 1f) {
                val maxTrailDeg = (18f + 16f * speedRatio).coerceAtMost(270f * speedRatio)
                val trailSegments = 6
                val trailR = arcRadius - arcStroke * 0.82f
                val trailTopLeft = Offset(cx - trailR, cy - trailR)
                val trailSize = Size(trailR * 2f, trailR * 2f)
                for (i in 0 until trailSegments) {
                    val segSweep = maxTrailDeg / trailSegments
                    val segStart = needleAngleDeg - (i + 1) * segSweep
                    val fade = 1f - i.toFloat() / trailSegments.toFloat()
                    drawArc(
                        color = reactiveColor.copy(alpha = fade * fade * 0.26f * glowStrength * darkGlowBoost),
                        startAngle = segStart,
                        sweepAngle = segSweep,
                        useCenter = true,
                        topLeft = trailTopLeft,
                        size = trailSize
                    )
                }
            }

            // Layer 6: Progressive lit ticks & numerals
            val tickOuterR = arcRadius - arcStroke * 0.78f
            val labelR = tickOuterR - size.minDimension * 0.115f
            for (v in 0..maxSpeedKmh step 10) {
                val isMajor = v % 20 == 0
                val isLit = v <= animatedSpeed + 0.5f
                val isLimitTick = speedLimitKmh > 0 && abs(v - speedLimitKmh) <= 5
                val angRad = (135f + 270f * (v.toFloat() / maxSpeedKmh.toFloat())) * (PI / 180.0)
                val cosA = cos(angRad).toFloat()
                val sinA = sin(angRad).toFloat()

                val tickLen = if (isMajor) size.minDimension * 0.055f else size.minDimension * 0.030f
                val startPt = Offset(cx + (tickOuterR - tickLen) * cosA, cy + (tickOuterR - tickLen) * sinA)
                val endPt = Offset(cx + tickOuterR * cosA, cy + tickOuterR * sinA)
                val tickColor = when {
                    isLimitTick -> colors.red
                    isLit -> reactiveColor
                    else -> tickBaseColor
                }
                if (isLit && isMajor) {
                    drawLine(
                        color = reactiveColor.copy(alpha = 0.38f * darkGlowBoost),
                        start = startPt,
                        end = endPt,
                        strokeWidth = size.minDimension * 0.024f,
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = tickColor,
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isMajor) size.minDimension * 0.013f else size.minDimension * 0.008f,
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val labelLayout = measurer.measure(
                        text = v.toString(),
                        style = TextStyle(
                            color = when {
                                isLimitTick && v > animatedSpeed -> colors.red.copy(alpha = 0.92f)
                                isLit -> colors.text
                                else -> colors.muted.copy(alpha = 0.78f)
                            },
                            fontSize = numberFontSp,
                            fontWeight = if (isLit) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    )
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(
                            cx + labelR * cosA - labelLayout.size.width / 2f,
                            cy + labelR * sinA - labelLayout.size.height / 2f
                        )
                    )
                }
            }

            // Inner accent ring
            drawCircle(
                color = colors.borderSoft.copy(alpha = 0.45f),
                radius = dialR * 0.40f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Layer 7: Digital readout in bottom open wedge
            val speedText = measurer.measure(
                text = speedKmh.toString(),
                style = TextStyle(
                    color = if (overspeedActive) colors.red else colors.text,
                    fontSize = readoutFontSp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            val readoutY = cy + dialR * 0.33f
            drawText(
                textLayoutResult = speedText,
                topLeft = Offset(cx - speedText.size.width / 2f, readoutY - speedText.size.height / 2f)
            )
            val unitText = measurer.measure(
                text = unitLabel,
                style = TextStyle(
                    color = reactiveColor.copy(alpha = 0.95f),
                    fontSize = unitFontSp,
                    fontWeight = FontWeight.Bold
                )
            )
            drawText(
                textLayoutResult = unitText,
                topLeft = Offset(cx - unitText.size.width / 2f, readoutY + speedText.size.height * 0.50f)
            )

            // Layer 8: Luminous tapered needle
            val needleAngleRad = needleAngleDeg * (PI / 180.0)
            val nCos = cos(needleAngleRad).toFloat()
            val nSin = sin(needleAngleRad).toFloat()
            val pCos = -nSin
            val pSin = nCos

            val tipR = arcRadius - arcStroke * 0.50f
            val tailR = dialR * 0.16f
            val baseHalfW = size.minDimension * 0.022f

            val tipPt = Offset(cx + tipR * nCos, cy + tipR * nSin)
            val tailPt = Offset(cx - tailR * nCos, cy - tailR * nSin)

            drawLine(
                color = reactiveColor.copy(alpha = ((0.32f + 0.34f * glowStrength) * darkGlowBoost).coerceIn(0f, 0.74f)),
                start = tailPt,
                end = tipPt,
                strokeWidth = size.minDimension * (0.048f + 0.016f * speedRatio),
                cap = StrokeCap.Round
            )
            val needlePath = Path().apply {
                moveTo(cx - tailR * nCos + baseHalfW * 0.75f * pCos, cy - tailR * nSin + baseHalfW * 0.75f * pSin)
                lineTo(cx + tipR * nCos, cy + tipR * nSin)
                lineTo(cx - tailR * nCos - baseHalfW * 0.75f * pCos, cy - tailR * nSin - baseHalfW * 0.75f * pSin)
                close()
            }
            drawPath(
                path = needlePath,
                brush = Brush.linearGradient(
                    colors = listOf(reactiveColor, needleCoreColor),
                    start = tailPt,
                    end = tipPt
                )
            )
            drawLine(
                color = needleCoreColor.copy(alpha = 0.92f),
                start = center,
                end = Offset(cx + tipR * 0.94f * nCos, cy + tipR * 0.94f * nSin),
                strokeWidth = (size.minDimension * 0.008f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )

            // Layer 9: Center hub cap with reactive glowing core
            val hubR = dialR * 0.135f
            drawCircle(
                color = reactiveColor.copy(alpha = ((0.34f * glowStrength + 0.12f) * darkGlowBoost).coerceIn(0f, 0.65f)),
                radius = hubR * 1.50f,
                center = center
            )
            drawCircle(color = hubFill, radius = hubR, center = center)
            drawCircle(
                color = reactiveColor,
                radius = hubR,
                center = center,
                style = Stroke(width = size.minDimension * 0.014f)
            )
            drawCircle(
                color = reactiveColor.copy(alpha = 0.95f),
                radius = hubR * 0.38f,
                center = center
            )
        }
    }
}

@Composable
fun CircularBatteryGauge(
    socPercent: Int,
    rangeText: String,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp
) {
    val clamped = socPercent.coerceIn(0, 100)
    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.095f
            val inset = stroke / 2f + 4f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = colors.borderSoft,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(colors.emerald, colors.cyan, colors.emerald)),
                startAngle = 135f,
                sweepAngle = 270f * (clamped / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                color = colors.text,
                fontSize = (sizeDp.value * 0.21f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = rangeText,
                color = colors.muted,
                fontSize = (sizeDp.value * 0.095f).coerceAtLeast(8.5f).sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GearSelectorColumn(
    activeGear: String,
    colors: CockpitThemeColors,
    onSelect: (String) -> Unit
) {
    val gears = listOf("P", "R", "N", "D")
    Row(horizontalArrangement = Arrangement.spacedBy(sdp(7)), verticalAlignment = Alignment.CenterVertically) {
        gears.forEach { g ->
            val selected = activeGear.equals(g, ignoreCase = true)
            val tint = if (selected) colors.cyan else colors.muted
            Box(
                modifier = Modifier
                    .size(sdp(36))
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.cyan.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colors.cyan else colors.borderSoft,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(g) },
                contentAlignment = Alignment.Center
            ) {
                Text(g, color = tint, fontWeight = FontWeight.ExtraBold, fontSize = ssp(14))
            }
        }
    }
}

/** Animated cabin climate airflow diagram drawn on Canvas over car_topdown_3d. */
@Composable
fun CabinAirflowGraphic(
    acPowerOn: Boolean,
    fanLevel: Int,
    airflowMode: String,
    accent: Color,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "airflow")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1700 - fanLevel * 180).coerceAtLeast(650),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "flowPhase"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.car_topdown_3d),
            contentDescription = "Cabin Airflow",
            modifier = Modifier.fillMaxHeight(0.86f).fillMaxWidth(0.75f),
            contentScale = ContentScale.Fit
        )
        if (acPowerOn && fanLevel > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val alphaBase = (0.28f + fanLevel * 0.11f).coerceAtMost(0.88f)
                val strokeW = 2.8f + fanLevel * 0.7f
                val dash = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), phase * -56f)

                val showFace = airflowMode == "face" || airflowMode == "face_feet"
                val showFeet = airflowMode == "feet" || airflowMode == "face_feet" || airflowMode == "defrost_feet"
                val showDefrost = airflowMode == "defrost_feet"

                if (showDefrost) {
                    val leftP = Path().apply {
                        moveTo(cx - w * 0.12f, h * 0.25f)
                        quadraticBezierTo(cx - w * 0.18f, h * 0.14f, cx - w * 0.10f, h * 0.06f)
                    }
                    val rightP = Path().apply {
                        moveTo(cx + w * 0.12f, h * 0.25f)
                        quadraticBezierTo(cx + w * 0.18f, h * 0.14f, cx + w * 0.10f, h * 0.06f)
                    }
                    drawPath(leftP, accent.copy(alpha = alphaBase), style = Stroke(strokeW, cap = StrokeCap.Round, pathEffect = dash))
                    drawPath(rightP, accent.copy(alpha = alphaBase), style = Stroke(strokeW, cap = StrokeCap.Round, pathEffect = dash))
                }
                if (showFace) {
                    for (side in listOf(-1f, 1f)) {
                        val p = Path().apply {
                            moveTo(cx + side * w * 0.09f, h * 0.34f)
                            quadraticBezierTo(cx + side * w * 0.24f, h * 0.44f, cx + side * w * 0.18f, h * 0.59f)
                        }
                        drawPath(p, accent.copy(alpha = alphaBase), style = Stroke(strokeW, cap = StrokeCap.Round, pathEffect = dash))
                    }
                }
                if (showFeet) {
                    for (side in listOf(-1f, 1f)) {
                        val p = Path().apply {
                            moveTo(cx + side * w * 0.07f, h * 0.44f)
                            quadraticBezierTo(cx + side * w * 0.12f, h * 0.62f, cx + side * w * 0.08f, h * 0.80f)
                        }
                        drawPath(p, colors.emerald.copy(alpha = alphaBase * 0.9f), style = Stroke(strokeW, cap = StrokeCap.Round, pathEffect = dash))
                    }
                }
            }
        }
    }
}

@Composable
fun SmoothAreaLineChart(
    values: List<Float>,
    lineColor: Color,
    secondaryValues: List<Float>? = null,
    secondaryColor: Color = Color(0xFF22E58B),
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val all = if (secondaryValues != null) values + secondaryValues else values
        val minV = all.minOrNull() ?: 0f
        val maxV = (all.maxOrNull() ?: 1f).coerceAtLeast(minV + 1f)
        val span = maxV - minV

        for (i in 0..3) {
            val y = size.height * (i / 3f)
            drawLine(colors.borderSoft, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        fun drawSeries(series: List<Float>, strokeColor: Color, fillArea: Boolean) {
            val stepX = size.width / (series.size - 1).coerceAtLeast(1)
            val pts = series.mapIndexed { idx, v ->
                Offset(idx * stepX, size.height - ((v - minV) / span) * (size.height * 0.88f) - size.height * 0.06f)
            }
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            if (fillArea) {
                val fill = Path().apply {
                    addPath(path)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    fill,
                    Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.35f), Color.Transparent))
                )
            }
            drawPath(path, strokeColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
        }

        drawSeries(values, lineColor, fillArea = true)
        if (!secondaryValues.isNullOrEmpty() && secondaryValues.size >= 2) {
            drawSeries(secondaryValues, secondaryColor, fillArea = false)
        }
    }
}

@Composable
fun EnergyDonutChart(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.2f
        val inset = stroke / 2f + 2f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        var start = -90f
        segments.forEach { (value, color) ->
            val sweep = 360f * (value / total)
            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Butt)
            )
            start += sweep
        }
    }
}

@Composable
fun WeeklyBarChart(
    bars: List<Pair<String, Float>>,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val maxV = (bars.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(sdp(8))) {
        bars.forEach { (day, value) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(day, color = colors.muted, fontSize = ssp(11.5f), modifier = Modifier.width(sdp(54)), maxLines = 1)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(sdp(10))
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.borderSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((value / maxV).coerceIn(0.05f, 1f))
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(colors.emerald, colors.cyan)))
                    )
                }
                Text(
                    "${value.toInt()} كم",
                    color = colors.text,
                    fontSize = ssp(11),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(sdp(54)),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RoadCoverArt(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.media_cover_road),
        contentDescription = "Album Cover",
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun SteeringWheelGraphic(
    highlightedId: String?,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.40f

        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF475B6D), Color(0xFF1A2835), Color(0xFF3E5366))),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.18f)
        )
        val spokeColor = Color(0xFF2B3D4E)
        drawLine(spokeColor, Offset(cx - r * 0.92f, cy), Offset(cx + r * 0.92f, cy), strokeWidth = r * 0.24f, cap = StrokeCap.Round)
        drawLine(spokeColor, Offset(cx, cy + r * 0.12f), Offset(cx, cy + r * 0.92f), strokeWidth = r * 0.24f, cap = StrokeCap.Round)

        val leftGlow = highlightedId == "voice" || highlightedId == "next"
        drawRoundRect(
            color = if (leftGlow) colors.cyan.copy(alpha = 0.45f) else Color(0xFF122333),
            topLeft = Offset(cx - r * 0.72f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = if (leftGlow) colors.cyan else colors.border,
            topLeft = Offset(cx - r * 0.72f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )

        val rightGlow = highlightedId == "mute" || highlightedId == "menu"
        drawRoundRect(
            color = if (rightGlow) colors.emerald.copy(alpha = 0.45f) else Color(0xFF122333),
            topLeft = Offset(cx + r * 0.36f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = if (rightGlow) colors.emerald else colors.border,
            topLeft = Offset(cx + r * 0.36f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )

        drawCircle(Color(0xFF0E1B28), radius = r * 0.30f, center = Offset(cx, cy))
        drawCircle(colors.cyan.copy(alpha = 0.7f), radius = r * 0.30f, center = Offset(cx, cy), style = Stroke(3f))
    }
}

@Composable
fun AdasRoadCanvas(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val labelFont = ssp(11)
    val inf = rememberInfiniteTransition(label = "radar")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val vx = w / 2f
        val vy = h * 0.08f

        drawLine(colors.cyan.copy(alpha = 0.4f), Offset(vx - w * 0.10f, vy), Offset(w * 0.02f, h), strokeWidth = 3f)
        drawLine(colors.cyan.copy(alpha = 0.4f), Offset(vx + w * 0.10f, vy), Offset(w * 0.98f, h), strokeWidth = 3f)
        drawLine(
            colors.emerald.copy(alpha = 0.65f),
            Offset(vx - w * 0.04f, vy), Offset(w * 0.30f, h),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
        )
        drawLine(
            colors.emerald.copy(alpha = 0.65f),
            Offset(vx + w * 0.04f, vy), Offset(w * 0.70f, h),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
        )

        val egoCenter = Offset(vx, h * 0.72f)
        for (k in 0..2) {
            val phase = (pulse + k / 3f) % 1f
            val rr = h * (0.15f + phase * 0.50f)
            drawArc(
                color = colors.cyan.copy(alpha = (1f - phase) * 0.65f),
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(egoCenter.x - rr, egoCenter.y - rr),
                size = Size(rr * 2, rr * 2),
                style = Stroke(width = 3f)
            )
        }

        val targetRectTopLeft = Offset(vx - 26f, h * 0.25f)
        drawRoundRect(
            color = colors.emerald.copy(alpha = 0.22f),
            topLeft = targetRectTopLeft,
            size = Size(52f, 82f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = colors.emerald,
            topLeft = targetRectTopLeft,
            size = Size(52f, 82f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )
        val label = measurer.measure("32 م", TextStyle(color = colors.emerald, fontSize = labelFont, fontWeight = FontWeight.Bold))
        drawText(label, topLeft = Offset(vx - label.size.width / 2f, h * 0.16f))

        drawRoundRect(
            color = colors.cyan.copy(alpha = 0.2f),
            topLeft = Offset(w * 0.16f, h * 0.48f),
            size = Size(44f, 74f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = colors.cyan,
            topLeft = Offset(w * 0.16f, h * 0.48f),
            size = Size(44f, 74f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(2f)
        )
    }
}

@Composable
fun VoiceWaveformOrb(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "voice")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.34f
        drawCircle(
            Brush.radialGradient(listOf(colors.cyan.copy(alpha = 0.38f), Color.Transparent)),
            radius = r * 1.45f,
            center = Offset(cx, cy)
        )
        drawCircle(colors.cyan.copy(alpha = 0.35f), radius = r * 1.1f, center = Offset(cx, cy), style = Stroke(2f))
        drawCircle(Color(0xFF0A1D2E), radius = r, center = Offset(cx, cy))
        drawCircle(colors.cyan, radius = r, center = Offset(cx, cy), style = Stroke(3.5f))

        val count = 13
        val barSpacing = (r * 1.3f) / count
        for (i in 0 until count) {
            val x = cx - (count - 1) * barSpacing / 2f + i * barSpacing
            val env = 1f - abs(i - count / 2f) / (count / 2f + 0.5f)
            val amp = (0.35f + 0.65f * abs(sin(t + i * 0.6f))) * r * 0.72f * env
            drawLine(
                color = if (i % 2 == 0) colors.cyan else colors.emerald,
                start = Offset(x, cy - amp),
                end = Offset(x, cy + amp),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AnimatedMediaWaveBar(
    playing: Boolean,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "eq")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )
    Canvas(modifier = modifier) {
        val count = 32
        val gap = size.width / count
        for (i in 0 until count) {
            val hRatio = if (playing) {
                0.22f + 0.75f * abs(sin(phase + i * 0.42f) * cos(i * 0.17f))
            } else {
                0.15f + 0.10f * abs(sin(i * 0.7f))
            }
            val barH = size.height * hRatio
            val x = i * gap + gap / 2f
            drawLine(
                brush = Brush.verticalGradient(listOf(colors.cyan, colors.emerald)),
                start = Offset(x, (size.height - barH) / 2f),
                end = Offset(x, (size.height + barH) / 2f),
                strokeWidth = (gap * 0.45f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveOsmMapFrame(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val tileUrl = if (isDark) {
        "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png"
    } else {
        "https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png"
    }
    val bgHex = if (isDark) "#07111C" else "#E6EFF7"
    val html = """
        <!DOCTYPE html>
        <html><head><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>html,body,#m{margin:0;padding:0;width:100%;height:100%;background:$bgHex;}</style>
        </head><body><div id="m"></div>
        <script>
        var m = L.map('m',{zoomControl:false,attributionControl:false}).setView([36.3489,43.1577],13);
        L.tileLayer('$tileUrl',{maxZoom:18}).addTo(m);
        var pts=[[36.342,43.148],[36.349,43.158],[36.357,43.168],[36.364,43.175]];
        L.polyline(pts,{color:'#1ED6FF',weight:5,opacity:0.9}).addTo(m);
        L.circleMarker(pts[0],{radius:7,color:'#22E58B',fillColor:'#22E58B',fillOpacity:1}).addTo(m);
        L.circleMarker(pts[3],{radius:7,color:'#FF4D4F',fillColor:'#FF4D4F',fillOpacity:1}).addTo(m);
        </script></body></html>
    """.trimIndent()
    key(isDark) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null)
                }
            }
        )
    }
}
