package com.chery.eq7cockpit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import java.util.Calendar

// Preserved constants used by CheryEq7Branding.kt
val CockpitBgDark = Color(0xFF070B12)
val CockpitBgElevated = Color(0xFF0D1422)
val CockpitCardBg = Color(0xD9101929)
val CockpitCardBorder = Color(0x4000E5FF)
val CockpitCyan = Color(0xFF00E5FF)
val CockpitDeepBlue = Color(0xFF0077FF)
val CockpitEcoGreen = Color(0xFF00E676)
val CockpitAlertRed = Color(0xFFFF3B30)
val CockpitWarningAmber = Color(0xFFFFB300)
val CockpitTextPrimary = Color(0xFFF5F9FC)
val CockpitTextSecondary = Color(0xFF8CA2B8)

enum class ThemeMode(val key: String) {
    AUTO("auto"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(k: String?): ThemeMode = values().firstOrNull { it.key == k } ?: AUTO
    }
}

fun isNightHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean =
    hourOfDay >= 18 || hourOfDay < 6

data class CockpitPalette(
    val isDark: Boolean,
    val bg: Color,
    val bgElevated: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val glassBg: Color,
    val accent: Color,
    val accentSoft: Color,
    val eco: Color,
    val amber: Color,
    val red: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val sidebarBg: Color
)

val DarkCockpitPalette = CockpitPalette(
    isDark = true,
    bg = CockpitBgDark,
    bgElevated = CockpitBgElevated,
    cardBg = Color(0xD9101A2B),
    cardBorder = Color(0x4500E5FF),
    glassBg = Color(0xBA0C1625),
    accent = CockpitCyan,
    accentSoft = Color(0x2800E5FF),
    eco = CockpitEcoGreen,
    amber = CockpitWarningAmber,
    red = CockpitAlertRed,
    textPrimary = CockpitTextPrimary,
    textSecondary = CockpitTextSecondary,
    sidebarBg = Color(0xFF0A111D)
)

val LightCockpitPalette = CockpitPalette(
    isDark = false,
    bg = Color(0xFFEAF0F7),
    bgElevated = Color(0xFFF7FAFE),
    cardBg = Color(0xE8FFFFFF),
    cardBorder = Color(0x550077CC),
    glassBg = Color(0xDCFFFFFF),
    accent = Color(0xFF0077CC),
    accentSoft = Color(0x1E0077CC),
    eco = Color(0xFF008F4C),
    amber = Color(0xFFD97706),
    red = Color(0xFFDC2626),
    textPrimary = Color(0xFF0D1B2A),
    textSecondary = Color(0xFF475B72),
    sidebarBg = Color(0xFFDCE6F2)
)

val LocalCockpitPalette = staticCompositionLocalOf { DarkCockpitPalette }

private val DarkMaterialScheme = darkColorScheme(
    primary = CockpitCyan,
    secondary = CockpitEcoGreen,
    tertiary = CockpitWarningAmber,
    background = CockpitBgDark,
    surface = CockpitBgElevated,
    error = CockpitAlertRed,
    onPrimary = CockpitBgDark,
    onSecondary = CockpitBgDark,
    onBackground = CockpitTextPrimary,
    onSurface = CockpitTextPrimary
)

private val LightMaterialScheme = lightColorScheme(
    primary = Color(0xFF0077CC),
    secondary = Color(0xFF008F4C),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFEAF0F7),
    surface = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0D1B2A),
    onSurface = Color(0xFF0D1B2A)
)

@Composable
fun CheryEq7CockpitTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    nightNow: Boolean = isNightHour(),
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.AUTO -> nightNow
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = if (useDark) DarkCockpitPalette else LightCockpitPalette
    val scheme = if (useDark) DarkMaterialScheme else LightMaterialScheme
    CompositionLocalProvider(LocalCockpitPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
