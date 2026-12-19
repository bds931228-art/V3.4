package com.chery.eq7cockpit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt

interface CockpitActions {
    fun onSelectTab(tab: Int)
    fun onSelectSettingsSubTab(subTab: Int)
    fun onSelectUiScale(mode: UiScaleMode)
    fun onToggleArabic()
    fun onToggleTheme()
    fun onSetDataSource(src: String)
    fun onGearSelected(gear: String)
    fun onSelectDriveMode(mode: String)
    fun onAdjustAcLeft(delta: Float)
    fun onAdjustAcRight(delta: Float)
    fun onToggleAcPower()
    fun onToggleAcCompressor()
    fun onToggleAcAuto()
    fun onToggleAcSync()
    fun onToggleAcEco()
    fun onSetAcAirflow(mode: String)
    fun onCycleFan()
    fun onSetFanLevel(level: Int)
    fun onToggleSeatHeat()
    fun onSetSeatHeatLeft(level: Int)
    fun onSetSeatHeatRight(level: Int)
    fun onSetSeatVentLeft(level: Int)
    fun onSetSeatVentRight(level: Int)
    fun onToggleSteeringHeat()
    fun onToggleRearVents()
    fun onToggleIonizer()
    fun onApplyClimatePreset(preset: String)
    fun onToggleRecirc()
    fun onToggleDefrostFront()
    fun onToggleDefrostRear()
    fun onToggleDoors()
    fun onToggleLights()
    fun onToggleMediaPlay()
    fun onNextTrack()
    fun onPrevTrack()
    fun onToggleShuffle()
    fun onToggleRepeat()
    fun onVolumeChange(v: Float)
    fun onOpenVoice()
    fun onCloseVoice()
    fun onVoiceSample(text: String)
    fun onToggleInAppHud()
    fun onToggleHudOverlay(enabled: Boolean)
    fun onToggleAutoStart(enabled: Boolean)
    fun onToggleVoiceAlerts(enabled: Boolean)
    fun onToggleLockWhileDriving(enabled: Boolean)
    fun onToggleAutoRecordTrips(enabled: Boolean)
    fun onToggleOverspeed(enabled: Boolean)
    fun onAdjustTolerance(delta: Int)
    fun onSnoozeOverspeed()
    fun onSetSpeedLimitSource(source: String)
    fun onAdjustManualLimit(delta: Int)
    fun onSimulateSpeed(delta: Int)
    fun onSetDemoSpeed(speedKmh: Int)
    fun onResetDemoSpeed()
    fun onSetChargeLimit(pct: Int)
    fun onToggleAdas(code: String)
    fun onSelectCameraLens(lens: String)
    fun onToggleEvChargers()
    fun onNavQueryChange(q: String)
    fun onStartTrip()
    fun onStopTrip()
    fun onOpenTripDetails(id: String)
    fun onExportCsv()
    fun onRequestPermissions()
    fun onRefreshProbe()
    fun onExportProbeLog()
    fun onShowHexDialog(show: Boolean)
    fun onShowSpeedDialog(show: Boolean)
    fun onStartKeyLearn(id: String)
    fun onResetKeys()
    fun onDismissBanner()
    fun onExitApp()
}

private fun tr(ar: Boolean, a: String, e: String): String = if (ar) a else e

private fun formatTemp1(temp: Float): String {
    val tenths = (temp * 10f).roundToInt()
    val sign = if (tenths < 0) "-" else ""
    val absT = if (tenths < 0) -tenths else tenths
    return "$sign${absT / 10}.${absT % 10}°"
}

@Composable
fun CockpitRootShell(
    state: CockpitUiState,
    actions: CockpitActions
) {
    val colors = CockpitThemeColors.of(state.isDark)
    val dir = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val speedValid = state.dataSource == "demo" || state.liveSpeedAvailable
    val isOverspeed = state.overspeedEnabled &&
        speedValid &&
        state.speedKmh > (state.speedLimitKmh + state.overspeedToleranceKmh) &&
        System.currentTimeMillis() > state.overspeedSnoozedUntilMs

    CompositionLocalProvider(
        LocalLayoutDirection provides dir,
        LocalUiScale provides state.uiScaleMode
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
        ) {
            if (state.showSplash) {
                SplashScreen(state.isArabic, colors)
                return@CompositionLocalProvider
            }

            Column(modifier = Modifier.fillMaxSize()) {
                CockpitHeaderBar(state, colors, actions)
                CockpitTabBar(state, colors, actions)

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab"
                    ) { tab ->
                        when (tab) {
                            0 -> HomeScreen(state, colors, isOverspeed, actions)
                            1 -> NavigationScreen(state, colors, isOverspeed, actions)
                            2 -> VehicleStatusScreen(state, colors, actions)
                            3 -> EnergyFlowScreen(state, colors, actions)
                            4 -> AdasSafetyScreen(state, colors, isOverspeed, actions)
                            5 -> TripsScreen(state, colors, actions)
                            6 -> CamerasScreen(state, colors, actions)
                            7 -> MediaPlayerScreen(state, colors, actions)
                            8 -> SettingsScreen(state, colors, actions)
                            9 -> VhalReportScreen(state, colors, actions)
                            10 -> TripDetailsScreen(state, colors, actions)
                            11 -> ClimateScreen(state, colors, actions)
                            else -> HomeScreen(state, colors, isOverspeed, actions)
                        }
                    }

                    if (!state.statusBanner.isNullOrBlank()) {
                        GlassCard(
                            colors = colors,
                            accentBorder = colors.emerald,
                            contentPadding = PaddingValues(horizontal = sdp(14), vertical = sdp(8)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = sdp(8))
                                .clickable { actions.onDismissBanner() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(sdp(8))
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = colors.emerald, modifier = Modifier.size(idp(18)))
                                Text(state.statusBanner, color = colors.text, fontSize = ssp(12.5f), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (state.showInAppHud) {
                        InAppFloatingHudCard(
                            state = state,
                            colors = colors,
                            isOverspeed = isOverspeed,
                            modifier = Modifier.align(Alignment.TopEnd).padding(sdp(12)),
                            onClose = { actions.onToggleInAppHud() }
                        )
                    }
                }

                if (state.selectedTab != 1 && state.selectedTab != 11) {
                    CockpitClimateDock(state, colors, actions)
                }
            }

            if (state.showVoiceOverlay) {
                VoiceAssistantOverlay(state, colors, actions)
            }
            if (isOverspeed) {
                OverspeedWarningOverlay(state, colors, actions)
            }
            if (state.showHexDialog) {
                HexRawDialog(state, colors) { actions.onShowHexDialog(false) }
            }
            if (state.showSpeedDialog) {
                SpeedSourceDialog(state, colors, actions)
            }
        }
    }
}

@Composable
private fun SplashScreen(isArabic: Boolean, colors: CockpitThemeColors) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(colors.cyan.copy(alpha = 0.22f), colors.bgTop, colors.bgBottom)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sdp(14))) {
            MetallicCheryMark(modifier = Modifier.size(idp(108), idp(60)))
            Text(
                text = "CHERY eQ7 COCKPIT",
                color = colors.text,
                fontSize = ssp(28),
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            StatusPill("v3.4", colors.cyan, colors, icon = Icons.Rounded.ElectricCar)
            Text(
                text = tr(isArabic, "جارٍ تهيئة المقصورة وفحص اتصال المركبة…", "Initializing cockpit & probing vehicle telemetry…"),
                color = colors.muted,
                fontSize = ssp(14)
            )
            LinearProgressIndicator(
                color = colors.cyan,
                trackColor = colors.borderSoft,
                modifier = Modifier.width(sdp(260)).height(4.dp).clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun CockpitHeaderBar(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val settingsSelected = state.selectedTab == 8
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgBottom.copy(alpha = 0.72f))
            .border(width = 0.5.dp, color = colors.borderSoft)
            .padding(horizontal = sdp(14), vertical = sdp(7)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sdp(10))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sdp(8)),
            modifier = Modifier.weight(1f, fill = false).clickable { actions.onSelectTab(0) }
        ) {
            MetallicCheryMark(modifier = Modifier.size(idp(34), idp(19)))
            Text(
                text = "CHERY eQ7",
                color = colors.text,
                fontSize = ssp(15),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.cyan.copy(alpha = 0.16f))
                    .border(1.dp, colors.cyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = sdp(6), vertical = sdp(2))
            ) {
                Text("v3.4", color = colors.cyan, fontSize = ssp(10.5f), fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        StatusPill(
            label = tr(ar, "المساعد الصوتي", "Voice"),
            accent = colors.cyan,
            colors = colors,
            icon = Icons.Rounded.GraphicEq,
            fontSizeBase = 11.5f,
            onClick = { actions.onOpenVoice() }
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
            val headerTemp = if (state.dataSource == "demo" || state.liveOutsideTempAvailable) "${state.outsideTempC}°C" else "--"
            Text(state.clockText, color = colors.text, fontSize = ssp(13), fontWeight = FontWeight.Bold, maxLines = 1)
            Text(headerTemp, color = colors.muted, fontSize = ssp(12.5f), maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(3))) {
                Icon(Icons.Rounded.SignalCellularAlt, null, tint = colors.emerald, modifier = Modifier.size(idp(15)))
                Text(state.networkLabel, color = colors.text, fontSize = ssp(11.5f), maxLines = 1)
                if (state.wifiConnected) {
                    Icon(Icons.Rounded.Wifi, null, tint = colors.cyan, modifier = Modifier.size(idp(15)))
                }
            }
            val headerSoc = if (state.dataSource == "demo" || state.liveSocAvailable) "${state.socPercent}%" else "--"
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(3))) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = colors.emerald, modifier = Modifier.size(idp(17)))
                Text(headerSoc, color = colors.emerald, fontSize = ssp(12.5f), fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .size(sdp(34))
                    .clip(CircleShape)
                    .background(if (settingsSelected) colors.cyan.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable { actions.onSelectTab(8) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = if (settingsSelected) colors.cyan else colors.text,
                    modifier = Modifier.size(idp(20))
                )
            }
            Box(
                modifier = Modifier
                    .size(sdp(34))
                    .clip(CircleShape)
                    .clickable { actions.onExitApp() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Exit", tint = colors.red, modifier = Modifier.size(idp(20)))
            }
        }
    }
}

private data class CockpitTabItem(val id: Int, val ar: String, val en: String, val icon: ImageVector)

@Composable
private fun CockpitTabBar(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val tabs = listOf(
        CockpitTabItem(0, "الرئيسية", "Home", Icons.Rounded.Home),
        CockpitTabItem(1, "الملاحة", "Map", Icons.Rounded.Navigation),
        CockpitTabItem(11, "التكييف", "Climate", Icons.Rounded.Thermostat),
        CockpitTabItem(2, "المركبة", "Vehicle", Icons.Rounded.DirectionsCar),
        CockpitTabItem(3, "الطاقة", "Energy", Icons.Rounded.Bolt),
        CockpitTabItem(4, "ADAS", "ADAS", Icons.Rounded.Shield),
        CockpitTabItem(5, "الرحلات", "Trips", Icons.Rounded.Timeline),
        CockpitTabItem(8, "الإعدادات", "Settings", Icons.Rounded.Settings)
    )
    val scale = LocalUiScale.current
    val minTabW = (if (state.isArabic) 104f else 102f) * scale.spaceFactor
    val neededTotal = minTabW * tabs.size

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgBottom.copy(alpha = 0.56f))
            .padding(horizontal = sdp(10), vertical = sdp(5))
    ) {
        val fitsEvenly = maxWidth.value >= neededTotal
        if (fitsEvenly) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(4))) {
                tabs.forEach { tab ->
                    TabPillItem(
                        tab = tab,
                        selected = state.selectedTab == tab.id,
                        isArabic = state.isArabic,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { actions.onSelectTab(tab.id) }
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(sdp(6))
            ) {
                tabs.forEach { tab ->
                    TabPillItem(
                        tab = tab,
                        selected = state.selectedTab == tab.id,
                        isArabic = state.isArabic,
                        colors = colors,
                        modifier = Modifier.widthIn(min = minTabW.dp),
                        onClick = { actions.onSelectTab(tab.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPillItem(
    tab: CockpitTabItem,
    selected: Boolean,
    isArabic: Boolean,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.cyan.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = sdp(8), vertical = sdp(6)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sdp(5))
        ) {
            Icon(
                tab.icon,
                null,
                tint = if (selected) colors.cyan else colors.muted,
                modifier = Modifier.size(idp(17))
            )
            Text(
                text = tr(isArabic, tab.ar, tab.en),
                color = if (selected) colors.text else colors.muted,
                fontSize = ssp(12.5f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(sdp(4)))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) colors.cyan else Color.Transparent)
        )
    }
}

@Composable
private fun CockpitClimateDock(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val scale = LocalUiScale.current
    val neededW = 790f * scale.spaceFactor

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgBottom.copy(alpha = 0.86f))
            .border(width = 0.5.dp, color = colors.borderSoft)
            .padding(horizontal = sdp(14), vertical = sdp(6))
    ) {
        val wide = maxWidth.value >= neededW
        val rowModifier = if (wide) {
            Modifier.fillMaxWidth()
        } else {
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        }
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(sdp(14))
        ) {
            DockTempControl(state.acLeftTemp, colors, { actions.onAdjustAcLeft(-0.5f) }, { actions.onAdjustAcLeft(0.5f) })

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
                StatusPill(
                    label = tr(ar, "التكييف", "Climate"),
                    accent = if (state.acPowerOn) colors.cyan else colors.muted,
                    colors = colors,
                    icon = Icons.Rounded.Thermostat,
                    selected = state.acPowerOn,
                    onClick = { actions.onSelectTab(11) }
                )
                DockIconButton(Icons.Rounded.Air, "${state.fanLevel}", state.acPowerOn && state.fanLevel > 0, colors) { actions.onCycleFan() }
                DockIconButton(Icons.Rounded.AcUnit, "A/C", state.acPowerOn && state.acCompressorOn, colors) { actions.onToggleAcCompressor() }
                DockIconButton(Icons.Rounded.AirlineSeatReclineNormal, null, state.seatHeatOn || state.seatHeatLeftLevel > 0, colors) { actions.onToggleSeatHeat() }
                DockIconButton(Icons.Rounded.Whatshot, null, state.defrostFrontOn, colors) { actions.onToggleDefrostFront() }
                DockIconButton(Icons.Rounded.Bolt, null, state.selectedTab == 3, colors) { actions.onSelectTab(3) }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                StatusPill(
                    label = tr(ar, if (state.doorsLocked) "مقفلة" else "مفتوحة", if (state.doorsLocked) "Locked" else "Open"),
                    accent = if (state.doorsLocked) colors.emerald else colors.amber,
                    colors = colors,
                    icon = if (state.doorsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    onClick = { actions.onToggleDoors() }
                )
                StatusPill(
                    label = tr(ar, "الأنوار", "Lights"),
                    accent = if (state.lightsAuto) colors.cyan else colors.muted,
                    colors = colors,
                    icon = Icons.Rounded.LightMode,
                    onClick = { actions.onToggleLights() }
                )
            }

            DockTempControl(state.acRightTemp, colors, { actions.onAdjustAcRight(-0.5f) }, { actions.onAdjustAcRight(0.5f) })
        }
    }
}

@Composable
private fun DockTempControl(temp: Float, colors: CockpitThemeColors, onMinus: () -> Unit, onPlus: () -> Unit) {
    val tempColor = climateAccentColor(temp, colors)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(2))) {
        Box(
            modifier = Modifier
                .size(sdp(34))
                .clip(CircleShape)
                .clickable { onMinus() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowLeft, null, tint = colors.text, modifier = Modifier.size(idp(22)))
        }
        Text(
            text = "${formatTemp1(temp)}C",
            color = tempColor,
            fontSize = ssp(16.5f),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(sdp(34))
                .clip(CircleShape)
                .clickable { onPlus() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.KeyboardArrowRight, null, tint = colors.text, modifier = Modifier.size(idp(22)))
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    badge: String?,
    active: Boolean,
    colors: CockpitThemeColors,
    onClick: () -> Unit
) {
    val tint = if (active) colors.cyan else colors.muted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.cyan.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = sdp(9), vertical = sdp(6)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sdp(3))
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(idp(20)))
        if (!badge.isNullOrBlank()) {
            Text(badge, color = tint, fontSize = ssp(11.5f), fontWeight = FontWeight.Bold)
        }
    }
}

/* ==================== 0. HOME SCREEN ==================== */
@Composable
private fun HomeScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    isOverspeed: Boolean,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val reactiveAccent = speedReactiveColor(state.speedKmh.toFloat(), state.speedLimitKmh, isOverspeed, colors)

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = sdp(12), vertical = sdp(8)),
        horizontalArrangement = Arrangement.spacedBy(sdp(10))
    ) {
        // Left/Start Card: Analog Speedometer + Battery + Gear
        GlassCard(
            colors = colors,
            accentBorder = reactiveAccent.copy(alpha = if (state.speedKmh > 0) 0.72f else 0.40f),
            modifier = Modifier.weight(0.33f).fillMaxHeight()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tightHeight = maxHeight < 420.dp
                val gaugeSize = minOf(maxWidth.value * 0.90f, maxHeight.value * 0.56f).coerceIn(136f, 220f).dp
                val battSize = minOf(maxWidth.value * 0.34f, if (tightHeight) 82f else 100f).coerceIn(72f, 108f).dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    AnalogSpeedometerGauge(
                        speedKmh = state.speedKmh,
                        speedLimitKmh = state.speedLimitKmh,
                        isArabic = ar,
                        colors = colors,
                        overspeedActive = isOverspeed,
                        sizeDp = gaugeSize
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(sdp(6)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (state.vhalConnected) "READY" else if (state.dataSource == "demo") tr(ar, "محاكاة", "DEMO") else state.telemetrySource,
                            accent = if (state.vhalConnected) colors.emerald else reactiveAccent,
                            colors = colors,
                            fontSizeBase = 10.5f
                        )
                        StatusPill(
                            label = state.driveMode,
                            accent = reactiveAccent,
                            colors = colors,
                            fontSizeBase = 10.5f,
                            onClick = {
                                val next = when (state.driveMode) {
                                    "ECO" -> "NORMAL"
                                    "NORMAL" -> "SPORT"
                                    else -> "ECO"
                                }
                                actions.onSelectDriveMode(next)
                            }
                        )
                        CockpitSpeedLimitSign(
                            limit = state.speedLimitKmh,
                            sizeDp = idp(32),
                            onClick = { actions.onShowSpeedDialog(true) }
                        )
                    }

                    Spacer(modifier = Modifier.height(sdp(6)))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CircularBatteryGauge(
                            socPercent = state.socPercent,
                            rangeText = if (state.dataSource == "demo" || state.liveRangeAvailable) "${state.rangeKm} ${tr(ar, "كم", "km")}" else "--",
                            colors = colors,
                            sizeDp = battSize
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(sdp(5))
                        ) {
                            Text(
                                tr(ar, "ناقل الحركة", "Gear"),
                                color = colors.muted,
                                fontSize = ssp(10.5f),
                                maxLines = 1
                            )
                            GearSelectorColumn(state.gear, colors) { actions.onGearSelected(it) }
                        }
                    }
                }
            }
        }

        // Center Showcase: 3D Chery eQ7 (car_home_studio) + Demo Speed Controls & Slider
        Box(
            modifier = Modifier.weight(0.39f).fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val floorCenter = Offset(size.width / 2f, size.height * 0.62f)
                val alphaFactor = if (state.speedKmh > 0) 0.30f else 0.16f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(reactiveAccent.copy(alpha = alphaFactor), Color.Transparent),
                        center = floorCenter,
                        radius = size.minDimension * 0.48f
                    ),
                    radius = size.minDimension * 0.48f,
                    center = floorCenter
                )
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (state.dataSource == "demo" || state.liveOutsideTempAvailable) "${state.outsideTempC}°C" else "--",
                        accent = colors.cyan,
                        colors = colors,
                        icon = Icons.Rounded.WbSunny
                    )
                    Spacer(modifier = Modifier.width(sdp(6)))
                    StatusPill(
                        label = tr(ar, "البطارية ${state.batteryTempC}°", "Batt ${state.batteryTempC}°"),
                        accent = colors.emerald,
                        colors = colors,
                        icon = Icons.Rounded.Thermostat,
                        onClick = { actions.onSelectTab(11) }
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.car_home_studio),
                    contentDescription = "Chery eQ7",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = sdp(4))
                        .clickable { actions.onSelectTab(2) },
                    contentScale = ContentScale.Fit
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sdp(4))
                ) {
                    if (state.dataSource == "demo") {
                        Slider(
                            value = state.speedKmh.toFloat(),
                            onValueChange = { actions.onSetDemoSpeed(it.roundToInt()) },
                            valueRange = 0f..CockpitGaugeMath.DEFAULT_MAX_SPEED_KMH.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = reactiveAccent,
                                activeTrackColor = reactiveAccent,
                                inactiveTrackColor = colors.borderSoft
                            ),
                            modifier = Modifier.fillMaxWidth(0.86f).height(sdp(26))
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.dataSource == "demo") {
                            StatusPill("−15", colors.muted, colors, onClick = { actions.onSimulateSpeed(-15) })
                            Spacer(modifier = Modifier.width(sdp(5)))
                            StatusPill("+15", reactiveAccent, colors, onClick = { actions.onSimulateSpeed(15) })
                            Spacer(modifier = Modifier.width(sdp(5)))
                            StatusPill("+35", colors.amber, colors, onClick = { actions.onSimulateSpeed(35) })
                            Spacer(modifier = Modifier.width(sdp(5)))
                            StatusPill("0", colors.muted, colors, onClick = { actions.onResetDemoSpeed() })
                            Spacer(modifier = Modifier.width(sdp(5)))
                        }
                        StatusPill(
                            label = "HUD",
                            accent = if (state.showInAppHud) colors.emerald else colors.cyan,
                            colors = colors,
                            selected = state.showInAppHud,
                            onClick = { actions.onToggleInAppHud() }
                        )
                    }
                }
            }
        }

        // Right/End Column: Weather + Media + Destination
        Column(
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(sdp(9))
        ) {
            GlassCard(colors = colors, onClick = { actions.onSelectTab(11) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
                    Icon(Icons.Rounded.WbSunny, null, tint = colors.amber, modifier = Modifier.size(idp(34)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (state.dataSource == "demo" || state.liveOutsideTempAvailable) "${state.outsideTempC}°C" else "--", color = colors.text, fontSize = ssp(20), fontWeight = FontWeight.ExtraBold)
                        Text(tr(ar, "صافي • فتح التكييف", "Clear • Open Climate"), color = colors.muted, fontSize = ssp(11.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            GlassCard(colors = colors, onClick = { actions.onSelectTab(7) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(9))) {
                    RoadCoverArt(modifier = Modifier.size(idp(48)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.mediaTitle, color = colors.text, fontSize = ssp(13), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(state.mediaArtist, color = colors.muted, fontSize = ssp(11), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(modifier = Modifier.height(sdp(6)))
                LinearProgressIndicator(
                    progress = { state.mediaProgress },
                    color = colors.cyan,
                    trackColor = colors.borderSoft,
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(sdp(4)))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { actions.onPrevTrack() }, modifier = Modifier.size(sdp(34))) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = colors.text, modifier = Modifier.size(idp(22)))
                    }
                    IconButton(onClick = { actions.onToggleMediaPlay() }, modifier = Modifier.size(sdp(36))) {
                        Icon(
                            if (state.mediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = colors.cyan,
                            modifier = Modifier.size(idp(26))
                        )
                    }
                    IconButton(onClick = { actions.onNextTrack() }, modifier = Modifier.size(sdp(34))) {
                        Icon(Icons.Rounded.SkipNext, null, tint = colors.text, modifier = Modifier.size(idp(22)))
                    }
                }
            }

            GlassCard(colors = colors, onClick = { actions.onSelectTab(1) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                    Icon(Icons.Rounded.EvStation, null, tint = colors.emerald, modifier = Modifier.size(idp(26)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr(ar, "الوجهة القادمة", "Next Destination"), color = colors.muted, fontSize = ssp(11))
                        Text(state.navStreet, color = colors.text, fontSize = ssp(13), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${state.navEtaMin} ${tr(ar, "د", "min")} • ${state.navRemainingKm} ${tr(ar, "كم", "km")}", color = colors.emerald, fontSize = ssp(11.5f), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/* ==================== 11. DEDICATED CLIMATE & CABIN COMFORT SCREEN ==================== */
@Composable
private fun ClimateScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val leftAccent = climateAccentColor(state.acLeftTemp, colors)
    val rightAccent = climateAccentColor(state.acRightTemp, colors)
    val avgTemp = (state.acLeftTemp + state.acRightTemp) / 2f
    val flowAccent = if (state.acPowerOn) climateAccentColor(avgTemp, colors) else colors.muted

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = sdp(12), vertical = sdp(8)),
        verticalArrangement = Arrangement.spacedBy(sdp(8))
    ) {
        GlassCard(
            colors = colors,
            contentPadding = PaddingValues(horizontal = sdp(12), vertical = sdp(8))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sdp(8))
            ) {
                StatusPill(
                    label = tr(ar, if (state.acPowerOn) "التكييف: يعمل" else "التكييف: متوقف", if (state.acPowerOn) "Climate: ON" else "Climate: OFF"),
                    accent = if (state.acPowerOn) colors.emerald else colors.red,
                    colors = colors,
                    icon = Icons.Rounded.PowerSettingsNew,
                    selected = state.acPowerOn,
                    onClick = { actions.onToggleAcPower() }
                )
                StatusPill(
                    label = "AUTO",
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.AutoAwesome,
                    selected = state.acAutoMode && state.acPowerOn,
                    onClick = { actions.onToggleAcAuto() }
                )
                StatusPill(
                    label = "A/C",
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.AcUnit,
                    selected = state.acCompressorOn && state.acPowerOn,
                    onClick = { actions.onToggleAcCompressor() }
                )
                StatusPill(
                    label = "SYNC",
                    accent = colors.emerald,
                    colors = colors,
                    icon = Icons.Rounded.Sync,
                    selected = state.acSyncOn,
                    onClick = { actions.onToggleAcSync() }
                )
                StatusPill(
                    label = tr(ar, "تكييف ECO", "ECO A/C"),
                    accent = colors.emerald,
                    colors = colors,
                    icon = Icons.Rounded.Bolt,
                    selected = state.acEcoMode && state.acPowerOn,
                    onClick = { actions.onToggleAcEco() }
                )
                Spacer(modifier = Modifier.width(sdp(8)))
                val climateOutTemp = if (state.dataSource == "demo" || state.liveOutsideTempAvailable) "${state.outsideTempC}°C" else "--"
                Text(
                    text = tr(
                        ar,
                        "الخارج $climateOutTemp  •  المقصورة ${formatTemp1(avgTemp)}C",
                        "Out $climateOutTemp  •  Cabin ${formatTemp1(avgTemp)}C"
                    ),
                    color = colors.muted,
                    fontSize = ssp(12),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(sdp(10))
        ) {
            GlassCard(
                colors = colors,
                accentBorder = if (state.acPowerOn) leftAccent.copy(alpha = 0.55f) else colors.border,
                modifier = Modifier.weight(0.28f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sdp(10)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        tr(ar, "منطقة السائق", "Driver Zone"),
                        color = colors.text,
                        fontSize = ssp(14),
                        fontWeight = FontWeight.Bold
                    )
                    TempZoneDialCard(
                        temp = state.acLeftTemp,
                        accent = if (state.acPowerOn) leftAccent else colors.muted,
                        colors = colors,
                        onMinus = { actions.onAdjustAcLeft(-0.5f) },
                        onPlus = { actions.onAdjustAcLeft(0.5f) }
                    )

                    HorizontalDivider(color = colors.borderSoft)

                    SeatLevelControl(
                        label = tr(ar, "تدفئة مقعد السائق", "Driver Seat Heat"),
                        level = state.seatHeatLeftLevel,
                        accent = colors.amber,
                        icon = Icons.Rounded.Whatshot,
                        colors = colors,
                        onSelect = { actions.onSetSeatHeatLeft(it) }
                    )
                    SeatLevelControl(
                        label = tr(ar, "تبريد / تهوية المقعد", "Seat Ventilation"),
                        level = state.seatVentLeftLevel,
                        accent = colors.cyan,
                        icon = Icons.Rounded.Air,
                        colors = colors,
                        onSelect = { actions.onSetSeatVentLeft(it) }
                    )
                    StatusPill(
                        label = tr(ar, if (state.steeringHeatOn) "تدفئة المقود: يعمل" else "تدفئة المقود: إيقاف", if (state.steeringHeatOn) "Wheel Heat: ON" else "Wheel Heat: OFF"),
                        accent = if (state.steeringHeatOn) colors.amber else colors.muted,
                        colors = colors,
                        icon = Icons.Rounded.TouchApp,
                        selected = state.steeringHeatOn,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { actions.onToggleSteeringHeat() }
                    )
                }
            }

            GlassCard(
                colors = colors,
                modifier = Modifier.weight(0.44f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sdp(8)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinAirflowGraphic(
                        acPowerOn = state.acPowerOn,
                        fanLevel = state.fanLevel,
                        airflowMode = state.acAirflowMode,
                        accent = flowAccent,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().height(sdp(155))
                    )

                    Text(tr(ar, "اتجاه تدفق الهواء", "Airflow Direction"), color = colors.muted, fontSize = ssp(11.5f), fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(sdp(6)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dirs = listOf(
                            Triple("face", tr(ar, "وجه", "Face"), Icons.Rounded.Air),
                            Triple("face_feet", tr(ar, "وجه + أرجل", "Dual"), Icons.Rounded.Sync),
                            Triple("feet", tr(ar, "أرجل", "Feet"), Icons.Rounded.KeyboardArrowDown),
                            Triple("defrost_feet", tr(ar, "زجاج + أرجل", "Defrost"), Icons.Rounded.Whatshot)
                        )
                        dirs.forEach { (key, lbl, ic) ->
                            StatusPill(
                                label = lbl,
                                accent = if (state.acPowerOn && state.acAirflowMode == key) colors.cyan else colors.muted,
                                colors = colors,
                                icon = ic,
                                selected = state.acPowerOn && state.acAirflowMode == key,
                                onClick = { actions.onSetAcAirflow(key) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(sdp(8))
                    ) {
                        IconButton(
                            onClick = { actions.onSetFanLevel((state.fanLevel - 1).coerceAtLeast(0)) },
                            modifier = Modifier.size(sdp(36)).clip(CircleShape).background(colors.borderSoft)
                        ) {
                            Icon(Icons.Rounded.Remove, null, tint = colors.text, modifier = Modifier.size(idp(20)))
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(sdp(5)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (lvl in 1..5) {
                                val lit = state.acPowerOn && state.fanLevel >= lvl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(sdp(12 + lvl * 3))
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (lit) flowAccent else colors.borderSoft)
                                        .clickable { actions.onSetFanLevel(lvl) }
                                )
                            }
                        }
                        Text("${state.fanLevel}/5", color = colors.text, fontSize = ssp(12.5f), fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = { actions.onSetFanLevel((state.fanLevel + 1).coerceAtMost(5)) },
                            modifier = Modifier.size(sdp(36)).clip(CircleShape).background(colors.borderSoft)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = colors.text, modifier = Modifier.size(idp(20)))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(sdp(6)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = tr(ar, "تدوير داخلي", "Recirc"),
                            accent = if (state.recircOn) colors.cyan else colors.muted,
                            colors = colors,
                            icon = Icons.Rounded.Loop,
                            selected = state.recircOn,
                            onClick = { actions.onToggleRecirc() }
                        )
                        StatusPill(
                            label = tr(ar, "ضباب أمامي", "Front Defrost"),
                            accent = if (state.defrostFrontOn) colors.amber else colors.muted,
                            colors = colors,
                            icon = Icons.Rounded.Whatshot,
                            selected = state.defrostFrontOn,
                            onClick = { actions.onToggleDefrostFront() }
                        )
                        StatusPill(
                            label = tr(ar, "ضباب خلفي", "Rear Defrost"),
                            accent = if (state.defrostRearOn) colors.amber else colors.muted,
                            colors = colors,
                            icon = Icons.Rounded.WbSunny,
                            selected = state.defrostRearOn,
                            onClick = { actions.onToggleDefrostRear() }
                        )
                        StatusPill(
                            label = tr(ar, "فتحات خلفية", "Rear Vents"),
                            accent = if (state.rearVentsOn) colors.emerald else colors.muted,
                            colors = colors,
                            icon = Icons.Rounded.Air,
                            selected = state.rearVentsOn,
                            onClick = { actions.onToggleRearVents() }
                        )
                        StatusPill(
                            label = tr(ar, "تنقية الهواء", "Purifier"),
                            accent = if (state.ionizerOn) colors.emerald else colors.muted,
                            colors = colors,
                            icon = Icons.Rounded.AutoAwesome,
                            selected = state.ionizerOn,
                            onClick = { actions.onToggleIonizer() }
                        )
                    }

                    Text(
                        tr(ar, "واجهة معاينة للمقصورة — ترتبط بـ VHAL عند توفر خصائص التكييف", "Preview controls — binds to VHAL when cabin climate signals exist"),
                        color = colors.muted,
                        fontSize = ssp(10.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            GlassCard(
                colors = colors,
                accentBorder = if (state.acPowerOn) rightAccent.copy(alpha = 0.55f) else colors.border,
                modifier = Modifier.weight(0.28f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sdp(10)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                        Text(
                            tr(ar, "منطقة الراكب", "Passenger Zone"),
                            color = colors.text,
                            fontSize = ssp(14),
                            fontWeight = FontWeight.Bold
                        )
                        if (state.acSyncOn) {
                            Text("SYNC", color = colors.emerald, fontSize = ssp(10), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    TempZoneDialCard(
                        temp = state.acRightTemp,
                        accent = if (state.acPowerOn) rightAccent else colors.muted,
                        colors = colors,
                        onMinus = { actions.onAdjustAcRight(-0.5f) },
                        onPlus = { actions.onAdjustAcRight(0.5f) }
                    )

                    HorizontalDivider(color = colors.borderSoft)

                    SeatLevelControl(
                        label = tr(ar, "تدفئة مقعد الراكب", "Passenger Seat Heat"),
                        level = state.seatHeatRightLevel,
                        accent = colors.amber,
                        icon = Icons.Rounded.Whatshot,
                        colors = colors,
                        onSelect = { actions.onSetSeatHeatRight(it) }
                    )
                    SeatLevelControl(
                        label = tr(ar, "تبريد / تهوية المقعد", "Seat Ventilation"),
                        level = state.seatVentRightLevel,
                        accent = colors.cyan,
                        icon = Icons.Rounded.Air,
                        colors = colors,
                        onSelect = { actions.onSetSeatVentRight(it) }
                    )

                    HorizontalDivider(color = colors.borderSoft)

                    Text(
                        tr(ar, "أوضاع سريعة", "Quick Presets"),
                        color = colors.muted,
                        fontSize = ssp(11.5f),
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                        StatusPill(
                            label = tr(ar, "تبريد أقصى", "MAX Cool"),
                            accent = colors.cyan,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            onClick = { actions.onApplyClimatePreset("max_cool") }
                        )
                        StatusPill(
                            label = tr(ar, "تدفئة", "Warm"),
                            accent = colors.amber,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            onClick = { actions.onApplyClimatePreset("warm") }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                        StatusPill(
                            label = tr(ar, "مريح", "Comfort"),
                            accent = colors.emerald,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            onClick = { actions.onApplyClimatePreset("comfort") }
                        )
                        StatusPill(
                            label = tr(ar, "توفير", "ECO"),
                            accent = colors.emerald,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            onClick = { actions.onApplyClimatePreset("eco") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TempZoneDialCard(
    temp: Float,
    accent: Color,
    colors: CockpitThemeColors,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = sdp(6), vertical = sdp(8)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(sdp(42)).clip(CircleShape).background(colors.bgBottom.copy(alpha = 0.6f))
        ) {
            Icon(Icons.Rounded.Remove, null, tint = colors.text, modifier = Modifier.size(idp(22)))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTemp1(temp),
                color = accent,
                fontSize = ssp(30),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text("°C", color = colors.muted, fontSize = ssp(11.5f), fontWeight = FontWeight.SemiBold)
        }
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(sdp(42)).clip(CircleShape).background(colors.bgBottom.copy(alpha = 0.6f))
        ) {
            Icon(Icons.Rounded.Add, null, tint = colors.text, modifier = Modifier.size(idp(22)))
        }
    }
}

@Composable
private fun SeatLevelControl(
    label: String,
    level: Int,
    accent: Color,
    icon: ImageVector,
    colors: CockpitThemeColors,
    onSelect: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sdp(4))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(5))) {
                Icon(icon, null, tint = if (level > 0) accent else colors.muted, modifier = Modifier.size(idp(17)))
                Text(label, color = colors.text, fontSize = ssp(11.5f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(if (level == 0) "OFF" else "$level/3", color = if (level > 0) accent else colors.muted, fontSize = ssp(11), fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
            for (i in 0..3) {
                val active = level == i
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(sdp(26))
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active && i > 0) accent.copy(alpha = 0.34f) else if (active) colors.borderSoft else Color.Transparent)
                        .border(1.dp, if (active && i > 0) accent else colors.borderSoft, RoundedCornerShape(8.dp))
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (i == 0) "0" else "$i", color = if (active && i > 0) accent else colors.muted, fontSize = ssp(11.5f), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/* ==================== 1. NAVIGATION SCREEN ==================== */
@Composable
private fun NavigationScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    isOverspeed: Boolean,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val reactive = speedReactiveColor(state.speedKmh.toFloat(), state.speedLimitKmh, isOverspeed, colors)
    Box(modifier = Modifier.fillMaxSize()) {
        LiveOsmMapFrame(isDark = state.isDark, modifier = Modifier.fillMaxSize())

        GlassCard(
            colors = colors,
            contentPadding = PaddingValues(sdp(10)),
            modifier = Modifier.align(Alignment.TopStart).padding(sdp(12)).widthIn(min = sdp(260), max = sdp(360))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                Icon(Icons.Rounded.Search, null, tint = colors.cyan, modifier = Modifier.size(idp(20)))
                TextField(
                    value = state.navQuery,
                    onValueChange = { actions.onNavQueryChange(it) },
                    placeholder = { Text(tr(ar, "ابحث عن وجهة أو شاحن…", "Search destination or charger…"), color = colors.muted, fontSize = ssp(12.5f)) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = colors.text,
                        unfocusedTextColor = colors.text,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                StatusPill(
                    label = tr(ar, "محطات الشحن", "EV Chargers"),
                    accent = if (state.showEvChargers) colors.emerald else colors.muted,
                    colors = colors,
                    icon = Icons.Rounded.EvStation,
                    selected = state.showEvChargers,
                    onClick = { actions.onToggleEvChargers() }
                )
                StatusPill(
                    label = tr(ar, "موقعي", "My Location"),
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.MyLocation
                )
            }
        }

        GlassCard(
            colors = colors,
            accentBorder = colors.cyan,
            modifier = Modifier.align(Alignment.TopEnd).padding(sdp(12)).widthIn(min = sdp(230), max = sdp(300))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
                Icon(Icons.Rounded.KeyboardArrowRight, null, tint = colors.cyan, modifier = Modifier.size(idp(34)))
                Column {
                    Text(state.navTurnText, color = colors.text, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                    Text(state.navStreet, color = colors.muted, fontSize = ssp(12))
                }
            }
        }

        GlassCard(
            colors = colors,
            accentBorder = reactive.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(sdp(12))
                .fillMaxWidth(0.92f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sdp(14))
            ) {
                CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = idp(48)) { actions.onShowSpeedDialog(true) }
                Column {
                    Text("${state.speedKmh}", color = reactive, fontSize = ssp(26), fontWeight = FontWeight.ExtraBold)
                    Text(tr(ar, "كم/س", "km/h"), color = colors.muted, fontSize = ssp(11))
                }
                Column {
                    Text("${state.navEtaMin} ${tr(ar, "دقيقة", "min")}", color = colors.emerald, fontSize = ssp(16), fontWeight = FontWeight.ExtraBold)
                    Text("${state.navRemainingKm} ${tr(ar, "كم متبقي", "km left")}", color = colors.muted, fontSize = ssp(12))
                }
                StatusPill(
                    label = tr(ar, "التكييف", "Climate"),
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.Thermostat,
                    onClick = { actions.onSelectTab(11) }
                )
                StatusPill(
                    label = tr(ar, "الكاميرات", "Cameras"),
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.Videocam,
                    onClick = { actions.onSelectTab(6) }
                )
                StatusPill(
                    label = tr(ar, "إغلاق", "Back"),
                    accent = colors.amber,
                    colors = colors,
                    onClick = { actions.onSelectTab(0) }
                )
            }
        }
    }
}

/* ==================== 2. VEHICLE STATUS SCREEN (car_xray_3d) ==================== */
@Composable
private fun VehicleStatusScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    Row(
        modifier = Modifier.fillMaxSize().padding(sdp(12)),
        horizontalArrangement = Arrangement.spacedBy(sdp(12))
    ) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(sdp(9))
            ) {
                Text(tr(ar, "الأنظمة والحساسات", "Systems & Sensors"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                MetricLine(tr(ar, "حرارة سائل التبريد", "Coolant Temp"), "${state.coolantTempC}°C", colors.cyan, colors)
                MetricLine(tr(ar, "بطارية 12V", "12V Battery"), "${state.voltage12v} V", colors.emerald, colors)
                MetricLine(tr(ar, "حرارة البطارية", "HV Pack Temp"), "${state.batteryTempC}°C", colors.amber, colors)
                MetricLine(tr(ar, "صحة البطارية SOH", "Battery SOH"), "${state.sohPercent}%", colors.emerald, colors)
                HorizontalDivider(color = colors.borderSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(sdp(6)), modifier = Modifier.fillMaxWidth()) {
                    StatusPill(
                        label = tr(ar, if (state.doorsLocked) "مقفلة" else "مفتوحة", if (state.doorsLocked) "Locked" else "Open"),
                        accent = if (state.doorsLocked) colors.emerald else colors.amber,
                        colors = colors,
                        icon = if (state.doorsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        onClick = { actions.onToggleDoors() },
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        label = tr(ar, "الأنوار", "Lights"),
                        accent = colors.cyan,
                        colors = colors,
                        icon = Icons.Rounded.LightMode,
                        onClick = { actions.onToggleLights() },
                        modifier = Modifier.weight(1f)
                    )
                }
                StatusPill(
                    label = tr(ar, "التحكم بالتكييف والمقصورة", "Open Climate Controls"),
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.Thermostat,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { actions.onSelectTab(11) }
                )
            }
        }

        Box(modifier = Modifier.weight(0.44f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.car_xray_3d),
                contentDescription = "X-Ray Chery eQ7",
                modifier = Modifier.fillMaxHeight(0.88f).fillMaxWidth(0.82f),
                contentScale = ContentScale.Fit
            )
            val tiresAvailable = state.dataSource == "demo" || state.liveTiresAvailable
            TireBadge(state.tiresBar[0], state.tiresTemp[0], colors, Modifier.align(Alignment.TopStart).padding(top = sdp(32), start = sdp(14)), available = tiresAvailable)
            TireBadge(state.tiresBar[1], state.tiresTemp[1], colors, Modifier.align(Alignment.TopEnd).padding(top = sdp(32), end = sdp(14)), available = tiresAvailable)
            TireBadge(state.tiresBar[2], state.tiresTemp[2], colors, Modifier.align(Alignment.BottomStart).padding(bottom = sdp(32), start = sdp(14)), available = tiresAvailable)
            TireBadge(state.tiresBar[3], state.tiresTemp[3], colors, Modifier.align(Alignment.BottomEnd).padding(bottom = sdp(32), end = sdp(14)), available = tiresAvailable)
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(sdp(9))
            ) {
                Text(tr(ar, "الأبواب والكاميرات", "Doors & Cameras"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                MetricLine(tr(ar, "جميع الأبواب", "All Doors"), tr(ar, "مغلقة بإحكام", "All Closed"), colors.emerald, colors)
                MetricLine(tr(ar, "الصندوق الخلفي", "Trunk"), tr(ar, "مغلق", "Closed"), colors.emerald, colors)
                MetricLine(tr(ar, "العداد الكلي", "Odometer"), "${state.odometerKm} كم", colors.cyan, colors)
                Spacer(modifier = Modifier.height(sdp(6)))
                StatusPill(
                    label = tr(ar, "فتح الكاميرات 360°", "Open 360° Cameras"),
                    accent = colors.cyan,
                    colors = colors,
                    icon = Icons.Rounded.Videocam,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { actions.onSelectTab(6) }
                )
                StatusPill(
                    label = tr(ar, "تقرير فحص VHAL", "VHAL Probe Report"),
                    accent = colors.emerald,
                    colors = colors,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { actions.onSelectTab(9) }
                )
            }
        }
    }
}

@Composable
private fun TireBadge(bar: Float, temp: Int, colors: CockpitThemeColors, modifier: Modifier = Modifier, available: Boolean = true) {
    val accent = if (available && bar > 0f) colors.emerald else colors.amber
    GlassCard(colors = colors, accentBorder = accent, contentPadding = PaddingValues(sdp(9)), modifier = modifier) {
        Text(if (available && bar > 0f) "$bar bar" else "--", color = accent, fontSize = ssp(14), fontWeight = FontWeight.ExtraBold)
        Text(if (available && bar > 0f) "$temp°C" else "--", color = colors.muted, fontSize = ssp(11.5f))
    }
}

@Composable
private fun MetricLine(label: String, value: String, accent: Color, colors: CockpitThemeColors) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = sdp(3)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.muted, fontSize = ssp(12.5f), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = accent, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/* ==================== 3. ENERGY FLOW SCREEN (car_energy_3d) ==================== */
@Composable
private fun EnergyFlowScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.56f).fillMaxHeight()) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(sdp(8))) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(ar, "تدفق الطاقة الحي", "Live Energy Flow"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                        Text(if (state.dataSource == "demo" || state.livePowerAvailable) "${state.powerKw} kW" else "--", color = colors.cyan, fontSize = ssp(16), fontWeight = FontWeight.ExtraBold)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(sdp(150)), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.car_energy_3d),
                            contentDescription = "Energy Flow Chassis",
                            modifier = Modifier.fillMaxHeight(0.92f).fillMaxWidth(0.72f),
                            contentScale = ContentScale.Fit
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawRoundRect(
                                color = colors.emerald.copy(alpha = 0.22f),
                                topLeft = Offset(cx - 46f, cy - 28f),
                                size = Size(92f, 56f),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            drawLine(colors.cyan, Offset(cx, cy - 34f), Offset(cx, cy - 72f), strokeWidth = 5f, cap = StrokeCap.Round)
                            drawLine(colors.emerald, Offset(cx, cy + 34f), Offset(cx, cy + 72f), strokeWidth = 5f, cap = StrokeCap.Round)
                        }
                    }
                    Text(tr(ar, "تاريخ الاستهلاك (kWh/100km)", "Consumption History"), color = colors.muted, fontSize = ssp(12))
                    SmoothAreaLineChart(
                        values = listOf(14.8f, 13.9f, 14.5f, 12.8f, 13.4f, 15.1f, state.currentTripEff),
                        lineColor = colors.cyan,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().height(sdp(76))
                    )
                }
            }

            GlassCard(colors = colors, modifier = Modifier.weight(0.44f).fillMaxHeight()) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sdp(8))
                ) {
                    Text(tr(ar, "توزيع استهلاك الطاقة", "Energy Distribution"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(14))) {
                        EnergyDonutChart(
                            segments = listOf(64f to colors.cyan, 18f to colors.amber, 10f to colors.emerald, 8f to colors.muted),
                            modifier = Modifier.size(idp(102))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(sdp(5))) {
                            LegendItem(tr(ar, "القيادة والمحرك 64%", "Driving 64%"), colors.cyan, colors)
                            LegendItem(tr(ar, "التكييف 18%", "Climate 18%"), colors.amber, colors)
                            LegendItem(tr(ar, "الاسترجاع 10%", "Regen 10%"), colors.emerald, colors)
                            LegendItem(tr(ar, "الأنظمة 8%", "Electronics 8%"), colors.muted, colors)
                        }
                    }
                    HorizontalDivider(color = colors.borderSoft)
                    Text(tr(ar, "حد الشحن: ${state.chargeLimitPercent}%", "Charge Limit: ${state.chargeLimitPercent}%"), color = colors.text, fontSize = ssp(13), fontWeight = FontWeight.Bold)
                    Slider(
                        value = state.chargeLimitPercent.toFloat(),
                        onValueChange = { actions.onSetChargeLimit(it.toInt()) },
                        valueRange = 50f..100f,
                        colors = SliderDefaults.colors(thumbColor = colors.emerald, activeTrackColor = colors.emerald)
                    )
                    Text(
                        tr(ar, "التكييف: ${if (state.acPowerOn) "يعمل" else "متوقف"} • اضغط للضبط", "Climate: ${if (state.acPowerOn) "ON" else "OFF"} • Tap to tune"),
                        color = colors.cyan,
                        fontSize = ssp(11.5f),
                        modifier = Modifier.clickable { actions.onSelectTab(11) }
                    )
                }
            }
        }

        GlassCard(colors = colors, contentPadding = PaddingValues(horizontal = sdp(16), vertical = sdp(10))) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(sdp(28))
            ) {
                SmallKpi(tr(ar, "المدى المتوقع", "Range"), "${state.rangeKm} كم", colors.emerald, colors)
                SmallKpi(tr(ar, "الشحن الحالي", "SoC"), "${state.socPercent}%", colors.cyan, colors)
                SmallKpi(tr(ar, "صحة البطارية", "SOH"), "${state.sohPercent}%", colors.emerald, colors)
                SmallKpi(tr(ar, "متوسط الرحلة", "Trip Avg"), "${state.currentTripEff} kWh", colors.amber, colors)
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color, colors: CockpitThemeColors) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
        Box(modifier = Modifier.size(sdp(10)).clip(CircleShape).background(color))
        Text(label, color = colors.text, fontSize = ssp(12))
    }
}

@Composable
private fun SmallKpi(label: String, value: String, accent: Color, colors: CockpitThemeColors) {
    Column {
        Text(label, color = colors.muted, fontSize = ssp(11.5f))
        Text(value, color = accent, fontSize = ssp(16), fontWeight = FontWeight.ExtraBold)
    }
}

/* ==================== 4. ADAS SAFETY SCREEN ==================== */
@Composable
private fun AdasSafetyScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    isOverspeed: Boolean,
    actions: CockpitActions
) {
    val ar = state.isArabic
    val systems = listOf(
        "LKA" to tr(ar, "حفظ المسار", "Lane Keep"),
        "ACC" to tr(ar, "مثبت متكيف", "Adaptive Cruise"),
        "BSD" to tr(ar, "النقطة العمياء", "Blind Spot"),
        "AEB" to tr(ar, "كبح طوارئ", "Auto Brake"),
        "TSR" to tr(ar, "قراءة اللوحات", "Traffic Signs"),
        "FCW" to tr(ar, "تحذير تصادم", "Collision Warn")
    )
    Row(modifier = Modifier.fillMaxSize().padding(sdp(12)), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(sdp(6))) {
                Text(tr(ar, "أنظمة مساعدة السائق", "Driver Assistance"), color = colors.text, fontSize = ssp(14.5f), fontWeight = FontWeight.Bold)
                systems.forEach { (code, name) ->
                    val on = state.adasStates[code] ?: false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) colors.emerald.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { actions.onToggleAdas(code) }
                            .padding(horizontal = sdp(10), vertical = sdp(8)),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(code, color = if (on) colors.emerald else colors.muted, fontSize = ssp(13), fontWeight = FontWeight.ExtraBold)
                            Text(name, color = colors.text, fontSize = ssp(11.5f))
                        }
                        Text(if (on) "ON" else "OFF", color = if (on) colors.emerald else colors.muted, fontSize = ssp(11.5f), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.44f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr(ar, "محاكاة الطريق والرادار", "Road & Radar Scene"), color = colors.text, fontSize = ssp(14.5f), fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AdasRoadCanvas(colors = colors, modifier = Modifier.fillMaxSize())
                    Image(
                        painter = painterResource(id = R.drawable.car_topdown_3d),
                        contentDescription = "Ego Vehicle",
                        modifier = Modifier.size(idp(90), idp(130)).align(Alignment.BottomCenter).padding(bottom = sdp(8)),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(tr(ar, "الطريق والسرعة", "Road & Speed"), color = colors.text, fontSize = ssp(14.5f), fontWeight = FontWeight.Bold)
                AnalogSpeedometerGauge(
                    speedKmh = state.speedKmh,
                    speedLimitKmh = state.speedLimitKmh,
                    isArabic = ar,
                    colors = colors,
                    overspeedActive = isOverspeed,
                    sizeDp = idp(132)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
                    CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = idp(50)) { actions.onShowSpeedDialog(true) }
                    Column {
                        Text(tr(ar, "مصدر الحد", "Source"), color = colors.muted, fontSize = ssp(11))
                        Text(state.speedLimitSource, color = colors.cyan, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                    }
                }
                StatusPill(
                    label = tr(ar, "إعدادات التنبيه", "Alert Settings"),
                    accent = colors.cyan,
                    colors = colors,
                    onClick = {
                        actions.onSelectSettingsSubTab(1)
                        actions.onSelectTab(8)
                    }
                )
            }
        }
    }
}

/* ==================== 5. TRIPS & TELEMETRY SCREEN ==================== */
@Composable
private fun TripsScreen(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    actions: CockpitActions
) {
    val ar = state.isArabic
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        GlassCard(colors = colors, contentPadding = PaddingValues(horizontal = sdp(14), vertical = sdp(10))) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(sdp(22)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallKpi(tr(ar, "مسافة الرحلة", "Distance"), "${state.currentTripDistKm} كم", colors.cyan, colors)
                SmallKpi(tr(ar, "متوسط السرعة", "Avg Speed"), "${state.currentTripAvgSpeed} كم/س", colors.emerald, colors)
                SmallKpi(tr(ar, "أعلى سرعة", "Max Speed"), "${state.currentTripMaxSpeed} كم/س", colors.amber, colors)
                SmallKpi(tr(ar, "CO₂ الموفّر", "CO₂ Saved"), "${state.co2SavedKg.toInt()} كغ", colors.emerald, colors)
                SmallKpi(tr(ar, "العداد الكلي", "Odometer"), "${state.odometerKm} كم", colors.text, colors)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.55f).fillMaxHeight()) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(sdp(8))) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(ar, "منحنى السرعة والطاقة", "Speed & Power Telemetry"), color = colors.text, fontSize = ssp(14.5f), fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                            StatusPill(
                                label = if (state.tripRecording) tr(ar, "إيقاف", "Stop") else tr(ar, "بدء التسجيل", "Start"),
                                accent = if (state.tripRecording) colors.red else colors.emerald,
                                colors = colors,
                                onClick = { if (state.tripRecording) actions.onStopTrip() else actions.onStartTrip() }
                            )
                            StatusPill(
                                label = "CSV",
                                accent = colors.cyan,
                                colors = colors,
                                icon = Icons.Rounded.Download,
                                onClick = { actions.onExportCsv() }
                            )
                        }
                    }
                    SmoothAreaLineChart(
                        values = listOf(0f, 34f, 52f, 70f, 88f, 64f, 45f, 78f, 56f, state.speedKmh.toFloat()),
                        secondaryValues = listOf(6f, 20f, 18f, 32f, -10f, 14f, -14f, 22f, 12f, state.powerKw),
                        lineColor = colors.cyan,
                        secondaryColor = colors.emerald,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().height(sdp(108))
                    )
                    Text(tr(ar, "إحصائية الأسبوع", "Weekly Summary"), color = colors.muted, fontSize = ssp(12))
                    WeeklyBarChart(
                        bars = listOf("السبت" to 42f, "الأحد" to 64f, "الاثنين" to 38f, "الثلاثاء" to 72f, "الأربعاء" to 51f),
                        colors = colors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GlassCard(colors = colors, modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                Text(tr(ar, "سجل الرحلات", "Trip History"), color = colors.text, fontSize = ssp(14.5f), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(sdp(8)))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(sdp(8))) {
                    items(state.trips, key = { it.id }) { trip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.bgBottom.copy(alpha = 0.55f))
                                .border(1.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                                .clickable { actions.onOpenTripDetails(trip.id) }
                                .padding(sdp(11)),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(trip.routeTitle, color = colors.text, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${trip.dateLabel} • ${trip.durationMin} د", color = colors.muted, fontSize = ssp(11.5f))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${trip.distanceKm} كم", color = colors.cyan, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold)
                                Text("${trip.efficiencyKwh} kWh", color = colors.emerald, fontSize = ssp(11.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ==================== 6. CAMERAS 360 SCREEN ==================== */
@Composable
private fun CamerasScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    val lenses = listOf("360°", tr(ar, "أمامية", "Front"), tr(ar, "خلفية", "Rear"), tr(ar, "يمين", "Right"), tr(ar, "يسار", "Left"))
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sdp(8))
        ) {
            StatusPill(tr(ar, "رجوع", "Back"), colors.muted, colors, icon = Icons.Rounded.ArrowBack, onClick = { actions.onSelectTab(2) })
            lenses.forEach { lens ->
                StatusPill(
                    label = lens,
                    accent = if (state.cameraLens == lens) colors.cyan else colors.muted,
                    colors = colors,
                    selected = state.cameraLens == lens,
                    onClick = { actions.onSelectCameraLens(lens) }
                )
            }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.32f).fillMaxHeight()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.car_topdown_3d),
                        contentDescription = "360 View",
                        modifier = Modifier.fillMaxHeight(0.84f),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            GlassCard(colors = colors, modifier = Modifier.weight(0.68f).fillMaxHeight()) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A141F)).clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawLine(colors.red.copy(alpha = 0.7f), Offset(w * 0.25f, h * 0.92f), Offset(w * 0.36f, h * 0.45f), strokeWidth = 5f)
                        drawLine(colors.red.copy(alpha = 0.7f), Offset(w * 0.75f, h * 0.92f), Offset(w * 0.64f, h * 0.45f), strokeWidth = 5f)
                        drawLine(colors.amber.copy(alpha = 0.7f), Offset(w * 0.31f, h * 0.70f), Offset(w * 0.69f, h * 0.70f), strokeWidth = 3f)
                        drawLine(colors.emerald.copy(alpha = 0.7f), Offset(w * 0.35f, h * 0.50f), Offset(w * 0.65f, h * 0.50f), strokeWidth = 3f)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Videocam, null, tint = colors.cyan, modifier = Modifier.size(idp(42)))
                        Text(tr(ar, "بث معاينة • ${state.cameraLens}", "Camera Preview • ${state.cameraLens}"), color = colors.text, fontSize = ssp(16), fontWeight = FontWeight.Bold)
                        Text(tr(ar, "اربط قناة كاميرا المركبة لعرض البث المباشر", "Bind vehicle camera feed to display live video"), color = colors.muted, fontSize = ssp(12))
                    }
                }
            }
        }
    }
}

/* ==================== 7. MEDIA PLAYER SCREEN ==================== */
@Composable
private fun MediaPlayerScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    val tracks = listOf(
        "طريق السفر" to "موسيقى هادئة",
        "أضواء المدينة" to "لو-فاي ليلي",
        "نسيم الخليج" to "مقطوعة آلية",
        "بودكاست التقنية" to "الحلقة 42"
    )
    Row(modifier = Modifier.fillMaxSize().padding(sdp(12)), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.58f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                    StatusPill("Bluetooth", colors.cyan, colors, selected = state.mediaSource == "Bluetooth")
                    StatusPill("FM Radio", colors.muted, colors)
                    StatusPill("USB", colors.muted, colors)
                    StatusPill("Spotify", colors.emerald, colors)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(16)), modifier = Modifier.padding(vertical = sdp(10))) {
                    RoadCoverArt(modifier = Modifier.size(idp(126)))
                    Column(verticalArrangement = Arrangement.spacedBy(sdp(6))) {
                        Text(state.mediaTitle, color = colors.text, fontSize = ssp(21), fontWeight = FontWeight.ExtraBold)
                        Text(state.mediaArtist, color = colors.muted, fontSize = ssp(14))
                        StatusPill(state.mediaSource, colors.emerald, colors)
                    }
                }
                AnimatedMediaWaveBar(playing = state.mediaPlaying, colors = colors, modifier = Modifier.fillMaxWidth().height(sdp(36)))
                LinearProgressIndicator(
                    progress = { state.mediaProgress },
                    color = colors.cyan,
                    trackColor = colors.borderSoft,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(sdp(14)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { actions.onToggleShuffle() }) { Icon(Icons.Rounded.Shuffle, null, tint = if (state.mediaShuffle) colors.cyan else colors.muted, modifier = Modifier.size(idp(22))) }
                    IconButton(onClick = { actions.onPrevTrack() }) { Icon(Icons.Rounded.SkipPrevious, null, tint = colors.text, modifier = Modifier.size(idp(30))) }
                    Box(
                        modifier = Modifier.size(idp(56)).clip(CircleShape).background(colors.cyan).clickable { actions.onToggleMediaPlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (state.mediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF06101A), modifier = Modifier.size(idp(32)))
                    }
                    IconButton(onClick = { actions.onNextTrack() }) { Icon(Icons.Rounded.SkipNext, null, tint = colors.text, modifier = Modifier.size(idp(30))) }
                    IconButton(onClick = { actions.onToggleRepeat() }) { Icon(Icons.Rounded.Repeat, null, tint = if (state.mediaRepeat) colors.cyan else colors.muted, modifier = Modifier.size(idp(22))) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.VolumeUp, null, tint = colors.muted, modifier = Modifier.size(idp(20)))
                    Slider(
                        value = state.mediaVolume,
                        onValueChange = { actions.onVolumeChange(it) },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = colors.cyan, activeTrackColor = colors.cyan)
                    )
                }
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.42f).fillMaxHeight()) {
            Text(tr(ar, "قائمة التشغيل", "Playlist"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(sdp(8)))
            Column(verticalArrangement = Arrangement.spacedBy(sdp(8)), modifier = Modifier.verticalScroll(rememberScrollState())) {
                tracks.forEach { (title, artist) ->
                    val current = title == state.mediaTitle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (current) colors.cyan.copy(alpha = 0.16f) else colors.bgBottom.copy(alpha = 0.45f))
                            .clickable { actions.onNextTrack() }
                            .padding(sdp(12)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(sdp(10))
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = if (current) colors.cyan else colors.muted, modifier = Modifier.size(idp(20)))
                        Column {
                            Text(title, color = colors.text, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold)
                            Text(artist, color = colors.muted, fontSize = ssp(11.5f))
                        }
                    }
                }
            }
        }
    }
}

/* ==================== 8. SETTINGS SCREEN (2 Sub-Tabs + UI Scale Mode) ==================== */
@Composable
private fun SettingsScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        GlassCard(colors = colors, contentPadding = PaddingValues(sdp(6))) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                SettingsSubTabButton(
                    label = tr(ar, "العرض وحجم الواجهة والمقصورة", "Display, Size & Cabin"),
                    icon = Icons.Rounded.Tune,
                    selected = state.settingsSubTab == 0,
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { actions.onSelectSettingsSubTab(0) }
                )
                SettingsSubTabButton(
                    label = tr(ar, "السلامة والأزرار وفحص VHAL", "Safety, Steering & VHAL"),
                    icon = Icons.Rounded.Shield,
                    selected = state.settingsSubTab == 1,
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { actions.onSelectSettingsSubTab(1) }
                )
            }
        }

        if (state.settingsSubTab == 0) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
                GlassCard(colors = colors, modifier = Modifier.weight(0.52f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(sdp(10))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(7))) {
                            Icon(Icons.Rounded.FormatSize, null, tint = colors.cyan, modifier = Modifier.size(idp(22)))
                            Text(tr(ar, "حجم الأيقونات والنصوص", "Icon & Text Size"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                            UiScaleMode.values().forEach { mode ->
                                val active = state.uiScaleMode == mode
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) colors.cyan.copy(alpha = 0.22f) else colors.bgBottom.copy(alpha = 0.55f))
                                        .border(if (active) 2.dp else 1.dp, if (active) colors.cyan else colors.borderSoft, RoundedCornerShape(14.dp))
                                        .clickable { actions.onSelectUiScale(mode) }
                                        .padding(vertical = sdp(10), horizontal = sdp(6)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(sdp(4))
                                ) {
                                    Icon(
                                        Icons.Rounded.DirectionsCar,
                                        null,
                                        tint = if (active) colors.cyan else colors.muted,
                                        modifier = Modifier.size((18f * mode.iconFactor).dp)
                                    )
                                    Text(
                                        text = tr(ar, mode.labelAr, mode.labelEn),
                                        color = if (active) colors.text else colors.muted,
                                        fontSize = (12f * mode.textFactor).coerceAtMost(16.5f).sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(mode.percentLabel, color = if (active) colors.emerald else colors.muted, fontSize = ssp(10.5f))
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSoft)

                        Text(tr(ar, "اللغة والمظهر", "Language & Theme"), color = colors.text, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                            StatusPill(
                                label = tr(ar, "اللغة: العربية", "Language: English"),
                                accent = colors.cyan,
                                colors = colors,
                                icon = Icons.Rounded.Translate,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onToggleArabic() }
                            )
                            StatusPill(
                                label = tr(ar, if (state.isDark) "المظهر: ليلي" else "المظهر: نهاري", if (state.isDark) "Theme: Dark" else "Theme: Light"),
                                accent = colors.amber,
                                colors = colors,
                                icon = if (state.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onToggleTheme() }
                            )
                        }

                        HorizontalDivider(color = colors.borderSoft)

                        Text(tr(ar, "مصدر بيانات السيارة", "Telemetry Data Source"), color = colors.text, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                            listOf(
                                "demo" to tr(ar, "محاكاة", "Demo"),
                                "auto" to tr(ar, "تلقائي", "Auto"),
                                "car" to tr(ar, "المركبة فقط", "Car Only")
                            ).forEach { (src, lbl) ->
                                StatusPill(
                                    label = lbl,
                                    accent = if (state.dataSource == src) colors.emerald else colors.muted,
                                    colors = colors,
                                    selected = state.dataSource == src,
                                    modifier = Modifier.weight(1f),
                                    onClick = { actions.onSetDataSource(src) }
                                )
                            }
                        }
                    }
                }

                GlassCard(colors = colors, modifier = Modifier.weight(0.48f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(sdp(4))
                    ) {
                        Text(tr(ar, "النظام والتشغيل", "System & Behavior"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(sdp(2)))
                        Eq7ToggleRow(tr(ar, "التشغيل التلقائي عند الإقلاع", "Auto-start on boot"), null, state.autoStartEnabled, colors) { actions.onToggleAutoStart(it) }
                        Eq7ToggleRow(tr(ar, "شاشة HUD العائمة فوق التطبيقات", "Floating HUD Overlay"), tr(ar, "تظهر فوق الخرائط والتطبيقات", "Stays visible over navigation apps"), state.hudOverlayEnabled, colors) { actions.onToggleHudOverlay(it) }
                        Eq7ToggleRow(tr(ar, "التنبيهات الصوتية", "Voice Alerts"), null, state.voiceAlertsEnabled, colors) { actions.onToggleVoiceAlerts(it) }
                        Eq7ToggleRow(tr(ar, "تسجيل الرحلات تلقائياً", "Auto-record Trips"), null, state.autoRecordTrips, colors) { actions.onToggleAutoRecordTrips(it) }
                        Eq7ToggleRow(tr(ar, "قفل الإعدادات أثناء القيادة", "Lock Settings While Driving"), null, state.lockWhileDriving, colors) { actions.onToggleLockWhileDriving(it) }
                        Spacer(modifier = Modifier.height(sdp(8)))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                            StatusPill(
                                label = tr(ar, "تبويب التكييف", "Open Climate"),
                                accent = colors.cyan,
                                colors = colors,
                                icon = Icons.Rounded.Thermostat,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onSelectTab(11) }
                            )
                            StatusPill(
                                label = tr(ar, "إغلاق التطبيق", "Exit App"),
                                accent = colors.red,
                                colors = colors,
                                icon = Icons.Rounded.PowerSettingsNew,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onExitApp() }
                            )
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
                GlassCard(colors = colors, modifier = Modifier.weight(0.50f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(sdp(8))
                    ) {
                        Text(tr(ar, "تنبيه تجاوز السرعة", "Overspeed Alerts"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                        Eq7ToggleRow(tr(ar, "تفعيل تنبيه تجاوز السرعة", "Enable Overspeed Warning"), null, state.overspeedEnabled, colors) { actions.onToggleOverspeed(it) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(tr(ar, "هامش التجاوز", "Tolerance"), color = colors.muted, fontSize = ssp(13))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                                StatusPill("−", colors.cyan, colors, onClick = { actions.onAdjustTolerance(-1) })
                                Text("+${state.overspeedToleranceKmh} كم/س", color = colors.text, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold)
                                StatusPill("+", colors.cyan, colors, onClick = { actions.onAdjustTolerance(1) })
                            }
                        }

                        HorizontalDivider(color = colors.borderSoft)

                        Text(tr(ar, "مصدر حد السرعة: ${state.speedLimitSource}", "Speed Limit Source: ${state.speedLimitSource}"), color = colors.text, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(6))) {
                            listOf("OSM", "Manual", "TSR").forEach { src ->
                                StatusPill(
                                    label = src,
                                    accent = if (state.speedLimitSource == src) colors.cyan else colors.muted,
                                    colors = colors,
                                    selected = state.speedLimitSource == src,
                                    modifier = Modifier.weight(1f),
                                    onClick = { actions.onSetSpeedLimitSource(src) }
                                )
                            }
                        }
                        if (state.speedLimitSource == "Manual") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(tr(ar, "الحد اليدوي", "Manual Limit"), color = colors.muted, fontSize = ssp(13))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                                    StatusPill("−10", colors.amber, colors, onClick = { actions.onAdjustManualLimit(-10) })
                                    Text("${state.manualLimitKmh}", color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.ExtraBold)
                                    StatusPill("+10", colors.amber, colors, onClick = { actions.onAdjustManualLimit(10) })
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSoft)

                        Text(tr(ar, "تشخيص VHAL / CarProbe", "VHAL / CarProbe Diagnostics"), color = colors.text, fontSize = ssp(14), fontWeight = FontWeight.Bold)
                        Text(
                            tr(
                                ar,
                                "الحالة: ${state.vhalStatusText} • المصدر: ${state.telemetrySource} • خصائص: ${state.vhalPropertyCount} • ADAS: ${state.adasPropertyCount}",
                                "Status: ${state.vhalStatusText} • Src: ${state.telemetrySource} • Props: ${state.vhalPropertyCount} • ADAS: ${state.adasPropertyCount}"
                            ),
                            color = colors.muted,
                            fontSize = ssp(12)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                            StatusPill(
                                label = tr(ar, "تقرير VHAL", "VHAL Report"),
                                accent = colors.emerald,
                                colors = colors,
                                icon = Icons.Rounded.CheckCircle,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onSelectTab(9) }
                            )
                            StatusPill(
                                label = tr(ar, "تصدير .log", "Export .log"),
                                accent = colors.cyan,
                                colors = colors,
                                icon = Icons.Rounded.Download,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onExportProbeLog() }
                            )
                        }
                        StatusPill(
                            label = if (state.missingPermissionsCount == 0) {
                                tr(ar, "الصلاحيات مكتملة", "Permissions OK")
                            } else {
                                tr(ar, "منح الصلاحيات (${state.missingPermissionsCount})", "Grant Permissions (${state.missingPermissionsCount})")
                            },
                            accent = if (state.missingPermissionsCount == 0) colors.emerald else colors.amber,
                            colors = colors,
                            icon = Icons.Rounded.Shield,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { actions.onRequestPermissions() }
                        )
                    }
                }

                GlassCard(colors = colors, modifier = Modifier.weight(0.50f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sdp(6))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(ar, "أزرار عجلة القيادة", "Steering Wheel Keys"), color = colors.text, fontSize = ssp(15), fontWeight = FontWeight.Bold)
                            StatusPill(tr(ar, "إعادة ضبط", "Reset"), colors.amber, colors, onClick = { actions.onResetKeys() })
                        }
                        SteeringWheelGraphic(state.learningBindingId, colors, modifier = Modifier.size(idp(154)))
                        state.keyBindings.forEach { kb ->
                            val learning = state.learningBindingId == kb.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (learning) colors.cyan.copy(alpha = 0.22f) else colors.bgBottom.copy(alpha = 0.50f))
                                    .clickable { actions.onStartKeyLearn(kb.id) }
                                    .padding(horizontal = sdp(10), vertical = sdp(8)),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr(ar, kb.buttonLabelAr, kb.buttonLabelEn), color = colors.text, fontSize = ssp(12.5f), fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (learning) tr(ar, "اضغط زر المقود…", "Press key…") else "Code ${kb.keyCode} → ${kb.actionId}",
                                    color = if (learning) colors.cyan else colors.muted,
                                    fontSize = ssp(11.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSubTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.cyan.copy(alpha = 0.22f) else Color.Transparent)
            .border(1.dp, if (selected) colors.cyan else colors.borderSoft, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = sdp(12), vertical = sdp(9)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (selected) colors.cyan else colors.muted, modifier = Modifier.size(idp(19)))
        Spacer(modifier = Modifier.width(sdp(6)))
        Text(
            text = label,
            color = if (selected) colors.text else colors.muted,
            fontSize = ssp(13),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ==================== 9. VHAL / CARPROBE REPORT SCREEN ==================== */
@Composable
private fun VhalReportScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    val demo = state.dataSource == "demo"
    val rows = listOf(
        Triple("PERF_VEHICLE_SPEED", if (demo || state.liveSpeedAvailable) "${state.speedKmh} km/h" else "--", state.liveSpeedAvailable),
        Triple("EV_BATTERY_LEVEL", if (demo || state.liveSocAvailable) "${state.socPercent}%" else "--", state.liveSocAvailable),
        Triple("RANGE_REMAINING", if (demo || state.liveRangeAvailable) "${state.rangeKm} km" else "--", state.liveRangeAvailable),
        Triple("GEAR_SELECTION", if (demo || state.liveGearAvailable) state.gear else "--", state.liveGearAvailable),
        Triple("ENV_OUTSIDE_TEMPERATURE", if (demo || state.liveOutsideTempAvailable) "${state.outsideTempC}°C" else "--", state.liveOutsideTempAvailable),
        Triple("TIRE_PRESSURE_BAR", if (demo || state.liveTiresAvailable) state.tiresBar.joinToString(" / ") else "--", state.liveTiresAvailable),
        Triple("ADAS_LKA_STATE", if (state.adasStates["LKA"] == true) "ACTIVE (UI)" else "OFF", false),
        Triple("ADAS_TSR_LIMIT", state.liveTsrLimitKmh?.let { "$it km/h" } ?: "--", state.liveTsrLimitKmh != null)
    )
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(sdp(8)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(tr(ar, "رجوع للإعدادات", "Back"), colors.muted, colors, icon = Icons.Rounded.ArrowBack, onClick = { actions.onSelectTab(8) })
            StatusPill(if (state.vhalConnected) tr(ar, "متصل", "Connected") else state.vhalStatusText, if (state.vhalConnected) colors.emerald else colors.amber, colors)
            StatusPill(tr(ar, "إعادة الفحص", "Refresh"), colors.cyan, colors, icon = Icons.Rounded.Refresh, onClick = { actions.onRefreshProbe() })
            StatusPill(tr(ar, "قراءة Raw Hex", "Raw Hex"), colors.amber, colors, icon = Icons.Rounded.Code, onClick = { actions.onShowHexDialog(true) })
            StatusPill(tr(ar, "تصدير .log", "Export .log"), colors.emerald, colors, icon = Icons.Rounded.Download, onClick = { actions.onExportProbeLog() })
        }

        GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(sdp(6))) {
                items(rows) { (prop, value, ok) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.bgBottom.copy(alpha = 0.50f))
                            .padding(horizontal = sdp(12), vertical = sdp(10)),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(prop, color = colors.text, fontFamily = FontFamily.Monospace, fontSize = ssp(12.5f), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(value, color = colors.cyan, fontSize = ssp(13), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(sdp(10)))
                        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null, tint = if (ok) colors.emerald else colors.amber, modifier = Modifier.size(idp(19)))
                    }
                }
                if (state.probeLog.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(sdp(6)))
                        HorizontalDivider(color = colors.borderSoft)
                        Spacer(modifier = Modifier.height(sdp(6)))
                        Text(
                            tr(ar, "سجل CarProbe / VHAL الفعلي (${state.probeLog.size})", "Live CarProbe / VHAL Log (${state.probeLog.size})"),
                            color = colors.cyan,
                            fontSize = ssp(12.5f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(state.probeLog) { line ->
                        Text(
                            text = line,
                            color = colors.muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = ssp(11.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.bgBottom.copy(alpha = 0.35f))
                                .padding(horizontal = sdp(10), vertical = sdp(5))
                        )
                    }
                }
            }
        }
    }
}

/* ==================== 10. TRIP DETAILS SCREEN ==================== */
@Composable
private fun TripDetailsScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    val trip = state.trips.firstOrNull { it.id == state.activeTripId } ?: state.trips.first()
    Column(modifier = Modifier.fillMaxSize().padding(sdp(12)), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(sdp(10)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(tr(ar, "رجوع", "Back"), colors.muted, colors, icon = Icons.Rounded.ArrowBack, onClick = { actions.onSelectTab(5) })
            Text(trip.routeTitle, color = colors.text, fontSize = ssp(17), fontWeight = FontWeight.ExtraBold)
            Text(trip.dateLabel, color = colors.muted, fontSize = ssp(13))
            StatusPill("CSV", colors.cyan, colors, icon = Icons.Rounded.Download, onClick = { actions.onExportCsv() })
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sdp(12))) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                LiveOsmMapFrame(isDark = state.isDark, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)))
            }
            GlassCard(colors = colors, modifier = Modifier.weight(0.55f).fillMaxHeight()) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(sdp(10))) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(sdp(18))) {
                        SmallKpi(tr(ar, "المسافة", "Distance"), "${trip.distanceKm} كم", colors.cyan, colors)
                        SmallKpi(tr(ar, "المدة", "Duration"), "${trip.durationMin} د", colors.text, colors)
                        SmallKpi(tr(ar, "المتوسط", "Avg"), "${trip.avgSpeed} كم/س", colors.emerald, colors)
                        SmallKpi(tr(ar, "الكفاءة", "Eff"), "${trip.efficiencyKwh} kWh", colors.amber, colors)
                    }
                    Text(tr(ar, "منحنى السرعة والطاقة", "Speed & Power Curves"), color = colors.muted, fontSize = ssp(12.5f))
                    SmoothAreaLineChart(
                        values = trip.speedSeries,
                        secondaryValues = trip.powerSeries,
                        lineColor = colors.cyan,
                        secondaryColor = colors.emerald,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().height(sdp(160))
                    )
                }
            }
        }
    }
}

/* ==================== OVERLAYS & DIALOGS ==================== */
@Composable
private fun VoiceAssistantOverlay(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    val samples = listOf(
        tr(ar, "«شغّل التكييف على 21»", "\"Set AC to 21\""),
        tr(ar, "«أقرب شاحن سريع»", "\"Nearest EV charger\""),
        tr(ar, "«افتح الملاحة»", "\"Open navigation\"")
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable { actions.onCloseVoice() },
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            colors = colors,
            accentBorder = colors.cyan,
            modifier = Modifier.widthIn(min = sdp(320), max = sdp(520)).padding(sdp(16)).clickable(enabled = false) {}
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sdp(12)), modifier = Modifier.fillMaxWidth()) {
                VoiceWaveformOrb(colors = colors, modifier = Modifier.size(idp(148)))
                Text(state.voiceStatusText, color = colors.cyan, fontSize = ssp(16), fontWeight = FontWeight.Bold)
                Text(state.voiceTranscript, color = colors.text, fontSize = ssp(14.5f), textAlign = TextAlign.Center)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                    samples.forEach { sample ->
                        StatusPill(sample, colors.emerald, colors, onClick = { actions.onVoiceSample(sample) })
                    }
                }
                StatusPill(tr(ar, "إغلاق", "Close"), colors.muted, colors, onClick = { actions.onCloseVoice() })
            }
        }
    }
}

@Composable
private fun InAppFloatingHudCard(
    state: CockpitUiState,
    colors: CockpitThemeColors,
    isOverspeed: Boolean,
    modifier: Modifier = Modifier,
    onClose: () -> Unit
) {
    val reactive = speedReactiveColor(state.speedKmh.toFloat(), state.speedLimitKmh, isOverspeed, colors)
    GlassCard(
        colors = colors,
        accentBorder = reactive,
        contentPadding = PaddingValues(horizontal = sdp(14), vertical = sdp(8)),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
            val hudDemo = state.dataSource == "demo"
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (hudDemo || state.liveSpeedAvailable) "${state.speedKmh}" else "--", color = reactive, fontSize = ssp(28), fontWeight = FontWeight.ExtraBold)
                Text("km/h", color = colors.muted, fontSize = ssp(10.5f))
            }
            CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = idp(38))
            Column {
                Text(if (hudDemo || state.liveSocAvailable) "${state.socPercent}%" else "--", color = colors.emerald, fontSize = ssp(13.5f), fontWeight = FontWeight.Bold)
                Text(if (hudDemo || state.liveRangeAvailable) "${state.rangeKm} km" else "--", color = colors.muted, fontSize = ssp(11))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(sdp(30))) {
                Icon(Icons.Rounded.Close, null, tint = colors.muted, modifier = Modifier.size(idp(18)))
            }
        }
    }
}

@Composable
private fun OverspeedWarningOverlay(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val ar = state.isArabic
    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(10.dp, colors.red.copy(alpha = 0.85f))
            .background(colors.red.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            colors = colors,
            accentBorder = colors.red,
            modifier = Modifier.widthIn(min = sdp(300), max = sdp(430)).padding(sdp(16))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sdp(10)), modifier = Modifier.fillMaxWidth()) {
                CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = idp(76))
                Text(tr(ar, "تحذير تجاوز السرعة", "OVERSPEED WARNING"), color = colors.red, fontSize = ssp(22), fontWeight = FontWeight.ExtraBold)
                Text(
                    tr(ar, "السرعة الحالية ${state.speedKmh} كم/س (الحد ${state.speedLimitKmh})", "Current ${state.speedKmh} km/h (Limit ${state.speedLimitKmh})"),
                    color = colors.text,
                    fontSize = ssp(14.5f),
                    textAlign = TextAlign.Center
                )
                StatusPill(tr(ar, "تأكيد وإسكات 30 ثانية", "Acknowledge (30s)"), colors.emerald, colors, icon = Icons.Rounded.CheckCircle, onClick = { actions.onSnoozeOverspeed() })
            }
        }
    }
}

@Composable
private fun HexRawDialog(state: CockpitUiState, colors: CockpitThemeColors, onDismiss: () -> Unit) {
    val hexLines = state.probeLog.filter { it.contains("0x", ignoreCase = true) }
    val hexBody = if (hexLines.isNotEmpty()) {
        hexLines.take(40).joinToString("\n")
    } else {
        tr(
            state.isArabic,
            "لا توجد خصائص Raw Hex مقروءة بعد. اضغط «إعادة الفحص» أثناء الاتصال بالسيارة.",
            "No Raw Hex properties read yet. Tap Refresh while connected to the car."
        )
    }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(colors = colors, accentBorder = colors.amber) {
            Text(tr(state.isArabic, "بيانات Raw Hex / ADAS", "Raw Hex / ADAS Bytes"), color = colors.text, fontSize = ssp(15.5f), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(sdp(8)))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sdp(280))
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    hexBody,
                    color = colors.cyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = ssp(12)
                )
            }
            Spacer(modifier = Modifier.height(sdp(10)))
            StatusPill(tr(state.isArabic, "إغلاق", "Close"), colors.cyan, colors, onClick = onDismiss)
        }
    }
}

@Composable
private fun SpeedSourceDialog(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Dialog(onDismissRequest = { actions.onShowSpeedDialog(false) }) {
        GlassCard(colors = colors, accentBorder = colors.cyan) {
            Text(tr(state.isArabic, "اختر مصدر حد السرعة", "Speed Limit Source"), color = colors.text, fontSize = ssp(15.5f), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(sdp(8)))
            Row(horizontalArrangement = Arrangement.spacedBy(sdp(8))) {
                listOf("OSM", "Manual", "TSR").forEach { src ->
                    StatusPill(src, if (state.speedLimitSource == src) colors.cyan else colors.muted, colors, selected = state.speedLimitSource == src, onClick = { actions.onSetSpeedLimitSource(src) })
                }
            }
            if (state.speedLimitSource == "Manual") {
                Spacer(modifier = Modifier.height(sdp(8)))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sdp(10))) {
                    StatusPill("−10", colors.amber, colors, onClick = { actions.onAdjustManualLimit(-10) })
                    Text("${state.manualLimitKmh} km/h", color = colors.text, fontSize = ssp(15.5f), fontWeight = FontWeight.Bold)
                    StatusPill("+10", colors.amber, colors, onClick = { actions.onAdjustManualLimit(10) })
                }
            }
            Spacer(modifier = Modifier.height(sdp(10)))
            StatusPill(tr(state.isArabic, "تم", "Done"), colors.emerald, colors, onClick = { actions.onShowSpeedDialog(false) })
        }
    }
}
