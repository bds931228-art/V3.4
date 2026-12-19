package com.chery.eq7cockpit

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.abs

class HudOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootContainer: FrameLayout? = null
    private var expandedLayout: LinearLayout? = null
    private var collapsedPill: TextView? = null
    private var cardBg: GradientDrawable? = null
    private var speedText: TextView? = null
    private var unitText: TextView? = null
    private var limitText: TextView? = null
    private var metaText: TextView? = null
    private var turnText: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var isCollapsed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        buildOverlayView()
        running = rootContainer != null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                val speed = intent.getIntExtra(EXTRA_SPEED, 0)
                val limit = intent.getIntExtra(EXTRA_LIMIT, 80)
                val gear = intent.getStringExtra(EXTRA_GEAR) ?: "D"
                val soc = intent.getIntExtra(EXTRA_SOC, 84)
                val rangeKm = intent.getIntExtra(EXTRA_RANGE, 412)
                val turnHint = intent.getStringExtra(EXTRA_TURN) ?: "بعد 300 م انعطف يميناً"
                val overspeed = intent.getBooleanExtra(EXTRA_OVERSPEED, false)
                val arabic = intent.getBooleanExtra(EXTRA_ARABIC, true)
                updateValues(speed, limit, gear, soc, rangeKm, turnHint, overspeed, arabic)
            }
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "eq7_hud_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Chery eQ7 Floating HUD", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setContentTitle("Chery eQ7 HUD")
            .setContentText("شاشة HUD العائمة نشطة")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1042, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1042, notification)
        }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics
    ).toInt()

    private fun buildOverlayView() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(90)
        }
        params = lp

        val container = FrameLayout(this)

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(Color.parseColor("#E6081421"))
            setStroke(dp(1), Color.parseColor("#661ED6FF"))
        }
        cardBg = bg

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "وضع HUD العائم"
            setTextColor(Color.parseColor("#7FE6FF"))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnMin = TextView(this).apply {
            text = "−"
            setTextColor(Color.parseColor("#D6E9F8"))
            textSize = 16f
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { toggleCollapse(true) }
        }
        val btnClose = TextView(this).apply {
            text = "×"
            setTextColor(Color.parseColor("#FF6B6B"))
            textSize = 16f
            setPadding(dp(6), 0, dp(2), 0)
            setOnClickListener { stopSelf() }
        }
        headerRow.addView(title)
        headerRow.addView(btnMin)
        headerRow.addView(btnClose)

        val mainRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(4))
        }

        val speedCol = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(12) }
        }
        val tvSpeed = TextView(this).apply {
            text = "0"
            setTextColor(Color.WHITE)
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
        }
        val tvUnit = TextView(this).apply {
            text = " كم/س"
            setTextColor(Color.parseColor("#9AB5C9"))
            textSize = 11f
            setPadding(dp(2), 0, 0, dp(5))
        }
        speedCol.addView(tvSpeed)
        speedCol.addView(tvUnit)

        val limitRing = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
            setStroke(dp(4), Color.parseColor("#E53935"))
        }
        val tvLimit = TextView(this).apply {
            text = "80"
            background = limitRing
            setTextColor(Color.parseColor("#101418"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setOnClickListener {
                val open = Intent(this@HudOverlayService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                runCatching { startActivity(open) }
            }
        }

        mainRow.addView(speedCol)
        mainRow.addView(tvLimit)

        val tvMeta = TextView(this).apply {
            text = "D  •  84%  •  412 كم"
            setTextColor(Color.parseColor("#22E58B"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        val tvTurn = TextView(this).apply {
            text = "↱ بعد 300 م انعطف يميناً"
            setTextColor(Color.parseColor("#E8F6FF"))
            textSize = 11f
            setPadding(0, dp(2), 0, 0)
        }

        card.addView(headerRow)
        card.addView(mainRow)
        card.addView(tvMeta)
        card.addView(tvTurn)

        val pillBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(Color.parseColor("#EE0A1826"))
            setStroke(dp(1), Color.parseColor("#991ED6FF"))
        }
        val pill = TextView(this).apply {
            text = "0 كم/س • D"
            background = pillBg
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(8), dp(14), dp(8))
            visibility = View.GONE
            setOnClickListener { toggleCollapse(false) }
        }

        container.addView(card)
        container.addView(pill)
        attachDrag(container, lp)

        rootContainer = container
        expandedLayout = card
        collapsedPill = pill
        speedText = tvSpeed
        unitText = tvUnit
        limitText = tvLimit
        metaText = tvMeta
        turnText = tvTurn

        try {
            windowManager?.addView(container, lp)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun toggleCollapse(collapse: Boolean) {
        isCollapsed = collapse
        expandedLayout?.visibility = if (collapse) View.GONE else View.VISIBLE
        collapsedPill?.visibility = if (collapse) View.VISIBLE else View.GONE
    }

    private fun updateValues(
        speed: Int,
        limit: Int,
        gear: String,
        soc: Int,
        rangeKm: Int,
        turnHint: String,
        overspeed: Boolean,
        arabic: Boolean
    ) {
        speedText?.text = speed.toString()
        speedText?.setTextColor(if (overspeed) Color.parseColor("#FF5252") else Color.WHITE)
        unitText?.text = if (arabic) " كم/س" else " km/h"
        limitText?.text = limit.toString()
        metaText?.text = if (arabic) "$gear  •  $soc%  •  $rangeKm كم" else "$gear  •  $soc%  •  $rangeKm km"
        turnText?.text = "↱ $turnHint"
        collapsedPill?.text = if (arabic) "$speed كم/س • $gear" else "$speed km/h • $gear"

        cardBg?.setStroke(
            dp(if (overspeed) 2 else 1),
            Color.parseColor(if (overspeed) "#FF4545" else "#661ED6FF")
        )
        cardBg?.setColor(Color.parseColor(if (overspeed) "#EB220B0D" else "#E6081421"))
    }

    private fun attachDrag(view: View, lp: WindowManager.LayoutParams) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = lp.x
                    initY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    lp.x = initX + dx
                    lp.y = initY + dy
                    try {
                        windowManager?.updateViewLayout(view, lp)
                    } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && isCollapsed) toggleCollapse(false)
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        running = false
        rootContainer?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {}
        }
        rootContainer = null
        super.onDestroy()
    }

    companion object {
        @Volatile var running: Boolean = false

        const val ACTION_UPDATE = "com.chery.eq7cockpit.HUD_UPDATE"
        const val ACTION_STOP = "com.chery.eq7cockpit.HUD_STOP"
        const val EXTRA_SPEED = "speed"
        const val EXTRA_LIMIT = "limit"
        const val EXTRA_GEAR = "gear"
        const val EXTRA_SOC = "soc"
        const val EXTRA_RANGE = "range"
        const val EXTRA_TURN = "turn"
        const val EXTRA_OVERSPEED = "overspeed"
        const val EXTRA_ARABIC = "arabic"

        fun update(
            context: Context,
            speed: Int,
            limit: Int,
            gear: String,
            soc: Int,
            rangeKm: Int,
            turnHint: String,
            overspeed: Boolean,
            arabic: Boolean
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) return
            val i = Intent(context, HudOverlayService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_SPEED, speed)
                putExtra(EXTRA_LIMIT, limit)
                putExtra(EXTRA_GEAR, gear)
                putExtra(EXTRA_SOC, soc)
                putExtra(EXTRA_RANGE, rangeKm)
                putExtra(EXTRA_TURN, turnHint)
                putExtra(EXTRA_OVERSPEED, overspeed)
                putExtra(EXTRA_ARABIC, arabic)
            }
            ContextCompat.startForegroundService(context, i)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, HudOverlayService::class.java))
        }
    }
}
