package com.anamar.core.service

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.anamar.core.AnamarApp
import com.anamar.core.MainActivity
import com.anamar.core.R
import com.anamar.core.data.CrosshairStyle
import com.anamar.core.data.PrefsRepository
import com.anamar.core.engine.FpsSamplingEngine
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.ShizukuStatus
import com.anamar.core.engine.SystemMonitor

class GameOverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var prefs: PrefsRepository
    private lateinit var monitor: SystemMonitor
    private val handler = Handler(Looper.getMainLooper())

    private var hudView: View? = null
    private var hudText: TextView? = null
    private var hudNetText: TextView? = null
    private var hudSparkline: SparklineView? = null
    private var crosshairView: View? = null
    private var touchMapView: View? = null
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var miniPanelView: View? = null
    private var panelStatusText: TextView? = null
    private var panelHeaderMeta: TextView? = null
    private var cockpitDeckView: CockpitDeckView? = null
    private var panelAwakeOn = false
    private var panelCoordsOn = false
    private var panelTouchOn = false
    private var panelLockedOn = false
    private var lockShieldView: View? = null
    private var lastTrackedGamePkg: String? = null
    @Volatile private var isScreenOn = true
    private val tileCircles = mutableMapOf<String, FrameLayout>()
    private val tileIcons = mutableMapOf<String, PanelIconView>()
    private val tileLabels = mutableMapOf<String, TextView>()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isScreenOn = false
                Intent.ACTION_SCREEN_ON -> {
                    isScreenOn = true
                    handler.removeCallbacks(statsRunnable)
                    handler.post(statsRunnable)
                }
            }
        }
    }

    private var frameCount = 0
    private var lastFpsTimeNs = 0L
    private var currentFps = 0
    @Volatile private var realSurfaceFlingerFps: Int? = null
    @Volatile private var realShizukuCpu: Int? = null
    @Volatile private var isPollingShizuku = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (lastFpsTimeNs == 0L) {
                lastFpsTimeNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - lastFpsTimeNs
            if (elapsedNs >= 1_000_000_000L) {
                currentFps = ((frameCount * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 144)
                frameCount = 0
                lastFpsTimeNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val statsRunnable = object : Runnable {
        override fun run() {
            // Pause polling when screen is off to save battery & RAM
            if (!isScreenOn) {
                handler.postDelayed(this, 3000L)
                return
            }

            val fgPkg = monitor.getForegroundPackage()
            // Query real SurfaceFlinger FPS and kernel /proc/stat CPU via Shizuku off the main thread
            if (!isPollingShizuku && ShizukuEngine.status.value == ShizukuStatus.READY) {
                isPollingShizuku = true
                Thread {
                    try {
                        val sfFps = kotlinx.coroutines.runBlocking {
                            ShizukuEngine.readSurfaceFlingerFps(fgPkg)
                        }
                        val procLine = kotlinx.coroutines.runBlocking {
                            ShizukuEngine.readProcStatLine()
                        }
                        realSurfaceFlingerFps = sfFps
                        if (procLine != null) {
                            realShizukuCpu = monitor.parseProcStatLine(procLine)
                        }
                    } catch (_: Exception) {
                    } finally {
                        isPollingShizuku = false
                    }
                }.start()
            }

            val rawFps = realSurfaceFlingerFps ?: currentFps
            val tempStats = monitor.readStats(rawFps, shizukuCpuOverride = realShizukuCpu)
            val sampledFps = if (rawFps > 0) {
                FpsSamplingEngine.recordSample(rawFps, tempStats.cpuTempC, tempStats.batteryTempC)
            } else 0
            val displayFps = if (sampledFps > 0) sampledFps else rawFps
            val stats = tempStats.copy(fps = displayFps)
            val stHud = prefs.getTweaksState()

            val fpsLabel = if (displayFps > 0) "$displayFps" else "--"
            val fpsColor = when {
                displayFps >= 55 -> 0xFF4ADE80.toInt() // Green
                displayFps >= 35 -> 0xFFFACC15.toInt() // Amber
                displayFps > 0 -> 0xFFEF4444.toInt()   // Red
                else -> 0xFFE5EDF5.toInt()
            }
            val cpuLabel = if (stats.cpuUsagePercent >= 0) "${stats.cpuUsagePercent}%" else "--"
            val freqLabel = if (stats.cpuFreqMhz > 0) " ${stats.cpuFreqMhz}MHz" else ""
            val tempLabel = if (stats.batteryTempC > 0f) "${"%.0f".format(stats.batteryTempC)}C" else "--"
            val cpuTempLabel = if (stats.cpuTempC > 0f && stats.cpuTempC != stats.batteryTempC) {
                "CPU ${"%.0f".format(stats.cpuTempC)}C"
            } else "BAT $tempLabel"
            val ramPct = if (stats.ramTotalMb > 0) ((stats.ramUsedMb * 100) / stats.ramTotalMb).coerceIn(0, 100) else 0

            val hudParts = mutableListOf<String>()
            if (stHud.hudShowFps) hudParts.add("$fpsLabel FPS")
            if (stHud.hudShowCpu) hudParts.add("CPU $cpuLabel$freqLabel")
            if (stHud.hudShowTemp) hudParts.add(cpuTempLabel)
            if (stHud.hudShowRam) hudParts.add("RAM $ramPct%")
            hudText?.apply {
                text = if (hudParts.isEmpty()) "$fpsLabel FPS" else hudParts.joinToString(" | ")
                setTextColor(fpsColor)
            }
            hudNetText?.text = "TX ${stats.netTxKbps}K  RX ${stats.netRxKbps}K  |  BAT ${stats.batteryPercent}% $tempLabel"
            hudSparkline?.apply {
                visibility = if (stHud.hudShowGraph) View.VISIBLE else View.GONE
                setSamples(FpsSamplingEngine.getFpsHistory(), fpsColor)
            }
            hudView?.background?.alpha = (stHud.hudOpacity.coerceIn(0.3f, 1f) * 255).toInt()

            val cal = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            panelHeaderMeta?.apply {
                text = "$fpsLabel FPS   $cal   ${stats.batteryPercent}%   $tempLabel"
                setTextColor(fpsColor)
            }
            cockpitDeckView?.apply {
                cpuPercent = stats.cpuUsagePercent.coerceAtLeast(0)
                ramPercent = ramPct
                invalidate()
            }
            updateOverlayGameVisibility()
            updatePanelStates()

            // Throttle polling when panel is closed to reduce CPU/battery overhead
            val nextDelay = if (panelView != null || stHud.fpsMonitorEnabled) 1000L else 2000L
            handler.postDelayed(this, nextDelay)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = PrefsRepository(this)
        monitor = SystemMonitor(this)
        startForegroundCompat()
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            registerReceiver(screenReceiver, filter)
        } catch (_: Exception) {}
        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.post(statsRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (Settings.canDrawOverlays(this)) {
            syncOverlays()
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, GameOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification: Notification = NotificationCompat.Builder(this, AnamarApp.CHANNEL_OVERLAY)
            .setContentTitle("Anamar Core Active")
            .setContentText("HUD, Crosshair & In-Game Panel running")
            .setSmallIcon(R.drawable.ic_anamar_icon)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(101, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(101, notification)
        }
    }

    private fun syncOverlays() {
        val state = prefs.getTweaksState()

        if (state.fpsMonitorEnabled) showHud() else removeHud()
        if (state.crosshairEnabled) showCrosshair() else removeCrosshair()
        if (state.touchMappingEnabled) showTouchMapping() else removeTouchMapping()
        if (state.inGamePanelEnabled) showBubble() else {
            removeBubble()
            removePanel()
        }
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun showHud() {
        if (hudView != null) return
        val dp = resources.displayMetrics.density
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((10 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(0xE80D1118.toInt())
                cornerRadius = 14 * dp
                setStroke((1 * dp).toInt(), 0xFF283242.toInt())
            }
        }
        val tv = TextView(this).apply {
            text = "-- FPS | CPU -- | BAT -- | RAM --"
            setTextColor(0xFFE5EDF5.toInt())
            textSize = 10.5f
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val netTv = TextView(this).apply {
            text = "TX 0K  RX 0K"
            setTextColor(0xFF94A3B8.toInt())
            textSize = 9f
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val spark = SparklineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (22 * dp).toInt()
            ).apply { setMargins(0, (3 * dp).toInt(), 0, 0) }
        }
        container.addView(tv)
        container.addView(netTv)
        container.addView(spark)
        hudText = tv
        hudNetText = netTv
        hudSparkline = spark

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * dp).toInt()
            y = (42 * dp).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        makeDraggable(container, params, snapToEdge = false) {
            showFpsMiniPanel()
        }
        wm.addView(container, params)
        hudView = container
    }

    private fun removeHud() {
        hudView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        hudView = null
        hudText = null
        hudNetText = null
        hudSparkline = null
    }

    private fun showCrosshair() {
        removeCrosshair()
        val state = prefs.getTweaksState()
        val dp = resources.displayMetrics.density
        val sizePx = (state.crosshairSizeDp * dp).toInt().coerceAtLeast((16 * dp).toInt())
        val view = object : View(this) {
            private val alphaInt = (state.crosshairOpacity * 255).toInt().coerceIn(40, 255)
            private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                alpha = alphaInt
                strokeWidth = (state.crosshairThicknessPx.toFloat() + 2f) * dp
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = state.crosshairColorHex.toInt()
                alpha = alphaInt
                strokeWidth = state.crosshairThicknessPx.toFloat() * dp
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = state.crosshairColorHex.toInt()
                alpha = alphaInt
                style = Paint.Style.FILL
            }

            override fun onDraw(canvas: Canvas) {
                val cx = width / 2f
                val cy = height / 2f
                val r = (minOf(width, height) / 2f) - 3f * dp
                val drawPaints = if (state.crosshairOutline) listOf(outlinePaint, paint) else listOf(paint)
                when (state.crosshairStyle) {
                    CrosshairStyle.DOT -> {
                        if (state.crosshairOutline) {
                            canvas.drawCircle(cx, cy, (state.crosshairThicknessPx + 2f) * dp, outlinePaint)
                        }
                        canvas.drawCircle(cx, cy, (state.crosshairThicknessPx + 1f) * dp, fillPaint)
                    }
                    CrosshairStyle.CLASSIC -> {
                        val gap = r * 0.25f
                        drawPaints.forEach { p ->
                            canvas.drawLine(cx - r, cy, cx - gap, cy, p)
                            canvas.drawLine(cx + gap, cy, cx + r, cy, p)
                            canvas.drawLine(cx, cy - r, cx, cy - gap, p)
                            canvas.drawLine(cx, cy + gap, cx, cy + r, p)
                        }
                        canvas.drawCircle(cx, cy, 1.5f * dp, fillPaint)
                    }
                    CrosshairStyle.CHEVRON -> {
                        val pth = android.graphics.Path().apply {
                            moveTo(cx - r * 0.7f, cy + r * 0.45f)
                            lineTo(cx, cy - r * 0.35f)
                            lineTo(cx + r * 0.7f, cy + r * 0.45f)
                        }
                        drawPaints.forEach { p -> canvas.drawPath(pth, p) }
                    }
                    CrosshairStyle.SCOPE -> {
                        val gap = r * 0.35f
                        drawPaints.forEach { p ->
                            canvas.drawCircle(cx, cy, r * 0.7f, p)
                            canvas.drawLine(cx - r, cy, cx - gap, cy, p)
                            canvas.drawLine(cx + gap, cy, cx + r, cy, p)
                            canvas.drawLine(cx, cy - r, cx, cy - gap, p)
                            canvas.drawLine(cx, cy + gap, cx, cy + r, p)
                        }
                        canvas.drawCircle(cx, cy, 2f * dp, fillPaint)
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }
        wm.addView(view, params)
        crosshairView = view
    }

    private fun removeCrosshair() {
        crosshairView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        crosshairView = null
    }

    private val touchZoneViews = mutableListOf<View>()

    private fun showTouchMapping() {
        removeTouchMapping()
        val state = prefs.getTweaksState()
        val editMode = state.touchMappingEditMode
        val dp = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels.toFloat()
        val screenH = resources.displayMetrics.heightPixels.toFloat()
        val activePkg = prefs.getSelectedTouchMapGame() ?: prefs.getLastGamePackage()
        val zones = prefs.getTouchZones(activePkg).toMutableList()

        zones.forEachIndexed { idx, zone ->
            val sizePx = (zone.sizeDp * dp).toInt()
            val alphaInt = (state.zoneOpacity.coerceIn(0.15f, 1.0f) * 255).toInt()
            val strokeAlpha = if (state.zoneShowOutlines || editMode) alphaInt else 0
            val fillColor = if (editMode) 0x66A855F7 else ((alphaInt / 3) shl 24) or 0x0000E5FF
            val strokeColor = if (editMode) 0xFFA855F7.toInt() else ((strokeAlpha shl 24) or 0x0000E5FF)
            val badge = TextView(this).apply {
                text = if (state.zoneShowLabels || editMode) zone.label else ""
                textSize = 10f
                setTextColor(if (editMode) Color.WHITE else ((alphaInt shl 24) or 0x0000E5FF))
                gravity = Gravity.CENTER
                alpha = state.zoneOpacity.coerceIn(0.2f, 1.0f)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(fillColor)
                    setStroke(((if (editMode) 2.2f else 1.5f) * dp).toInt(), strokeColor)
                }
            }
            val flags = if (editMode) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            }
            val params = WindowManager.LayoutParams(
                sizePx,
                sizePx,
                overlayType(),
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (zone.xFraction * screenW - sizePx / 2f).toInt().coerceAtLeast(0)
                y = (zone.yFraction * screenH - sizePx / 2f).toInt().coerceAtLeast(0)
            }
            if (editMode) {
                var initX = 0
                var initY = 0
                var touchX = 0f
                var touchY = 0f
                badge.setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            initX = params.x
                            initY = params.y
                            touchX = event.rawX
                            touchY = event.rawY
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            params.x = (initX + (event.rawX - touchX)).toInt().coerceIn(0, (screenW - sizePx).toInt())
                            params.y = (initY + (event.rawY - touchY)).toInt().coerceIn(0, (screenH - sizePx).toInt())
                            try { wm.updateViewLayout(badge, params) } catch (_: Exception) {}
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            val newX = ((params.x + sizePx / 2f) / screenW).coerceIn(0.05f, 0.95f)
                            val newY = ((params.y + sizePx / 2f) / screenH).coerceIn(0.05f, 0.95f)
                            zones[idx] = zones[idx].copy(xFraction = newX, yFraction = newY)
                            prefs.saveTouchZones(zones, activePkg)
                            true
                        }
                        else -> false
                    }
                }
            }
            wm.addView(badge, params)
            touchZoneViews.add(badge)
        }
    }

    private fun removeTouchMapping() {
        touchZoneViews.forEach { v -> try { wm.removeView(v) } catch (_: Exception) {} }
        touchZoneViews.clear()
        touchMapView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        touchMapView = null
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val dp = resources.displayMetrics.density
        val size = (48 * dp).toInt()
        val iv = ImageView(this).apply {
            setImageResource(R.drawable.logo_anamar_circle)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke((1.5f * dp).toInt(), 0xFF00E5FF.toInt())
            }
            clipToOutline = true
        }
        val params = WindowManager.LayoutParams(
            size,
            size,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            x = (8 * dp).toInt()
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        makeDraggable(iv, params, snapToEdge = true) {
            toggleInGamePanel()
        }
        wm.addView(iv, params)
        bubbleView = iv
    }

    private fun removeBubble() {
        bubbleView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubbleView = null
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (panelView != null) {
            removePanel()
            toggleInGamePanel()
        }
    }

    private fun toggleInGamePanel() {
        if (panelView != null) {
            removePanel()
            return
        }
        val stPanel = prefs.getTweaksState()
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        // Portrait (straight screen) always uses Side Rail; Cockpit only activates in landscape!
        if (stPanel.panelStyle == com.anamar.core.data.PanelStyle.COCKPIT && isLandscape) {
            showCockpitPanel(stPanel)
            return
        }
        val dp = resources.displayMetrics.density
        val isCoreStyle = stPanel.panelStyle == com.anamar.core.data.PanelStyle.CORE
        val bgAlpha = (stPanel.panelOpacity.coerceIn(0.5f, 1f) * 255).toInt()
        val bgColor = (bgAlpha shl 24) or 0x00101520
        val strokeColor = if (isCoreStyle) 0xFF2B3950.toInt() else stPanel.panelColor1Hex.toInt()
        val strokeWidthPx = ((if (stPanel.panelGlowEnabled && !isCoreStyle) 2.2f else 1.2f) * dp).toInt()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).toInt(), (14 * dp).toInt(), (16 * dp).toInt(), (14 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 20 * dp
                setStroke(strokeWidthPx, strokeColor)
            }
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (6 * dp).toInt())
        }
        val metaTv = TextView(this).apply {
            text = "${currentFps} FPS   ${monitor.readStats(currentFps).batteryPercent}%"
            setTextColor(0xFF4ADE80.toInt())
            textSize = 11f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        panelHeaderMeta = metaTv
        headerRow.addView(metaTv)

        // Crisp circular Close / Minimize (×) button in top-right
        val closeWrap = FrameLayout(this).apply {
            val sz = (28 * dp).toInt()
            layoutParams = LinearLayout.LayoutParams(sz, sz)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF1E2636.toInt())
                setStroke((1 * dp).toInt(), 0xFF3A4659.toInt())
            }
            setOnClickListener { removePanel() }
        }
        closeWrap.addView(PanelIconView(this, "close", 0xFFE2E8F0.toInt()), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        headerRow.addView(closeWrap)
        card.addView(headerRow)

        val statusView = TextView(this).apply {
            text = "No active overlays"
            setTextColor(0xFF94A3B8.toInt())
            textSize = 11f
            setPadding((10 * dp).toInt(), (5 * dp).toInt(), (10 * dp).toInt(), (5 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(0xFF18202E.toInt())
                cornerRadius = 10 * dp
            }
        }
        panelStatusText = statusView
        card.addView(statusView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, (10 * dp).toInt()) })

        // Volume Slider
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        card.addView(TextView(this).apply {
            text = "Media Volume"
            setTextColor(Color.WHITE)
            textSize = 12f
        })
        card.addView(SeekBar(this).apply {
            max = maxVol
            progress = curVol
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        // Brightness Slider
        if (Settings.System.canWrite(this)) {
            val curBright = try {
                Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            } catch (_: Exception) { 128 }
            card.addView(TextView(this).apply {
                text = "Brightness"
                setTextColor(Color.WHITE)
                textSize = 12f
                setPadding(0, (6 * dp).toInt(), 0, 0)
            })
            card.addView(SeekBar(this).apply {
                max = 255
                progress = curBright
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) {
                            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, p)
                        }
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            })
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (10 * dp).toInt(), 0, 0)
        }

        fun quickBtn(title: String, accent: Boolean = false, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = title
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding((6 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt())
                setTextColor(if (accent) 0xFF041016.toInt() else Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(if (accent) 0xFF00E5FF.toInt() else 0xFF1C2535.toInt())
                    cornerRadius = 12 * dp
                    if (!accent) setStroke((1 * dp).toInt(), 0xFF2B3950.toInt())
                }
                setOnClickListener { onClick() }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins((3 * dp).toInt(), 0, (3 * dp).toInt(), 0)
                }
            }
        }

        tileCircles.clear()
        tileIcons.clear()
        tileLabels.clear()
        val scroll = android.widget.ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                if (stPanel.panelStyle == com.anamar.core.data.PanelStyle.COCKPIT) (185 * dp).toInt() else (305 * dp).toInt()
            )
            isVerticalScrollBarEnabled = false
        }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun makeTile(key: String, title: String, onClick: () -> Unit): LinearLayout {
            val wrap = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding((2 * dp).toInt(), (6 * dp).toInt(), (2 * dp).toInt(), (6 * dp).toInt())
                setOnClickListener { onClick() }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val circleSize = (42 * dp).toInt()
            val circle = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(circleSize, circleSize)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xFF1A2230.toInt())
                    setStroke((1.1f * dp).toInt(), 0xFF334155.toInt())
                }
            }
            val iconView = PanelIconView(this, key, 0xFFE2E8F0.toInt())
            circle.addView(iconView, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
            val labelTv = TextView(this).apply {
                text = title
                textSize = 10f
                setTextColor(0xFFCBD5E1.toInt())
                gravity = Gravity.CENTER
                setPadding(0, (4 * dp).toInt(), 0, 0)
                maxLines = 1
            }
            wrap.addView(circle)
            wrap.addView(labelTv)
            tileCircles[key] = circle
            tileIcons[key] = iconView
            tileLabels[key] = labelTv
            return wrap
        }

        fun addTileRow(vararg views: LinearLayout) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            views.forEach { row.addView(it) }
            grid.addView(row)
        }

        // Row 1: Hz | Aim
        addTileRow(
            makeTile("hz", "Hz") {
                val st = prefs.getTweaksState()
                val next = if (st.refreshRateHz >= 90) 60 else 120
                prefs.saveTweaksState(st.copy(refreshRateHz = next))
                Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setRefreshRate(next) } }.start()
                Toast.makeText(this, "Refresh rate: ${next}Hz", Toast.LENGTH_SHORT).show()
                updatePanelStates()
            },
            makeTile("aim", "Aim") {
                removePanel()
                showCrosshairMiniPanel()
            }
        )

        // Row 2: Sens | TouchMap
        addTileRow(
            makeTile("sens", "Sens") {
                removePanel()
                showSensMiniPanel()
            },
            makeTile("touchmap", "TouchMapping") {
                val st = prefs.getTweaksState()
                prefs.saveTweaksState(st.copy(touchMappingEnabled = !st.touchMappingEnabled))
                syncOverlays()
                updatePanelStates()
            }
        )

        // Row 3: Step | DND
        addTileRow(
            makeTile("step", "Step") {
                val st = prefs.getTweaksState()
                val next = if (st.footstepBoost == com.anamar.core.data.FootstepBoostLevel.OFF) {
                    com.anamar.core.data.FootstepBoostLevel.FOOTSTEP
                } else {
                    com.anamar.core.data.FootstepBoostLevel.OFF
                }
                prefs.saveTweaksState(st.copy(footstepBoost = next))
                com.anamar.core.engine.FootstepAudioEngine.apply(next)
                updatePanelStates()
            },
            makeTile("dnd", "DND") {
                toggleDnd()
                updatePanelStates()
            }
        )

        // Row 4: Net+ | Rec
        addTileRow(
            makeTile("net", "Net+") {
                val st = prefs.getTweaksState()
                val next = !st.networkFocus
                prefs.saveTweaksState(st.copy(networkFocus = next))
                Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setNetworkFocus(next) } }.start()
                updatePanelStates()
            },
            makeTile("rec", "Rec") {
                if (ScreenRecorderService.isRecording) {
                    stopService(Intent(this, ScreenRecorderService::class.java))
                    Toast.makeText(this, "Stopping recording...", Toast.LENGTH_SHORT).show()
                    updatePanelStates()
                } else {
                    removePanel()
                    startActivity(Intent(this, ScreenRecordPermissionActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
        )

        // Row 5: Snap | Boost
        addTileRow(
            makeTile("snap", "Snap") {
                removePanel()
                Thread {
                    kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.takeScreenshot() }
                    handler.post { Toast.makeText(this@GameOverlayService, "Screenshot saved to Pictures", Toast.LENGTH_SHORT).show() }
                }.start()
            },
            makeTile("boost", "Boost") {
                monitor.clearBackgroundMemory()
                Toast.makeText(this, "Background memory cleared", Toast.LENGTH_SHORT).show()
            }
        )

        // Row 6: Lock | Auto
        addTileRow(
            makeTile("lock", "Lock") {
                panelLockedOn = !panelLockedOn
                toggleLockShield(panelLockedOn)
                updatePanelStates()
            },
            makeTile("auto", "Auto") {
                if (Settings.System.canWrite(this)) {
                    val cur = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
                    val next = if (cur == 1) 0 else 1
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, next)
                    Toast.makeText(this, if (next == 1) "Auto-brightness ON" else "Manual brightness", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Grant Modify System Settings first", Toast.LENGTH_SHORT).show()
                }
                updatePanelStates()
            }
        )

        // Row 7: Rotate | Awake
        addTileRow(
            makeTile("rotate", "Rotate") {
                toggleRotationLock()
                updatePanelStates()
            },
            makeTile("awake", "Awake") {
                panelAwakeOn = !panelAwakeOn
                panelView?.keepScreenOn = panelAwakeOn
                bubbleView?.keepScreenOn = panelAwakeOn
                Toast.makeText(this, if (panelAwakeOn) "Screen kept awake" else "Normal screen timeout", Toast.LENGTH_SHORT).show()
                updatePanelStates()
            }
        )

        // Row 8: Coords | Touch
        addTileRow(
            makeTile("coords", "Coords") {
                panelCoordsOn = !panelCoordsOn
                Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setPointerLocation(panelCoordsOn) } }.start()
                updatePanelStates()
            },
            makeTile("touch", "Touch") {
                panelTouchOn = !panelTouchOn
                Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setShowTouches(panelTouchOn) } }.start()
                updatePanelStates()
            }
        )

        // Row 9: Anamar | Stop
        addTileRow(
            makeTile("anamar", "Anamar") {
                removePanel()
                startActivity(Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            },
            makeTile("stop", "Stop") {
                removePanel()
                stopSelf()
            }
        )

        // Row 10 (v1.0.1 Muimex11 Quick Tiles): Fixed Perf | Thermal Off
        addTileRow(
            makeTile("perf_fixed", "FixedPerf") {
                val st = prefs.getTweaksState()
                val next = !st.fixedPerfMode
                prefs.saveTweaksState(st.copy(fixedPerfMode = next))
                Thread {
                    val res = kotlinx.coroutines.runBlocking { ShizukuEngine.setFixedPerformanceMode(next) }
                    handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                }.start()
                updatePanelStates()
            },
            makeTile("thermal", "ThermalOff") {
                val st = prefs.getTweaksState()
                val next = !st.thermalOverride
                prefs.saveTweaksState(st.copy(thermalOverride = next))
                Thread {
                    val res = kotlinx.coroutines.runBlocking { ShizukuEngine.setThermalOverride(next) }
                    handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                }.start()
                updatePanelStates()
            }
        )

        // Row 11: Focus Mode | No Blurs
        addTileRow(
            makeTile("focus", "Focus") {
                val st = prefs.getTweaksState()
                val next = !st.focusModeHeadsUpOff
                prefs.saveTweaksState(st.copy(focusModeHeadsUpOff = next))
                Thread {
                    val res = kotlinx.coroutines.runBlocking { ShizukuEngine.setFocusMode(next) }
                    handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                }.start()
                updatePanelStates()
            },
            makeTile("blurs", "NoBlurs") {
                val st = prefs.getTweaksState()
                val next = !st.disableWindowBlurs
                prefs.saveTweaksState(st.copy(disableWindowBlurs = next))
                Thread {
                    val res = kotlinx.coroutines.runBlocking { ShizukuEngine.setDisableWindowBlurs(next) }
                    handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                }.start()
                updatePanelStates()
            }
        )

        // Row 12: Res Cycle 100→75→50% | Stop Active Game
        addTileRow(
            makeTile("res_cycle", "Res Cycle") {
                val st = prefs.getTweaksState()
                val next = when (st.globalResScalePercent) {
                    100 -> 75
                    75 -> 50
                    else -> 100
                }
                prefs.saveTweaksState(st.copy(globalResScalePercent = next))
                Thread {
                    val res = kotlinx.coroutines.runBlocking { ShizukuEngine.setGlobalResolutionScale(next) }
                    handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                }.start()
                updatePanelStates()
            },
            makeTile("kill_game", "Stop Game") {
                val fg = lastTrackedGamePkg ?: prefs.getLastGamePackage()
                if (!fg.isNullOrBlank()) {
                    Thread {
                        val res = kotlinx.coroutines.runBlocking { ShizukuEngine.forceStopPackage(fg) }
                        handler.post { Toast.makeText(this@GameOverlayService, res.userMessage, Toast.LENGTH_SHORT).show() }
                    }.start()
                }
                removePanel()
            }
        )

        scroll.addView(grid)
        card.addView(scroll)
        updatePanelStates()

        val params = WindowManager.LayoutParams(
            if (stPanel.panelStyle == com.anamar.core.data.PanelStyle.COCKPIT) (340 * dp).toInt() else (290 * dp).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = when (stPanel.panelStyle) {
                com.anamar.core.data.PanelStyle.SIDE_RAIL -> Gravity.CENTER_VERTICAL or Gravity.START
                com.anamar.core.data.PanelStyle.COCKPIT -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                com.anamar.core.data.PanelStyle.CORE -> Gravity.CENTER
            }
            if (stPanel.panelStyle == com.anamar.core.data.PanelStyle.SIDE_RAIL) x = (10 * dp).toInt()
            if (stPanel.panelStyle == com.anamar.core.data.PanelStyle.COCKPIT) y = (16 * dp).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        card.alpha = 0f
        card.scaleX = 0.92f
        card.scaleY = 0.92f
        wm.addView(card, params)
        card.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(220L)
            .setInterpolator(OvershootInterpolator(1.05f))
            .start()
        panelView = card
    }

    private fun toggleDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(this, "Grant Do Not Disturb access in Settings", Toast.LENGTH_SHORT).show()
            return
        }
        val next = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(next)
        Toast.makeText(
            this,
            if (next == NotificationManager.INTERRUPTION_FILTER_PRIORITY) "DND Enabled" else "DND Disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun toggleRotationLock() {
        if (!Settings.System.canWrite(this)) {
            Toast.makeText(this, "Grant Modify System Settings first", Toast.LENGTH_SHORT).show()
            return
        }
        val cur = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
        val next = if (cur == 1) 0 else 1
        Settings.System.putInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
        Toast.makeText(
            this,
            if (next == 0) "Rotation Locked" else "Auto-Rotate Enabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun toggleLockShield(enable: Boolean) {
        if (!enable) {
            lockShieldView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
            lockShieldView = null
            return
        }
        if (lockShieldView != null) return
        val dp = resources.displayMetrics.density
        val shield = FrameLayout(this).apply {
            setBackgroundColor(0x99000000.toInt())
        }
        val unlockBtn = TextView(this).apply {
            text = "Screen Locked • Tap to Unlock"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding((20 * dp).toInt(), (12 * dp).toInt(), (20 * dp).toInt(), (12 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(0xEE18202E.toInt())
                cornerRadius = 24 * dp
                setStroke((1.5f * dp).toInt(), 0xFF00E5FF.toInt())
            }
            setOnClickListener {
                panelLockedOn = false
                toggleLockShield(false)
                updatePanelStates()
            }
        }
        shield.addView(
            unlockBtn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(shield, params)
        lockShieldView = shield
    }

    private fun updateOverlayGameVisibility() {
        val st = prefs.getTweaksState()
        if (st.touchMappingEditMode) {
            setOverlaysVisible(true)
            return
        }
        val fgPkg = monitor.getForegroundPackage() ?: return
        val addedGames = prefs.getAddedPackages().toSet()
        // Show overlay ONLY when an added game is in the foreground (hide on launcher, WhatsApp, etc.)
        val shouldShow = addedGames.contains(fgPkg)
        if (shouldShow) {
            if (lastTrackedGamePkg != fgPkg) {
                val gameName = try {
                    val info = packageManager.getApplicationInfo(fgPkg, 0)
                    packageManager.getApplicationLabel(info).toString()
                } catch (_: Exception) { fgPkg.substringAfterLast('.') }
                FpsSamplingEngine.startSession(fgPkg, gameName)
                lastTrackedGamePkg = fgPkg
            }
        } else if (lastTrackedGamePkg != null) {
            FpsSamplingEngine.endSession()?.let { prefs.saveSessionSummary(it) }
            lastTrackedGamePkg = null
        }
        setOverlaysVisible(shouldShow)
    }

    private fun setOverlaysVisible(visible: Boolean) {
        val vis = if (visible) View.VISIBLE else View.GONE
        bubbleView?.visibility = vis
        hudView?.visibility = vis
        crosshairView?.visibility = vis
        touchZoneViews.forEach { it.visibility = vis }
        if (!visible && panelView != null) {
            removePanel()
        }
    }

    private fun updatePanelStates() {
        val view = panelView ?: return
        val dp = resources.displayMetrics.density
        val st = prefs.getTweaksState()
        val isRec = ScreenRecorderService.isRecording
        val nm = getSystemService(NotificationManager::class.java)
        val isDnd = nm.isNotificationPolicyAccessGranted &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val isRotLocked = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        val isAutoBright = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
        val isStepOn = st.footstepBoost != com.anamar.core.data.FootstepBoostLevel.OFF

        val activeList = mutableListOf<String>()
        if (isRec) activeList.add("● REC")
        if (st.fpsMonitorEnabled) activeList.add("HUD")
        if (st.crosshairEnabled) activeList.add("Aim")
        if (st.touchMappingEnabled) activeList.add("TouchMap")
        if (isDnd) activeList.add("DND")
        if (isRotLocked) activeList.add("Rotate")
        if (isStepOn) activeList.add("Step")
        if (panelAwakeOn) activeList.add("Awake")

        panelStatusText?.apply {
            if (isRec) {
                text = "● RECORDING IN PROGRESS" +
                    if (activeList.size > 1) " • " + activeList.filterNot { it == "● REC" }.joinToString(" • ") else ""
                setTextColor(0xFFFCA5A5.toInt())
                background = GradientDrawable().apply {
                    setColor(0xFF3F1318.toInt())
                    cornerRadius = 10 * dp
                    setStroke((1 * dp).toInt(), 0xFFEF4444.toInt())
                }
            } else {
                text = if (activeList.isEmpty()) "Tap any tile to toggle" else "Active: ${activeList.joinToString(" • ")}"
                setTextColor(if (activeList.isEmpty()) 0xFF94A3B8.toInt() else 0xFF00E5FF.toInt())
                background = GradientDrawable().apply {
                    setColor(0xFF18202E.toInt())
                    cornerRadius = 10 * dp
                }
            }
        }

        fun styleTile(key: String, label: String, active: Boolean, activeColor: Int = 0xFF00E5FF.toInt()) {
            val circle = tileCircles[key] ?: return
            val icon = tileIcons[key]
            val tv = tileLabels[key]
            val tint = if (active) activeColor else 0xFFCBD5E1.toInt()
            circle.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (active) ((0x33 shl 24) or (activeColor and 0x00FFFFFF)) else 0xFF1A2230.toInt())
                setStroke((if (active) 1.6f else 1.1f * dp).toInt(), if (active) activeColor else 0xFF334155.toInt())
            }
            icon?.iconColor = if (active) activeColor else 0xFFE2E8F0.toInt()
            icon?.invalidate()
            tv?.text = label
            tv?.setTextColor(tint)
        }

        styleTile("fps", "FPS", st.fpsMonitorEnabled)
        styleTile("hz", if (st.refreshRateHz > 0) "${st.refreshRateHz}Hz" else "Hz", st.refreshRateHz >= 90)
        styleTile("aim", "Aim", st.crosshairEnabled)
        styleTile("sens", "Sens", st.touchSensitivityBoost)
        styleTile("touchmap", "TouchMapping", st.touchMappingEnabled)
        styleTile("step", "Step", isStepOn)
        styleTile("dnd", "DND", isDnd, activeColor = 0xFFA855F7.toInt())
        styleTile("net", "Net+", st.networkFocus)
        styleTile("rec", if (isRec) "● Rec" else "Rec", isRec, activeColor = 0xFFEF4444.toInt())
        styleTile("auto", "Auto", isAutoBright)
        styleTile("rotate", "Rotate", isRotLocked, activeColor = 0xFF00E5FF.toInt())
        styleTile("awake", "Awake", panelAwakeOn)
        styleTile("coords", "Coords", panelCoordsOn)
        styleTile("touch", "Touch", panelTouchOn)
        styleTile("lock", "Lock", panelLockedOn, activeColor = 0xFFA855F7.toInt())
        styleTile("perf_fixed", "FixedPerf", st.fixedPerfMode, activeColor = 0xFF00E5FF.toInt())
        styleTile("thermal", "ThermalOff", st.thermalOverride, activeColor = 0xFFF59E0B.toInt())
        styleTile("focus", "Focus", st.focusModeHeadsUpOff, activeColor = 0xFFA855F7.toInt())
        styleTile("blurs", "NoBlurs", st.disableWindowBlurs, activeColor = 0xFF00E5FF.toInt())
        styleTile("res_cycle", "Res ${st.globalResScalePercent}%", st.globalResScalePercent < 100, activeColor = 0xFF00E5FF.toInt())
        view.invalidate()
    }

    private fun showCockpitPanel(stPanel: com.anamar.core.data.TweaksState) {
        val dp = resources.displayMetrics.density
        val dm = resources.displayMetrics
        val deckWidth = (dm.widthPixels * 0.96f).toInt().coerceAtMost((680 * dp).toInt())
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        // Top Bar: Brightness slider | Collapse handle (×) | Volume slider
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((24 * dp).toInt(), 0, (24 * dp).toInt(), (4 * dp).toInt())
        }
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        if (Settings.System.canWrite(this)) {
            val curBright = try {
                Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            } catch (_: Exception) { 128 }
            topBar.addView(SeekBar(this).apply {
                max = 255
                progress = curBright
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, p)
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            })
        } else {
            topBar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        }

        // Center minimize/close pill
        val closePill = TextView(this).apply {
            text = "⌄  Close"
            textSize = 11f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding((14 * dp).toInt(), (4 * dp).toInt(), (14 * dp).toInt(), (4 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(stPanel.panelColor1Hex.toInt())
                cornerRadius = 12 * dp
            }
            setOnClickListener { removePanel() }
        }
        topBar.addView(closePill, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins((10 * dp).toInt(), 0, (10 * dp).toInt(), 0) })

        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        topBar.addView(SeekBar(this).apply {
            max = maxVol
            progress = curVol
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })
        root.addView(topBar, LinearLayout.LayoutParams(deckWidth, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Angled Cockpit Deck
        val deckFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(deckWidth, (148 * dp).toInt())
        }
        val deckBg = CockpitDeckView(
            context = this,
            color1 = stPanel.panelColor1Hex.toInt(),
            color2 = stPanel.panelColor2Hex.toInt(),
            bgOpacity = stPanel.panelOpacity,
            neonGlow = stPanel.panelGlowEnabled
        )
        val initStats = monitor.readStats(currentFps)
        deckBg.cpuPercent = initStats.cpuUsagePercent.coerceAtLeast(0)
        deckBg.ramPercent = if (initStats.ramTotalMb > 0) ((initStats.ramUsedMb * 100) / initStats.ramTotalMb).coerceIn(0, 100) else 0
        cockpitDeckView = deckBg
        deckFrame.addView(deckBg, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        tileCircles.clear()
        tileIcons.clear()
        tileLabels.clear()

        fun makeDeckTile(key: String, title: String, onClick: () -> Unit): LinearLayout {
            val wrap = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setOnClickListener { onClick() }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val circleSize = (36 * dp).toInt()
            val circle = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(circleSize, circleSize)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xFF1A2230.toInt())
                    setStroke((1.1f * dp).toInt(), 0xFF334155.toInt())
                }
            }
            val iconView = PanelIconView(this, key, 0xFFE2E8F0.toInt())
            circle.addView(iconView, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
            val labelTv = TextView(this).apply {
                text = title
                textSize = 9f
                setTextColor(0xFFCBD5E1.toInt())
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(0, (2 * dp).toInt(), 0, 0)
            }
            wrap.addView(circle)
            wrap.addView(labelTv)
            tileCircles[key] = circle
            tileIcons[key] = iconView
            tileLabels[key] = labelTv
            return wrap
        }

        val deckContent = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((34 * dp).toInt(), (18 * dp).toInt(), (34 * dp).toInt(), (8 * dp).toInt())
        }

        // Left 3x2 grid: FPS Hz Aim / Sens TouchMapping Step
        val leftGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        val lRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        lRow1.addView(makeDeckTile("fps", "FPS") {
            val st = prefs.getTweaksState()
            prefs.saveTweaksState(st.copy(fpsMonitorEnabled = !st.fpsMonitorEnabled))
            syncOverlays(); updatePanelStates()
        })
        lRow1.addView(makeDeckTile("hz", "Hz") {
            val st = prefs.getTweaksState()
            val next = if (st.refreshRateHz >= 90) 60 else 120
            prefs.saveTweaksState(st.copy(refreshRateHz = next))
            Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setRefreshRate(next) } }.start()
            updatePanelStates()
        })
        lRow1.addView(makeDeckTile("aim", "Aim") {
            val st = prefs.getTweaksState()
            prefs.saveTweaksState(st.copy(crosshairEnabled = !st.crosshairEnabled))
            syncOverlays(); updatePanelStates()
        })
        val lRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        lRow2.addView(makeDeckTile("sens", "Sens") {
            val st = prefs.getTweaksState()
            val next = !st.touchSensitivityBoost
            prefs.saveTweaksState(st.copy(touchSensitivityBoost = next))
            Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setTouchSensitivity(this@GameOverlayService, next) } }.start()
            updatePanelStates()
        })
        lRow2.addView(makeDeckTile("touchmap", "Map") {
            val st = prefs.getTweaksState()
            prefs.saveTweaksState(st.copy(touchMappingEnabled = !st.touchMappingEnabled))
            syncOverlays(); updatePanelStates()
        })
        lRow2.addView(makeDeckTile("step", "Step") {
            val st = prefs.getTweaksState()
            val next = if (st.footstepBoost == com.anamar.core.data.FootstepBoostLevel.OFF) com.anamar.core.data.FootstepBoostLevel.FOOTSTEP else com.anamar.core.data.FootstepBoostLevel.OFF
            prefs.saveTweaksState(st.copy(footstepBoost = next))
            com.anamar.core.engine.FootstepAudioEngine.apply(next)
            updatePanelStates()
        })
        leftGrid.addView(lRow1)
        leftGrid.addView(lRow2)
        deckContent.addView(leftGrid)

        // Center Core Bay
        val centerBay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams((142 * dp).toInt(), LinearLayout.LayoutParams.MATCH_PARENT)
        }
        val activeGamePkg = prefs.getLastGamePackage()
        val modeLabel = activeGamePkg?.let { prefs.getGameProfile(it).gameMode.label.uppercase() } ?: "STANDARD"
        centerBay.addView(TextView(this).apply {
            text = modeLabel
            setTextColor(Color.WHITE)
            textSize = 10f
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (4 * dp).toInt())
        })
        val cal = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val metaTv = TextView(this).apply {
            text = "${initStats.fps} FPS  $cal  ${initStats.batteryPercent}%"
            setTextColor(0xFF94A3B8.toInt())
            textSize = 9.5f
            gravity = Gravity.CENTER
        }
        panelHeaderMeta = metaTv
        centerBay.addView(metaTv)
        centerBay.addView(TextView(this).apply {
            text = "ANAMAR CORE"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setPadding(0, (8 * dp).toInt(), 0, (8 * dp).toInt())
        })
        val recRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val recText = TextView(this).apply {
            text = if (ScreenRecorderService.isRecording) "● REC IN PROGRESS" else "● REC"
            textSize = 9.5f
            setTextColor(if (ScreenRecorderService.isRecording) 0xFFEF4444.toInt() else 0xFF00E5FF.toInt())
            setPadding((10 * dp).toInt(), (3 * dp).toInt(), (10 * dp).toInt(), (3 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(0xFF1A2230.toInt())
                cornerRadius = 10 * dp
            }
            setOnClickListener {
                if (ScreenRecorderService.isRecording) {
                    stopService(Intent(this@GameOverlayService, ScreenRecorderService::class.java))
                    updatePanelStates()
                } else {
                    removePanel()
                    startActivity(Intent(this@GameOverlayService, ScreenRecordPermissionActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
        }
        panelStatusText = recText
        recRow.addView(recText)
        centerBay.addView(recRow)
        deckContent.addView(centerBay)

        // Right 3x2 grid: Settings DND Coords / Rotate Boost Net+
        val rightGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        val rRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        rRow1.addView(makeDeckTile("settings", "Settings") {
            removePanel()
            startActivity(Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        })
        rRow1.addView(makeDeckTile("dnd", "DND") {
            toggleDnd(); updatePanelStates()
        })
        rRow1.addView(makeDeckTile("coords", "Coords") {
            panelCoordsOn = !panelCoordsOn
            Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setPointerLocation(panelCoordsOn) } }.start()
            updatePanelStates()
        })
        val rRow2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f) }
        rRow2.addView(makeDeckTile("rotate", "Rotate") {
            toggleRotationLock(); updatePanelStates()
        })
        rRow2.addView(makeDeckTile("boost", "Boost") {
            monitor.clearBackgroundMemory()
            Toast.makeText(this, "Background memory cleared", Toast.LENGTH_SHORT).show()
        })
        rRow2.addView(makeDeckTile("net", "Net+") {
            val st = prefs.getTweaksState()
            val next = !st.networkFocus
            prefs.saveTweaksState(st.copy(networkFocus = next))
            Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setNetworkFocus(next) } }.start()
            updatePanelStates()
        })
        rightGrid.addView(rRow1)
        rightGrid.addView(rRow2)
        deckContent.addView(rightGrid)

        deckFrame.addView(deckContent, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(deckFrame)

        updatePanelStates()

        val params = WindowManager.LayoutParams(
            deckWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (8 * dp).toInt()
        }
        wm.addView(root, params)
        panelView = root
    }

    private fun removeMiniPanel() {
        miniPanelView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        miniPanelView = null
    }

    private fun createMiniPanelCard(title: String): Pair<LinearLayout, LinearLayout> {
        val dp = resources.displayMetrics.density
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(0xF2101520.toInt())
                cornerRadius = 18 * dp
                setStroke((1.2f * dp).toInt(), 0xFF00E5FF.toInt())
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (8 * dp).toInt())
        }
        header.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val closeBtn = TextView(this).apply {
            text = "×"
            textSize = 16f
            setTextColor(0xFF94A3B8.toInt())
            setPadding((8 * dp).toInt(), 0, (4 * dp).toInt(), 0)
            setOnClickListener { removeMiniPanel() }
        }
        header.addView(closeBtn)
        card.addView(header)
        return card to header
    }

    private fun addMiniPanel(view: View) {
        removeMiniPanel()
        val dp = resources.displayMetrics.density
        val params = WindowManager.LayoutParams(
            (250 * dp).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = (12 * dp).toInt()
        }
        wm.addView(view, params)
        miniPanelView = view
    }

    private fun showSensMiniPanel() {
        val dp = resources.displayMetrics.density
        var st = prefs.getTweaksState()
        val (card, _) = createMiniPanelCard("Sensitivity")

        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("LOW" to "Low", "MID" to "Mid", "HIGH" to "High", "CUSTOM" to "Custom").forEach { (key, label) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 10f
                gravity = Gravity.CENTER
                setPadding((4 * dp).toInt(), (6 * dp).toInt(), (4 * dp).toInt(), (6 * dp).toInt())
                setTextColor(if (st.sensPreset == key) 0xFF041016.toInt() else Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(if (st.sensPreset == key) 0xFF00E5FF.toInt() else 0xFF1C2535.toInt())
                    cornerRadius = 10 * dp
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins((2 * dp).toInt(), 0, (2 * dp).toInt(), 0)
                }
                setOnClickListener {
                    val mult = when (key) { "LOW" -> 0.8f; "HIGH" -> 1.4f; else -> 1.0f }
                    val boostVal = when (key) { "LOW" -> 20; "HIGH" -> 85; else -> 50 }
                    st = st.copy(sensPreset = key, sensHorizontal = mult, sensVertical = mult, sensBoost = boostVal, touchSensitivityBoost = key != "LOW")
                    prefs.saveTweaksState(st)
                    Thread { kotlinx.coroutines.runBlocking { com.anamar.core.engine.ShizukuEngine.setTouchSensitivity(this@GameOverlayService, st.touchSensitivityBoost) } }.start()
                    showSensMiniPanel()
                }
            }
            presetRow.addView(chip)
        }
        card.addView(presetRow)

        val hLabel = TextView(this).apply {
            text = "Horizontal: ${"%.2f".format(st.sensHorizontal)}x"
            setTextColor(0xFFCBD5E1.toInt()); textSize = 11f; setPadding(0, (8 * dp).toInt(), 0, 0)
        }
        card.addView(hLabel)
        card.addView(SeekBar(this).apply {
            max = 150
            progress = ((st.sensHorizontal - 0.5f) * 100).toInt().coerceIn(0, 150)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.5f + p / 100f
                        st = st.copy(sensHorizontal = v, sensPreset = "CUSTOM")
                        prefs.saveTweaksState(st)
                        hLabel.text = "Horizontal: ${"%.2f".format(v)}x"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        val vLabel = TextView(this).apply {
            text = "Vertical: ${"%.2f".format(st.sensVertical)}x"
            setTextColor(0xFFCBD5E1.toInt()); textSize = 11f; setPadding(0, (4 * dp).toInt(), 0, 0)
        }
        card.addView(vLabel)
        card.addView(SeekBar(this).apply {
            max = 150
            progress = ((st.sensVertical - 0.5f) * 100).toInt().coerceIn(0, 150)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.5f + p / 100f
                        st = st.copy(sensVertical = v, sensPreset = "CUSTOM")
                        prefs.saveTweaksState(st)
                        vLabel.text = "Vertical: ${"%.2f".format(v)}x"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        val bLabel = TextView(this).apply {
            text = "Boost: ${st.sensBoost}"
            setTextColor(0xFFCBD5E1.toInt()); textSize = 11f; setPadding(0, (4 * dp).toInt(), 0, 0)
        }
        card.addView(bLabel)
        card.addView(SeekBar(this).apply {
            max = 100
            progress = st.sensBoost
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        st = st.copy(sensBoost = p)
                        prefs.saveTweaksState(st)
                        bLabel.text = "Boost: $p"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        addMiniPanel(card)
    }

    private fun showCrosshairMiniPanel() {
        val dp = resources.displayMetrics.density
        var st = prefs.getTweaksState()
        val (card, _) = createMiniPanelCard("Crosshair")

        val toggleBtn = TextView(this).apply {
            text = if (st.crosshairEnabled) "Crosshair: ON (Tap to hide)" else "Crosshair: OFF (Tap to show)"
            textSize = 11f; gravity = Gravity.CENTER
            setTextColor(if (st.crosshairEnabled) 0xFF041016.toInt() else Color.WHITE)
            setPadding(0, (7 * dp).toInt(), 0, (7 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(if (st.crosshairEnabled) 0xFF00E5FF.toInt() else 0xFF1C2535.toInt())
                cornerRadius = 10 * dp
            }
            setOnClickListener {
                st = st.copy(crosshairEnabled = !st.crosshairEnabled)
                prefs.saveTweaksState(st)
                syncOverlays()
                showCrosshairMiniPanel()
            }
        }
        card.addView(toggleBtn)

        val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, (8 * dp).toInt(), 0, 0) }
        CrosshairStyle.entries.forEach { cs ->
            styleRow.addView(TextView(this).apply {
                text = cs.label; textSize = 9.5f; gravity = Gravity.CENTER
                setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
                setTextColor(if (st.crosshairStyle == cs) 0xFF041016.toInt() else Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(if (st.crosshairStyle == cs) 0xFF00E5FF.toInt() else 0xFF1C2535.toInt())
                    cornerRadius = 8 * dp
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins((2 * dp).toInt(), 0, (2 * dp).toInt(), 0)
                }
                setOnClickListener {
                    st = st.copy(crosshairStyle = cs, crosshairEnabled = true)
                    prefs.saveTweaksState(st); syncOverlays(); showCrosshairMiniPanel()
                }
            })
        }
        card.addView(styleRow)

        val colorRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, (8 * dp).toInt(), 0, (4 * dp).toInt()) }
        listOf(0xFFEF4444L, 0xFF00E5FFL, 0xFF22C55EL, 0xFFFACC15L, 0xFFA855F7L, 0xFFFFFFFFL).forEach { hex ->
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(hex.toInt())
                    if (st.crosshairColorHex == hex) setStroke((2 * dp).toInt(), Color.WHITE)
                }
                layoutParams = LinearLayout.LayoutParams((22 * dp).toInt(), (22 * dp).toInt()).apply {
                    setMargins((5 * dp).toInt(), 0, (5 * dp).toInt(), 0)
                }
                setOnClickListener {
                    st = st.copy(crosshairColorHex = hex, crosshairEnabled = true)
                    prefs.saveTweaksState(st); syncOverlays(); showCrosshairMiniPanel()
                }
            }
            colorRow.addView(dot)
        }
        card.addView(colorRow)

        val szLabel = TextView(this).apply { text = "Size: ${st.crosshairSizeDp} dp"; setTextColor(0xFFCBD5E1.toInt()); textSize = 11f }
        card.addView(szLabel)
        card.addView(SeekBar(this).apply {
            max = 34; progress = (st.crosshairSizeDp - 14).coerceIn(0, 34)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        st = st.copy(crosshairSizeDp = 14 + p)
                        prefs.saveTweaksState(st); syncOverlays(); szLabel.text = "Size: ${14 + p} dp"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        addMiniPanel(card)
    }

    private fun showFpsMiniPanel() {
        val dp = resources.displayMetrics.density
        var st = prefs.getTweaksState()
        val (card, _) = createMiniPanelCard("FPS Monitor")

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun metricChip(label: String, on: Boolean, toggle: () -> Unit): TextView {
            return TextView(this).apply {
                text = label; textSize = 10.5f; gravity = Gravity.CENTER
                setPadding(0, (7 * dp).toInt(), 0, (7 * dp).toInt())
                setTextColor(if (on) 0xFF041016.toInt() else Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(if (on) 0xFF00E5FF.toInt() else 0xFF1C2535.toInt())
                    cornerRadius = 8 * dp
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins((2 * dp).toInt(), 0, (2 * dp).toInt(), 0)
                }
                setOnClickListener { toggle() }
            }
        }
        row.addView(metricChip("FPS", st.hudShowFps) { st = st.copy(hudShowFps = !st.hudShowFps); prefs.saveTweaksState(st); showFpsMiniPanel() })
        row.addView(metricChip("CPU", st.hudShowCpu) { st = st.copy(hudShowCpu = !st.hudShowCpu); prefs.saveTweaksState(st); showFpsMiniPanel() })
        row.addView(metricChip("TMP", st.hudShowTemp) { st = st.copy(hudShowTemp = !st.hudShowTemp); prefs.saveTweaksState(st); showFpsMiniPanel() })
        row.addView(metricChip("RAM", st.hudShowRam) { st = st.copy(hudShowRam = !st.hudShowRam); prefs.saveTweaksState(st); showFpsMiniPanel() })
        card.addView(row)

        val opLabel = TextView(this).apply {
            text = "Opacity: ${(st.hudOpacity * 100).toInt()}%"
            setTextColor(0xFFCBD5E1.toInt()); textSize = 11f; setPadding(0, (10 * dp).toInt(), 0, 0)
        }
        card.addView(opLabel)
        card.addView(SeekBar(this).apply {
            max = 70; progress = ((st.hudOpacity - 0.3f) * 100).toInt().coerceIn(0, 70)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val v = 0.3f + p / 100f
                        st = st.copy(hudOpacity = v)
                        prefs.saveTweaksState(st)
                        opLabel.text = "Opacity: ${(v * 100).toInt()}%"
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })
        addMiniPanel(card)
    }

    private fun removePanel() {
        panelView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panelView = null
        panelStatusText = null
        panelHeaderMeta = null
        cockpitDeckView = null
        tileCircles.clear()
        tileIcons.clear()
        tileLabels.clear()
    }

    private fun makeDraggable(
        view: View,
        params: WindowManager.LayoutParams,
        snapToEdge: Boolean = false,
        onTap: (() -> Unit)? = null
    ) {
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        view.setOnTouchListener { _, event ->
            val dm = resources.displayMetrics
            val maxX = (dm.widthPixels - (view.width.takeIf { it > 0 } ?: (48 * dm.density).toInt())).coerceAtLeast(0)
            val maxY = (dm.heightPixels - (view.height.takeIf { it > 0 } ?: (48 * dm.density).toInt())).coerceAtLeast(0)
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) moved = true
                    params.x = (initX + dx).coerceIn(0, maxX)
                    params.y = if (params.gravity and Gravity.CENTER_VERTICAL != 0) {
                        (initY + dy).coerceIn(-maxY / 2, maxY / 2)
                    } else {
                        (initY + dy).coerceIn(0, maxY)
                    }
                    try { wm.updateViewLayout(view, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        onTap?.invoke()
                    } else if (snapToEdge) {
                        val margin = (8 * dm.density).toInt()
                        val targetX = if (params.x + view.width / 2 < dm.widthPixels / 2) margin else (maxX - margin).coerceAtLeast(margin)
                        ValueAnimator.ofInt(params.x, targetX).apply {
                            duration = 280L
                            interpolator = OvershootInterpolator(1.1f)
                            addUpdateListener { anim ->
                                params.x = anim.animatedValue as Int
                                try { wm.updateViewLayout(view, params) } catch (_: Exception) {}
                            }
                            start()
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        FpsSamplingEngine.endSession()?.let { prefs.saveSessionSummary(it) }
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        handler.removeCallbacks(statsRunnable)
        removeHud()
        removeCrosshair()
        removeTouchMapping()
        removeBubble()
        removePanel()
        removeMiniPanel()
        toggleLockShield(false)
    }

    companion object {
        const val ACTION_STOP = "com.anamar.core.STOP_OVERLAY"

        fun sync(context: Context) {
            val st = PrefsRepository(context).getTweaksState()
            val anyActive = st.fpsMonitorEnabled || st.crosshairEnabled ||
                st.inGamePanelEnabled || st.touchMappingEnabled
            val intent = Intent(context, GameOverlayService::class.java)
            if (anyActive && Settings.canDrawOverlays(context)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } else {
                context.stopService(intent)
            }
        }
    }
}
