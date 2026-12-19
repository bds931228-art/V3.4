package com.chery.eq7cockpit

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.chery.eq7cockpit.ui.theme.LocalCockpitPalette

fun isNetworkAvailable(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
        false
    }
}

fun buildSlippyMapHtml(lat: Double, lon: Double, zoom: Int, isDark: Boolean): String {
    val bg = if (isDark) "#07101d" else "#dce6f2"
    // CARTO basemaps for both themes: tile.openstreetmap.org requires a real Referer/User-Agent
    // and forbids this kind of embedded use, while CARTO is free for non-commercial use with attribution.
    val tileTemplate = if (isDark) {
        "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png"
    } else {
        "https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}.png"
    }
    val subDomains = "['a','b','c','d']"
    val accent = if (isDark) "#00E5FF" else "#0077CC"
    val attribution = "© OpenStreetMap contributors · © CARTO"
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<style>
  html, body { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background:$bg; touch-action:none; font-family:sans-serif; }
  #map { position:relative; width:100%; height:100%; overflow:hidden; }
  .tile { position:absolute; width:256px; height:256px; pointer-events:none; user-select:none; -webkit-user-drag:none; }
  #puck {
    position:absolute; width:20px; height:20px; margin:-10px 0 0 -10px;
    border-radius:50%; background:$accent; border:3px solid #ffffff;
    box-shadow:0 0 16px $accent, 0 0 32px rgba(0,229,255,0.45);
    pointer-events:none; z-index:20;
  }
  #pulse {
    position:absolute; width:48px; height:48px; margin:-24px 0 0 -24px;
    border-radius:50%; border:2px solid $accent; opacity:0.45;
    animation:pulse 2s infinite ease-out; pointer-events:none; z-index:19;
  }
  @keyframes pulse {
    0% { transform:scale(0.5); opacity:0.75; }
    100% { transform:scale(1.6); opacity:0; }
  }
  #attr {
    position:absolute; bottom:4px; left:6px; font-size:9px; color:${if (isDark) "#94a3b8" else "#334155"};
    background:${if (isDark) "rgba(7,16,29,0.65)" else "rgba(255,255,255,0.72)"};
    padding:2px 6px; border-radius:4px; z-index:30; pointer-events:none;
  }
</style>
</head>
<body>
<div id="map">
  <div id="tiles"></div>
  <div id="pulse"></div>
  <div id="puck"></div>
  <div id="attr">$attribution</div>
</div>
<script>
(function(){
  const TEMPLATE = "$tileTemplate";
  const SUBS = $subDomains;
  let carLat = $lat, carLon = $lon;
  let centerLat = carLat, centerLon = carLon;
  let zoom = $zoom;
  let follow = true;
  const tilesEl = document.getElementById('tiles');
  const puck = document.getElementById('puck');
  const pulse = document.getElementById('pulse');
  const mapEl = document.getElementById('map');

  function lon2px(lon, z) { return (lon + 180) / 360 * Math.pow(2, z) * 256; }
  function lat2px(lat, z) {
    const rad = Math.max(-85.05, Math.min(85.05, lat)) * Math.PI / 180;
    return (1 - Math.log(Math.tan(rad) + 1 / Math.cos(rad)) / Math.PI) / 2 * Math.pow(2, z) * 256;
  }
  function px2lon(px, z) { return px / (Math.pow(2, z) * 256) * 360 - 180; }
  function px2lat(py, z) {
    const n = Math.PI - 2 * Math.PI * py / (Math.pow(2, z) * 256);
    return 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
  }

  function render() {
    const w = mapEl.clientWidth || window.innerWidth;
    const h = mapEl.clientHeight || window.innerHeight;
    const cx = lon2px(centerLon, zoom);
    const cy = lat2px(centerLat, zoom);
    const topLeftX = cx - w / 2;
    const topLeftY = cy - h / 2;
    const maxTile = Math.pow(2, zoom);
    const x0 = Math.floor(topLeftX / 256);
    const x1 = Math.floor((topLeftX + w) / 256);
    const y0 = Math.floor(topLeftY / 256);
    const y1 = Math.floor((topLeftY + h) / 256);

    const needed = {};
    for (let ty = y0; ty <= y1; ty++) {
      if (ty < 0 || ty >= maxTile) continue;
      for (let tx = x0; tx <= x1; tx++) {
        const wx = ((tx % maxTile) + maxTile) % maxTile;
        const key = zoom + "_" + tx + "_" + ty;
        needed[key] = { tx, wx, ty };
      }
    }

    Array.from(tilesEl.children).forEach(img => {
      if (!needed[img.dataset.key]) tilesEl.removeChild(img);
    });

    Object.keys(needed).forEach(key => {
      const info = needed[key];
      let img = tilesEl.querySelector('img[data-key="' + key + '"]');
      if (!img) {
        img = document.createElement('img');
        img.className = 'tile';
        img.dataset.key = key;
        const sub = SUBS[(Math.abs(info.wx + info.ty)) % SUBS.length];
        img.src = TEMPLATE.replace('{s}', sub).replace('{z}', zoom).replace('{x}', info.wx).replace('{y}', info.ty);
        tilesEl.appendChild(img);
      }
      img.style.left = Math.round(info.tx * 256 - topLeftX) + 'px';
      img.style.top = Math.round(info.ty * 256 - topLeftY) + 'px';
    });

    const carX = lon2px(carLon, zoom) - topLeftX;
    const carY = lat2px(carLat, zoom) - topLeftY;
    puck.style.left = carX + 'px'; puck.style.top = carY + 'px';
    pulse.style.left = carX + 'px'; pulse.style.top = carY + 'px';
  }

  let dragging = false, startX = 0, startY = 0, startCx = 0, startCy = 0;
  function onDown(x, y) {
    dragging = true; follow = false;
    startX = x; startY = y;
    startCx = lon2px(centerLon, zoom); startCy = lat2px(centerLat, zoom);
  }
  function onMove(x, y) {
    if (!dragging) return;
    centerLon = px2lon(startCx - (x - startX), zoom);
    centerLat = px2lat(startCy - (y - startY), zoom);
    render();
  }
  function onUp() { dragging = false; }

  mapEl.addEventListener('pointerdown', e => onDown(e.clientX, e.clientY));
  window.addEventListener('pointermove', e => onMove(e.clientX, e.clientY));
  window.addEventListener('pointerup', onUp);
  window.addEventListener('resize', render);

  window.updateCar = function(lat, lon, shouldFollow) {
    carLat = lat; carLon = lon;
    if (shouldFollow || follow) { centerLat = lat; centerLon = lon; follow = true; }
    render();
  };
  window.setZoom = function(dz) {
    zoom = Math.max(4, Math.min(18, zoom + dz));
    render();
  };
  window.recenter = function() {
    follow = true; centerLat = carLat; centerLon = carLon;
    render();
  };
  render();
})();
</script>
</body>
</html>
""".trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveOsmMapCard(
    lat: Double,
    lon: Double,
    hasLiveGps: Boolean,
    followGps: Boolean,
    isDark: Boolean,
    strings: CockpitStrings,
    onToggleFollow: () -> Unit,
    onFindChargers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalCockpitPalette.current
    var zoom by remember { mutableStateOf(15) }
    var online by remember { mutableStateOf(isNetworkAvailable(context)) }
    var tileError by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            online = isNetworkAvailable(context)
            kotlinx.coroutines.delay(5000L)
        }
    }

    LaunchedEffect(lat, lon, followGps, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.evaluateJavascript("window.updateCar($lat, $lon, $followGps);", null)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(palette.bgElevated)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
    ) {
        if (online && !tileError) {
            key(isDark) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.userAgentString = "CheryEq7Cockpit/3.4 (Android)"
                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        tileError = true
                                    }
                                }
                            }
                            loadDataWithBaseURL(
                                "https://eq7.local/",
                                buildSlippyMapHtml(lat, lon, zoom, isDark),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    },
                    onRelease = { wv ->
                        if (webViewRef == wv) webViewRef = null
                        wv.stopLoading()
                        wv.destroy()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Image(
                painter = painterResource(R.drawable.car_navigation_3d),
                contentDescription = "Offline 3D Navigation",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.bgElevated.copy(alpha = 0.35f), Color.Transparent, palette.bgElevated.copy(alpha = 0.70f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC0A111D))
                    .border(1.dp, palette.amber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = palette.amber, modifier = Modifier.size(18.dp))
                Text(
                    text = if (strings.isArabic) "بدون إنترنت — عرض الملاحة 3D الاحتياطي" else "Offline — 3D Fallback View",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Map floating controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallMapControlButton(Icons.Rounded.Add, "Zoom In") {
                zoom = (zoom + 1).coerceAtMost(18)
                webViewRef?.evaluateJavascript("window.setZoom(1);", null)
            }
            SmallMapControlButton(Icons.Rounded.Remove, "Zoom Out") {
                zoom = (zoom - 1).coerceAtLeast(4)
                webViewRef?.evaluateJavascript("window.setZoom(-1);", null)
            }
            SmallMapControlButton(
                icon = Icons.Rounded.MyLocation,
                desc = strings.followGps,
                highlighted = followGps
            ) {
                onToggleFollow()
                webViewRef?.evaluateJavascript("window.recenter();", null)
            }
            SmallMapControlButton(Icons.Rounded.EvStation, strings.findChargers) {
                onFindChargers()
            }
        }

        // Status pill bottom-start
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.glassBg)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasLiveGps) "GPS: %.4f, %.4f".format(lat, lon)
                else if (strings.isArabic) "GPS: انتظار إشارة الأقمار…" else "GPS: Waiting for fix…",
                color = palette.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            if (tileError) {
                TextButton(
                    onClick = { tileError = false; online = isNetworkAvailable(context) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(24.dp)
                ) {
                    Text(if (strings.isArabic) "إعادة المحاولة" else "Retry", color = palette.accent, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SmallMapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalCockpitPalette.current
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) palette.accent else palette.glassBg)
            .border(1.dp, if (highlighted) palette.accent else palette.cardBorder, RoundedCornerShape(12.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (highlighted) Color(0xFF070B12) else palette.accent,
            modifier = Modifier.size(23.dp)
        )
    }
}
