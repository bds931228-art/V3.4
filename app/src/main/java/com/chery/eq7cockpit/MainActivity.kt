package com.chery.eq7cockpit

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity(), CockpitActions {

    private val uiState = mutableStateOf(CockpitUiState())
    private val prefs by lazy { getSharedPreferences("chery_eq7_prefs", Context.MODE_PRIVATE) }
    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private val locationManager by lazy { getSystemService(Context.LOCATION_SERVICE) as LocationManager }

    private var lastLocation: Location? = null
    private var lastRealSpeedKmh: Int? = null
    private var locationListening = false
    private var autoPermissionPrompted = false

    private val carProbe by lazy {
        CarProbe(applicationContext) {
            runOnUiThread { syncProbeMeta() }
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissionStatus()
        if (hasLocationPermission()) {
            startLocationUpdatesIfPermitted()
        }
        val missing = uiState.value.missingPermissionsCount
        showBanner(
            if (missing == 0) "تم منح جميع الصلاحيات الأساسية"
            else "بقي $missing صلاحية غير ممنوحة — يمكن تفعيلها من إعدادات الشاشة"
        )
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            lastLocation = location
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    private val tracks = listOf(
        "طريق السفر" to "موسيقى هادئة",
        "أضواء المدينة" to "لو-فاي ليلي",
        "نسيم الخليج" to "مقطوعة آلية",
        "بودكاست التقنية" to "الحلقة 42"
    )
    private var trackIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadPersistedSettings()
        refreshPermissionStatus()
        carProbe.connect()
        startLocationUpdatesIfPermitted()

        lifecycleScope.launch {
            delay(2000L)
            update { it.copy(showSplash = false) }
            if (!autoPermissionPrompted && missingPermissions().isNotEmpty()) {
                autoPermissionPrompted = true
                requestMissingPermissions()
            }
        }
        lifecycleScope.launch {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            while (true) {
                val (wifi, net) = readNetworkStatus()
                val vol = readMusicVolume()
                update {
                    it.copy(
                        clockText = sdf.format(Date()),
                        wifiConnected = wifi,
                        networkLabel = net,
                        mediaVolume = vol
                    )
                }
                pollTelemetryTick()
                pushHudIfActive()
                delay(1000L)
            }
        }

        setContent {
            CockpitRootShell(state = uiState.value, actions = this)
        }
    }

    override fun onStart() {
        super.onStart()
        refreshPermissionStatus()
        startLocationUpdatesIfPermitted()
    }

    override fun onStop() {
        stopLocationUpdates()
        super.onStop()
    }

    override fun onDestroy() {
        stopLocationUpdates()
        carProbe.disconnect()
        super.onDestroy()
    }

    private fun requiredRuntimePermissions(): List<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        add(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun missingPermissions(): List<String> = requiredRuntimePermissions().filter { perm ->
        ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun refreshPermissionStatus() {
        update { it.copy(missingPermissionsCount = missingPermissions().size) }
    }

    private fun requestMissingPermissions() {
        val missing = missingPermissions()
        if (missing.isEmpty()) {
            refreshPermissionStatus()
            startLocationUpdatesIfPermitted()
            showBanner("جميع الصلاحيات الأساسية ممنوحة بالفعل")
            return
        }
        permissionLauncher.launch(missing.toTypedArray())
    }

    private fun startLocationUpdatesIfPermitted() {
        if (locationListening || !hasLocationPermission()) return
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 1000L, 1f, locationListener
                )
                lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lastLocation
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 3000L, 5f, locationListener
                )
                if (lastLocation == null) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                }
            }
            locationListening = true
        } catch (_: Throwable) {
            locationListening = false
        }
    }

    private fun stopLocationUpdates() {
        if (!locationListening) return
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Throwable) {}
        locationListening = false
    }

    private fun syncProbeMeta() {
        update {
            it.copy(
                vhalConnected = carProbe.connected,
                vhalStatusText = carProbe.status,
                vhalPropertyCount = carProbe.propertyCount,
                adasPropertyCount = carProbe.adasPropertyHints.size
            )
        }
    }

    private fun pollTelemetryTick() {
        val s = uiState.value
        syncProbeMeta()

        if (s.dataSource == "demo") {
            lastRealSpeedKmh = null
            update {
                it.copy(
                    telemetrySource = "محاكاة",
                    liveSpeedAvailable = false,
                    liveSocAvailable = false,
                    liveRangeAvailable = false,
                    liveGearAvailable = false,
                    liveOutsideTempAvailable = false,
                    livePowerAvailable = false,
                    liveTiresAvailable = false,
                    liveTsrLimitKmh = null
                )
            }
            return
        }

        val mode = if (s.dataSource == "car") 1 else 0
        val t = readTelemetry(carProbe, lastLocation, mode)
        lastRealSpeedKmh = t.speed

        update { cur ->
            cur.copy(
                telemetrySource = t.source,
                speedKmh = t.speed?.let { CockpitGaugeMath.clampSpeed(it) } ?: 0,
                liveSpeedAvailable = t.speed != null,
                socPercent = t.soc?.coerceIn(0, 100) ?: 0,
                liveSocAvailable = t.soc != null,
                rangeKm = t.range?.coerceAtLeast(0) ?: 0,
                liveRangeAvailable = t.range != null,
                gear = t.gear ?: "--",
                liveGearAvailable = t.gear != null,
                outsideTempC = t.outsideTempC ?: 0,
                liveOutsideTempAvailable = t.outsideTempC != null,
                powerKw = t.power?.toFloat() ?: 0f,
                livePowerAvailable = t.power != null,
                tiresBar = t.tires.map { it ?: 0f },
                liveTiresAvailable = t.tires.any { it != null },
                liveTsrLimitKmh = t.vhalTsrLimit,
                speedLimitKmh = if (cur.speedLimitSource == "TSR" && t.vhalTsrLimit != null) {
                    t.vhalTsrLimit
                } else {
                    cur.speedLimitKmh
                }
            )
        }
    }

    private fun update(transform: (CockpitUiState) -> CockpitUiState) {
        uiState.value = transform(uiState.value)
    }

    private fun showBanner(message: String) {
        update { it.copy(statusBanner = message) }
    }

    private fun loadPersistedSettings() {
        val isAr = prefs.getBoolean("isArabic", true)
        val theme = prefs.getString("themeMode", "dark") ?: "dark"
        val scaleMode = UiScaleMode.fromKey(prefs.getString("uiScaleMode", UiScaleMode.LARGE.key))
        val tol = prefs.getInt("overspeedTolerance", 5).coerceIn(0, 20)
        val manual = prefs.getInt("manualLimit", 80).coerceIn(20, 160)
        val src = prefs.getString("speedSource", "OSM") ?: "OSM"
        val overspeed = prefs.getBoolean("overspeedEnabled", true)
        val autoStart = prefs.getBoolean("auto_launch_enabled", true)
        val voiceAlerts = prefs.getBoolean("voiceAlerts", true)
        val lockDriving = prefs.getBoolean("lockWhileDriving", false)
        val autoRec = prefs.getBoolean("autoRecordTrips", true)
        val dataSrc = prefs.getString("dataSource", "demo") ?: "demo"
        val savedBindings = defaultKeyBindings().map { b ->
            b.copy(keyCode = prefs.getInt("steering_key_${b.id}", b.keyCode))
        }

        update {
            it.copy(
                isArabic = isAr,
                themeMode = theme,
                isDark = theme != "light",
                uiScaleMode = scaleMode,
                overspeedToleranceKmh = tol,
                manualLimitKmh = manual,
                speedLimitSource = src,
                speedLimitKmh = if (src == "Manual") manual else 80,
                overspeedEnabled = overspeed,
                autoStartEnabled = autoStart,
                voiceAlertsEnabled = voiceAlerts,
                lockWhileDriving = lockDriving,
                autoRecordTrips = autoRec,
                dataSource = dataSrc,
                keyBindings = savedBindings
            )
        }
    }

    private fun readNetworkStatus(): Pair<Boolean, String> {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false to "--"
        val caps = cm.getNetworkCapabilities(net) ?: return false to "--"
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        return wifi to when {
            cell -> "5G"
            wifi -> "Wi-Fi"
            else -> "--"
        }
    }

    private fun readMusicVolume(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    private fun pushHudIfActive() {
        val s = uiState.value
        if (s.hudOverlayEnabled) {
            val speedValid = s.dataSource == "demo" || s.liveSpeedAvailable
            val over = s.overspeedEnabled && speedValid && s.speedKmh > (s.speedLimitKmh + s.overspeedToleranceKmh)
            HudOverlayService.update(
                this, s.speedKmh, s.speedLimitKmh, s.gear,
                s.socPercent, s.rangeKm, s.navTurnText, over, s.isArabic
            )
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val s = uiState.value
            val learnId = s.learningBindingId
            if (learnId != null) {
                prefs.edit().putInt("steering_key_$learnId", event.keyCode).apply()
                val updated = s.keyBindings.map {
                    if (it.id == learnId) it.copy(keyCode = event.keyCode) else it
                }
                update { it.copy(keyBindings = updated, learningBindingId = null) }
                showBanner("تم ربط المفتاح ${event.keyCode}")
                return true
            }
            val hit = s.keyBindings.find { it.keyCode == event.keyCode }
            if (hit != null) {
                when (hit.actionId) {
                    "VOICE" -> onOpenVoice()
                    "NEXT" -> onNextTrack()
                    "HUD" -> onToggleInAppHud()
                    "HOME" -> onSelectTab(0)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onSelectTab(tab: Int) {
        val s = uiState.value
        val isRestricted = tab == 5 || tab == 8 || tab == 9
        if (isRestricted && s.lockWhileDriving && Safety.isMoving(lastRealSpeedKmh, s.dataSource == "demo")) {
            showBanner("الشاشة مقفلة أثناء السير (${lastRealSpeedKmh} كم/س) — أوقف السيارة أولاً")
            return
        }
        update { it.copy(selectedTab = tab) }
    }
    override fun onSelectSettingsSubTab(subTab: Int) = update { it.copy(settingsSubTab = subTab.coerceIn(0, 1)) }

    override fun onSelectUiScale(mode: UiScaleMode) {
        prefs.edit().putString("uiScaleMode", mode.key).apply()
        update { it.copy(uiScaleMode = mode) }
    }

    override fun onToggleArabic() {
        val next = !uiState.value.isArabic
        prefs.edit().putBoolean("isArabic", next).apply()
        update { it.copy(isArabic = next) }
    }

    override fun onToggleTheme() {
        val nextMode = if (uiState.value.isDark) "light" else "dark"
        prefs.edit().putString("themeMode", nextMode).apply()
        update { it.copy(themeMode = nextMode, isDark = nextMode != "light") }
    }

    override fun onSetDataSource(src: String) {
        prefs.edit().putString("dataSource", src).apply()
        update { it.copy(dataSource = src) }
        if (src != "demo") {
            if (!carProbe.connected) carProbe.connect()
            startLocationUpdatesIfPermitted()
        }
        pollTelemetryTick()
    }

    override fun onGearSelected(gear: String) = update { it.copy(gear = gear) }
    override fun onSelectDriveMode(mode: String) = update { it.copy(driveMode = mode) }

    override fun onAdjustAcLeft(delta: Float) = update {
        val next = (it.acLeftTemp + delta).coerceIn(16f, 30f)
        it.copy(
            acPowerOn = true,
            acLeftTemp = next,
            acRightTemp = if (it.acSyncOn) next else it.acRightTemp
        )
    }

    override fun onAdjustAcRight(delta: Float) = update {
        val next = (it.acRightTemp + delta).coerceIn(16f, 30f)
        it.copy(
            acPowerOn = true,
            acRightTemp = next,
            acSyncOn = if (next != it.acLeftTemp) false else it.acSyncOn
        )
    }

    override fun onToggleAcPower() = update { it.copy(acPowerOn = !it.acPowerOn) }
    override fun onToggleAcCompressor() = update { it.copy(acPowerOn = true, acCompressorOn = !it.acCompressorOn) }
    override fun onToggleAcAuto() = update { it.copy(acPowerOn = true, acAutoMode = !it.acAutoMode) }

    override fun onToggleAcSync() = update {
        val nextSync = !it.acSyncOn
        it.copy(acSyncOn = nextSync, acRightTemp = if (nextSync) it.acLeftTemp else it.acRightTemp)
    }

    override fun onToggleAcEco() = update { it.copy(acPowerOn = true, acEcoMode = !it.acEcoMode) }
    override fun onSetAcAirflow(mode: String) = update {
        it.copy(acPowerOn = true, acAirflowMode = CockpitGaugeMath.normalizeAirflowMode(mode))
    }

    override fun onCycleFan() = update {
        val next = (it.fanLevel + 1) % 6
        it.copy(fanLevel = next, acPowerOn = next > 0 || it.acPowerOn)
    }

    override fun onSetFanLevel(level: Int) = update {
        val clamped = level.coerceIn(0, 5)
        it.copy(fanLevel = clamped, acPowerOn = clamped > 0)
    }

    override fun onToggleSeatHeat() = update {
        val nextLevel = if (it.seatHeatLeftLevel > 0 || it.seatHeatOn) 0 else 2
        it.copy(seatHeatLeftLevel = nextLevel, seatHeatOn = nextLevel > 0)
    }

    override fun onSetSeatHeatLeft(level: Int) = update {
        val l = level.coerceIn(0, 3)
        it.copy(seatHeatLeftLevel = l, seatHeatOn = l > 0, seatVentLeftLevel = if (l > 0) 0 else it.seatVentLeftLevel)
    }

    override fun onSetSeatHeatRight(level: Int) = update {
        val l = level.coerceIn(0, 3)
        it.copy(seatHeatRightLevel = l, seatVentRightLevel = if (l > 0) 0 else it.seatVentRightLevel)
    }

    override fun onSetSeatVentLeft(level: Int) = update {
        val l = level.coerceIn(0, 3)
        it.copy(seatVentLeftLevel = l, seatHeatLeftLevel = if (l > 0) 0 else it.seatHeatLeftLevel, seatHeatOn = if (l > 0) false else it.seatHeatOn)
    }

    override fun onSetSeatVentRight(level: Int) = update {
        val l = level.coerceIn(0, 3)
        it.copy(seatVentRightLevel = l, seatHeatRightLevel = if (l > 0) 0 else it.seatHeatRightLevel)
    }

    override fun onToggleSteeringHeat() = update { it.copy(steeringHeatOn = !it.steeringHeatOn) }
    override fun onToggleRearVents() = update { it.copy(rearVentsOn = !it.rearVentsOn) }
    override fun onToggleIonizer() = update { it.copy(ionizerOn = !it.ionizerOn) }

    override fun onApplyClimatePreset(preset: String) = update {
        when (preset) {
            "max_cool" -> it.copy(acPowerOn = true, acCompressorOn = true, acEcoMode = false, acSyncOn = true, acLeftTemp = 17.5f, acRightTemp = 17.5f, fanLevel = 5, recircOn = true, acAirflowMode = "face")
            "warm" -> it.copy(acPowerOn = true, acCompressorOn = false, acSyncOn = true, acLeftTemp = 25.5f, acRightTemp = 25.5f, fanLevel = 3, acAirflowMode = "face_feet")
            "eco" -> it.copy(acPowerOn = true, acEcoMode = true, acAutoMode = true, acSyncOn = true, acLeftTemp = 23.5f, acRightTemp = 23.5f, fanLevel = 2)
            else -> it.copy(acPowerOn = true, acAutoMode = true, acCompressorOn = true, acEcoMode = false, acSyncOn = true, acLeftTemp = 22.0f, acRightTemp = 22.0f, fanLevel = 2, acAirflowMode = "face")
        }
    }

    override fun onToggleRecirc() = update { it.copy(recircOn = !it.recircOn) }
    override fun onToggleDefrostFront() = update { it.copy(defrostFrontOn = !it.defrostFrontOn) }
    override fun onToggleDefrostRear() = update { it.copy(defrostRearOn = !it.defrostRearOn) }
    override fun onToggleDoors() = update { it.copy(doorsLocked = !it.doorsLocked) }
    override fun onToggleLights() = update { it.copy(lightsAuto = !it.lightsAuto) }

    override fun onToggleMediaPlay() = update { it.copy(mediaPlaying = !it.mediaPlaying) }

    override fun onNextTrack() {
        trackIndex = (trackIndex + 1) % tracks.size
        val (title, artist) = tracks[trackIndex]
        update { it.copy(mediaTitle = title, mediaArtist = artist, mediaProgress = 0.0f) }
    }

    override fun onPrevTrack() {
        trackIndex = (trackIndex - 1 + tracks.size) % tracks.size
        val (title, artist) = tracks[trackIndex]
        update { it.copy(mediaTitle = title, mediaArtist = artist, mediaProgress = 0.0f) }
    }

    override fun onToggleShuffle() = update { it.copy(mediaShuffle = !it.mediaShuffle) }
    override fun onToggleRepeat() = update { it.copy(mediaRepeat = !it.mediaRepeat) }

    override fun onVolumeChange(v: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).toInt(), 0)
        update { it.copy(mediaVolume = v.coerceIn(0f, 1f)) }
    }

    override fun onOpenVoice() = update { it.copy(showVoiceOverlay = true) }
    override fun onCloseVoice() = update { it.copy(showVoiceOverlay = false) }

    override fun onVoiceSample(text: String) {
        update { it.copy(voiceTranscript = text) }
        when {
            text.contains("التكييف") || text.contains("AC") -> update {
                it.copy(acPowerOn = true, acSyncOn = true, acLeftTemp = 21f, acRightTemp = 21f, selectedTab = 11, showVoiceOverlay = false)
            }
            text.contains("شاحن") || text.contains("charger") -> update {
                it.copy(showEvChargers = true, selectedTab = 1, showVoiceOverlay = false)
            }
            text.contains("الملاحة") || text.contains("navigation") -> update {
                it.copy(selectedTab = 1, showVoiceOverlay = false)
            }
            else -> update { it.copy(showVoiceOverlay = false) }
        }
    }

    override fun onToggleInAppHud() = update { it.copy(showInAppHud = !it.showInAppHud) }

    override fun onToggleHudOverlay(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "يرجى منح صلاحية الظهور فوق التطبيقات", Toast.LENGTH_LONG).show()
            return
        }
        update { it.copy(hudOverlayEnabled = enabled) }
        if (enabled) pushHudIfActive() else HudOverlayService.stop(this)
    }

    override fun onToggleAutoStart(enabled: Boolean) {
        prefs.edit().putBoolean("auto_launch_enabled", enabled).apply()
        update { it.copy(autoStartEnabled = enabled) }
    }

    override fun onToggleVoiceAlerts(enabled: Boolean) {
        prefs.edit().putBoolean("voiceAlerts", enabled).apply()
        update { it.copy(voiceAlertsEnabled = enabled) }
    }

    override fun onToggleLockWhileDriving(enabled: Boolean) {
        prefs.edit().putBoolean("lockWhileDriving", enabled).apply()
        update { it.copy(lockWhileDriving = enabled) }
    }

    override fun onToggleAutoRecordTrips(enabled: Boolean) {
        prefs.edit().putBoolean("autoRecordTrips", enabled).apply()
        update { it.copy(autoRecordTrips = enabled) }
    }

    override fun onToggleOverspeed(enabled: Boolean) {
        prefs.edit().putBoolean("overspeedEnabled", enabled).apply()
        update { it.copy(overspeedEnabled = enabled) }
    }

    override fun onAdjustTolerance(delta: Int) {
        val next = (uiState.value.overspeedToleranceKmh + delta).coerceIn(0, 20)
        prefs.edit().putInt("overspeedTolerance", next).apply()
        update { it.copy(overspeedToleranceKmh = next) }
    }

    override fun onSnoozeOverspeed() = update {
        it.copy(overspeedSnoozedUntilMs = System.currentTimeMillis() + 30_000L)
    }

    override fun onSetSpeedLimitSource(source: String) {
        prefs.edit().putString("speedSource", source).apply()
        update {
            it.copy(
                speedLimitSource = source,
                speedLimitKmh = when {
                    source == "Manual" -> it.manualLimitKmh
                    source == "TSR" && it.liveTsrLimitKmh != null -> it.liveTsrLimitKmh
                    else -> 80
                }
            )
        }
    }

    override fun onAdjustManualLimit(delta: Int) {
        val next = (uiState.value.manualLimitKmh + delta).coerceIn(20, 160)
        prefs.edit().putInt("manualLimit", next).apply()
        update {
            it.copy(
                manualLimitKmh = next,
                speedLimitKmh = if (it.speedLimitSource == "Manual") next else it.speedLimitKmh
            )
        }
    }

    override fun onSimulateSpeed(delta: Int) = onSetDemoSpeed(uiState.value.speedKmh + delta)

    override fun onSetDemoSpeed(speedKmh: Int) = update {
        val next = CockpitGaugeMath.clampSpeed(speedKmh)
        it.copy(speedKmh = next, gear = if (next > 0) "D" else "P")
    }

    override fun onResetDemoSpeed() = update { it.copy(speedKmh = 0, gear = "P") }

    override fun onSetChargeLimit(pct: Int) = update { it.copy(chargeLimitPercent = pct.coerceIn(50, 100)) }

    override fun onToggleAdas(code: String) = update {
        val next = it.adasStates.toMutableMap().apply { put(code, !(get(code) ?: true)) }
        it.copy(adasStates = next)
    }

    override fun onSelectCameraLens(lens: String) = update { it.copy(cameraLens = lens) }
    override fun onToggleEvChargers() = update { it.copy(showEvChargers = !it.showEvChargers) }
    override fun onNavQueryChange(q: String) = update { it.copy(navQuery = q) }
    override fun onStartTrip() = update { it.copy(tripRecording = true) }
    override fun onStopTrip() = update { it.copy(tripRecording = false) }
    override fun onOpenTripDetails(id: String) = update { it.copy(activeTripId = id, selectedTab = 10) }

    override fun onExportCsv() {
        val csv = buildString {
            appendLine("id,date,route,distance_km,duration_min,avg_speed,max_speed,kwh_100km")
            uiState.value.trips.forEach {
                appendLine("${it.id},${it.dateLabel},${it.routeTitle},${it.distanceKm},${it.durationMin},${it.avgSpeed},${it.maxSpeed},${it.efficiencyKwh}")
            }
        }
        shareText("trips.csv", csv)
    }

    override fun onRequestPermissions() = requestMissingPermissions()

    override fun onRefreshProbe() {
        if (!carProbe.connected) carProbe.connect()
        lifecycleScope.launch(Dispatchers.IO) {
            val lines = carProbe.report()
            val connected = carProbe.connected
            val status = carProbe.status
            val propCount = carProbe.propertyCount
            val adasCount = carProbe.adasPropertyHints.size
            withContext(Dispatchers.Main) {
                update {
                    it.copy(
                        vhalConnected = connected,
                        vhalStatusText = status,
                        vhalPropertyCount = propCount,
                        adasPropertyCount = adasCount,
                        probeLog = lines
                    )
                }
                showBanner(
                    if (connected) "تم فحص VHAL: $propCount خاصية"
                    else "حالة VHAL: $status"
                )
            }
        }
    }

    override fun onExportProbeLog() {
        val snapshot = uiState.value
        val cachedLines = snapshot.probeLog
        lifecycleScope.launch(Dispatchers.IO) {
            val lines = if (cachedLines.isNotEmpty()) cachedLines else carProbe.report()
            val connected = carProbe.connected
            val status = carProbe.status
            val propCount = carProbe.propertyCount
            val adasCount = carProbe.adasPropertyHints.size
            val log = buildString {
                appendLine("[CarProbe] v3.4")
                appendLine("DATA_SOURCE=${snapshot.dataSource}")
                appendLine("TELEMETRY_SOURCE=${snapshot.telemetrySource}")
                appendLine("VHAL_CONNECTED=$connected")
                appendLine("VHAL_STATUS=$status")
                appendLine("MISSING_PERMISSIONS=${snapshot.missingPermissionsCount}")
                appendLine()
                lines.forEach { appendLine(it) }
            }
            withContext(Dispatchers.Main) {
                update {
                    it.copy(
                        vhalConnected = connected,
                        vhalStatusText = status,
                        vhalPropertyCount = propCount,
                        adasPropertyCount = adasCount,
                        probeLog = lines
                    )
                }
                shareText("eq7-report-v3.4.txt", log)
            }
        }
    }

    override fun onShowHexDialog(show: Boolean) = update { it.copy(showHexDialog = show) }
    override fun onShowSpeedDialog(show: Boolean) = update { it.copy(showSpeedDialog = show) }
    override fun onStartKeyLearn(id: String) = update { it.copy(learningBindingId = id) }

    override fun onResetKeys() {
        val editor = prefs.edit()
        defaultKeyBindings().forEach { editor.remove("steering_key_${it.id}") }
        editor.apply()
        update { it.copy(keyBindings = defaultKeyBindings(), learningBindingId = null) }
        showBanner("تمت إعادة ضبط أزرار عجلة القيادة")
    }

    override fun onDismissBanner() = update { it.copy(statusBanner = null) }

    override fun onExitApp() {
        HudOverlayService.stop(this)
        finishAffinity()
    }

    private fun shareText(title: String, body: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            startActivity(Intent.createChooser(i, title))
        } catch (_: Exception) {
            Toast.makeText(this, "لا يوجد تطبيق مشاركة متاح", Toast.LENGTH_SHORT).show()
        }
    }
}
