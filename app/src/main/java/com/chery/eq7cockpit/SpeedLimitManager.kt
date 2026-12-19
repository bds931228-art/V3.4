package com.chery.eq7cockpit

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chery.eq7cockpit.ui.theme.LocalCockpitPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

enum class StreetSpeedSource(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    AUTO("auto", "تلقائي (VHAL ← GPS/OSM ← يدوي)", "Auto (VHAL → GPS/OSM → Manual)"),
    OSM_GPS("osm", "خرائط OSM + GPS", "OSM Maps + GPS"),
    VHAL_TSR("vhal", "كاميرا السيارة (VHAL/TSR)", "Car Camera (VHAL/TSR)"),
    DASHCAM_OCR("ocr", "داش كام أمامية (OCR - معاينة)", "Dashcam OCR (Preview)"),
    MANUAL("manual", "تحديد يدوي من السائق", "Manual Driver Limit");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromKey(k: String?): StreetSpeedSource =
            values().firstOrNull { it.key == k } ?: AUTO
    }
}

val MANUAL_SPEED_PRESETS = listOf(30, 40, 50, 60, 70, 80, 90, 100, 110, 120, 130, 140)

data class SpeedLimitState(
    val activeLimit: Int? = null,
    val activeSourceLabel: String = "يدوي",
    val osmLimit: Int? = null,
    val osmRoadName: String? = null,
    val osmStatus: String = "--",
    val isQuerying: Boolean = false,
    val ocrPreviewNote: Boolean = false,
    /** Voice alerts are allowed only when the limit comes from a trustworthy source (not an AUTO fallback). */
    val alertable: Boolean = false
) {
    fun isOver(speed: Int?): Boolean = Overspeed.isOver(speed, activeLimit)
}

private sealed class OsmResult {
    data class Success(val match: OsmMatch?) : OsmResult()
    data class Failure(val reason: String) : OsmResult()
}

class SpeedLimitManager(private val prefs: SharedPreferences) {
    companion object {
        /** An OSM reading older than this is ignored (stale after failed lookups or leaving the road). */
        const val OSM_MAX_AGE_MS = 45_000L
        private const val MIN_QUERY_INTERVAL_MS = 6_000L
        private const val MAX_BACKOFF_MS = 60_000L
        private val ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )
    }

    var selectedSource by mutableStateOf(
        StreetSpeedSource.fromKey(prefs.getString("street_speed_source", StreetSpeedSource.AUTO.key))
    )
        private set

    var manualLimit by mutableStateOf(prefs.getInt("limit", 80).coerceIn(20, 180))
        private set

    /** False until the driver explicitly picks a value; the default 80 is never treated as real data in AUTO. */
    var manualConfigured by mutableStateOf(prefs.contains("limit"))
        private set

    var osmLimit by mutableStateOf<Int?>(null)
        private set
    var osmRoadName by mutableStateOf<String?>(null)
        private set
    var osmStatus by mutableStateOf("--")
        private set
    var isQuerying by mutableStateOf(false)
        private set

    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private var lastQueryMs: Long = 0L
    private var osmUpdatedMs: Long = 0L
    private var failCount: Int = 0

    fun selectSource(src: StreetSpeedSource) {
        selectedSource = src
        prefs.edit().putString("street_speed_source", src.key).apply()
    }

    fun setManualLimitValue(value: Int) {
        val clamped = value.coerceIn(20, 180)
        manualLimit = clamped
        manualConfigured = true
        prefs.edit().putInt("limit", clamped).apply()
    }

    private fun freshOsmLimit(): Int? {
        val l = osmLimit ?: return null
        return if (System.currentTimeMillis() - osmUpdatedMs <= OSM_MAX_AGE_MS) l else null
    }

    fun resolve(vhalTsrLimit: Int?, isArabic: Boolean): SpeedLimitState {
        val osm = freshOsmLimit()
        fun build(
            limit: Int?,
            label: String,
            alertable: Boolean,
            status: String = osmStatus,
            querying: Boolean = isQuerying,
            ocr: Boolean = false
        ) = SpeedLimitState(
            activeLimit = limit,
            activeSourceLabel = label,
            osmLimit = osm,
            osmRoadName = osmRoadName,
            osmStatus = status,
            isQuerying = querying,
            ocrPreviewNote = ocr,
            alertable = alertable
        )

        return when (selectedSource) {
            StreetSpeedSource.AUTO -> when {
                vhalTsrLimit != null -> build(
                    vhalTsrLimit, if (isArabic) "تلقائي · VHAL/TSR" else "Auto · VHAL/TSR", alertable = true
                )
                osm != null -> build(
                    osm, if (isArabic) "تلقائي · OSM" else "Auto · OSM", alertable = true
                )
                manualConfigured -> build(
                    manualLimit, if (isArabic) "تلقائي · يدوي" else "Auto · Manual", alertable = false
                )
                else -> build(
                    null, if (isArabic) "تلقائي · لا بيانات" else "Auto · No data", alertable = false
                )
            }
            StreetSpeedSource.OSM_GPS -> build(
                osm, "OSM/GPS", alertable = osm != null
            )
            StreetSpeedSource.VHAL_TSR -> build(
                vhalTsrLimit, "VHAL/TSR", alertable = vhalTsrLimit != null,
                status = if (vhalTsrLimit == null) {
                    if (isArabic) "لا توجد خاصية TSR مكشوفة في السيارة" else "No TSR property exposed by vehicle"
                } else {
                    if (isArabic) "قراءة مباشرة من VHAL" else "Live from VHAL"
                },
                querying = false
            )
            StreetSpeedSource.DASHCAM_OCR -> build(
                null, if (isArabic) "داش كام OCR (معاينة)" else "OCR (Preview)", alertable = false,
                status = if (isArabic) {
                    "واجهة معاينة فقط — محرك OCR للوحات غير مضمّن بعد"
                } else {
                    "Preview interface only — sign OCR engine not bundled yet"
                },
                querying = false,
                ocr = true
            )
            StreetSpeedSource.MANUAL -> build(
                manualLimit, if (isArabic) "يدوي" else "Manual", alertable = true, querying = false
            )
        }
    }

    suspend fun queryOsmIfNeeded(
        lat: Double,
        lon: Double,
        isArabic: Boolean,
        force: Boolean = false,
        headingDeg: Float? = null
    ) {
        if (selectedSource != StreetSpeedSource.AUTO && selectedSource != StreetSpeedSource.OSM_GPS) return
        if (!lat.isFinite() || !lon.isFinite()) return
        if (isQuerying) return
        val now = System.currentTimeMillis()
        val sinceLast = now - lastQueryMs
        if (!force) {
            // Hard floor + exponential back-off: be polite to the public Overpass servers.
            val minInterval = if (failCount > 0) {
                minOf(MAX_BACKOFF_MS, MIN_QUERY_INTERVAL_MS shl minOf(failCount, 4))
            } else MIN_QUERY_INTERVAL_MS
            if (sinceLast < minInterval) return
            val prevLat = lastLat
            val prevLon = lastLon
            val movedKm = if (prevLat != null && prevLon != null) {
                GeoMath.haversineKm(prevLat, prevLon, lat, lon)
            } else 999.0
            if (movedKm < 0.08 && sinceLast < 20_000L) return
        }

        isQuerying = true
        lastLat = lat
        lastLon = lon
        lastQueryMs = now
        try {
            when (val result = withContext(Dispatchers.IO) { fetchOverpass(lat, lon, headingDeg) }) {
                is OsmResult.Failure -> {
                    failCount++
                    osmStatus = if (isArabic) "تعذر الاتصال بـ OSM" else "OSM lookup failed"
                }
                is OsmResult.Success -> {
                    failCount = 0
                    osmUpdatedMs = System.currentTimeMillis()
                    val way = result.match?.way
                    val limit = way?.limitKmh
                    val roadName = way?.name
                    osmLimit = limit
                    osmRoadName = roadName
                    osmStatus = when {
                        limit != null && !roadName.isNullOrBlank() -> "$roadName ($limit)"
                        limit != null -> if (isArabic) "تم التحديث من OSM" else "Updated from OSM"
                        !roadName.isNullOrBlank() ->
                            if (isArabic) "$roadName (بلا حد مسجل)" else "$roadName (no maxspeed)"
                        else -> if (isArabic) "لا توجد بيانات سرعة لهذا الطريق" else "No maxspeed data nearby"
                    }
                }
            }
        } finally {
            isQuerying = false
        }
    }

    private fun fetchOverpass(lat: Double, lon: Double, headingDeg: Float?): OsmResult {
        // No [maxspeed] filter on purpose: the nearest road must win even if it has no tag,
        // otherwise a farther parallel road with a tag would be reported instead.
        val query = "[out:json][timeout:6];" +
            "way(around:40,$lat,$lon)[\"highway\"~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street)\"];" +
            "out tags geom;"
        val encoded = URLEncoder.encode(query, "UTF-8")
        var lastError = "error"
        for (endpoint in ENDPOINTS) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL("$endpoint?data=$encoded").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "CheryEq7Cockpit/3.4 (Android Automotive Companion)")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    lastError = "HTTP $code"
                    continue
                }
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                return OsmResult.Success(OsmGeometry.pickBest(parseWays(body), lat, lon, headingDeg))
            } catch (t: Throwable) {
                lastError = t.message ?: "error"
            } finally {
                conn?.disconnect()
            }
        }
        return OsmResult.Failure(lastError)
    }

    private fun parseWays(body: String): List<OsmWay> {
        val elements = JSONObject(body).optJSONArray("elements") ?: return emptyList()
        val out = ArrayList<OsmWay>()
        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val geom = el.optJSONArray("geometry") ?: continue
            val pts = ArrayList<Pair<Double, Double>>(geom.length())
            for (j in 0 until geom.length()) {
                val p = geom.optJSONObject(j) ?: continue
                if (!p.has("lat") || !p.has("lon")) continue
                pts.add(p.getDouble("lat") to p.getDouble("lon"))
            }
            if (pts.isEmpty()) continue
            val name = tags.optString("name:ar").ifBlank {
                tags.optString("name").ifBlank { tags.optString("ref") }
            }.ifBlank { null }
            out.add(OsmWay(SpeedLimitParser.parseMaxSpeed(tags.optString("maxspeed", "")), name, pts))
        }
        return out
    }
}

/** Authentic red-ring circular road speed limit sign. */
@Composable
fun CircularSpeedLimitSign(
    limit: Int?,
    isOverspeed: Boolean,
    sourceLabel: String,
    size: Dp = 84.dp,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalCockpitPalette.current
    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (isOverspeed) Color(0xFFFFEAEA) else Color(0xFFFDFDFD))
                .border(
                    width = (size.value * 0.11f).dp,
                    color = if (isOverspeed) Color(0xFFFF1E1E) else Color(0xFFD92626),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = limit?.toString() ?: "--",
                color = if (isOverspeed) Color(0xFFB91C1C) else Color(0xFF111827),
                fontSize = (size.value * 0.34f).sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = sourceLabel,
            color = if (isOverspeed) palette.red else palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Dropdown to pick the street speed limit source (Compatible with Material3 1.2.1). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreetSpeedSourceDropdown(
    selected: StreetSpeedSource,
    isArabic: Boolean,
    label: String,
    onSelect: (StreetSpeedSource) -> Unit,
    onRefreshOsm: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalCockpitPalette.current
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selected.label(isArabic),
                onValueChange = {},
                readOnly = true,
                label = { Text(label, fontSize = 11.sp) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textSecondary
                ),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                StreetSpeedSource.values().forEach { src ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = src.label(isArabic),
                                fontWeight = if (src == selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onSelect(src)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (onRefreshOsm != null && (selected == StreetSpeedSource.AUTO || selected == StreetSpeedSource.OSM_GPS)) {
            IconButton(
                onClick = onRefreshOsm,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh OSM", tint = palette.accent, modifier = Modifier.size(27.dp))
            }
        }
    }
}

/** Dropdown with quick presets (30..140) and -5/+5 fine steppers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSpeedLimitDropdown(
    current: Int,
    isArabic: Boolean,
    label: String,
    unit: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCockpitPalette.current
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = { onChange((current - 5).coerceIn(20, 180)) },
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accentSoft)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "-5", tint = palette.accent, modifier = Modifier.size(27.dp))
        }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = "$current $unit",
                onValueChange = {},
                readOnly = true,
                label = { Text(label, fontSize = 11.sp) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textSecondary
                ),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                MANUAL_SPEED_PRESETS.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "$preset $unit",
                                fontWeight = if (preset == current) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onChange(preset)
                            expanded = false
                        }
                    )
                }
            }
        }
        IconButton(
            onClick = { onChange((current + 5).coerceIn(20, 180)) },
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accentSoft)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "+5", tint = palette.accent, modifier = Modifier.size(27.dp))
        }
    }
}
