package com.anamar.core.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import com.anamar.core.data.PrefsRepository
import com.anamar.core.data.TouchMacro
import com.anamar.core.data.TouchZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class TouchMappingAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Pre-built GestureDescription path cache for low-latency dispatch
    private val cachedGestures = ConcurrentHashMap<String, GestureDescription>()
    private var lastCacheW = 0
    private var lastCacheH = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsRepository(this)
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No UI scraping needed; service only performs synthetic touch gestures for mapped keys/controllers.
    }

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!::prefs.isInitialized) prefs = PrefsRepository(this)
        val state = prefs.getTweaksState()
        if (!state.touchMappingEnabled || state.touchMappingEditMode) return false

        // 1. Check multi-touch combo macros first
        val macro = prefs.getTouchMacros().firstOrNull { it.keyCode != 0 && it.keyCode == event.keyCode }
        if (macro != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                dispatchMacro(macro)
            }
            return true
        }

        // 2. Check single touch zones
        val matched = prefs.getTouchZones().firstOrNull { it.keyCode != 0 && it.keyCode == event.keyCode }
            ?: return false

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            dispatchZoneTap(matched)
        }
        return true
    }

    fun dispatchZoneTap(zone: TouchZone) {
        val dm = resources.displayMetrics
        if (dm.widthPixels != lastCacheW || dm.heightPixels != lastCacheH) {
            cachedGestures.clear()
            lastCacheW = dm.widthPixels
            lastCacheH = dm.heightPixels
        }
        val key = "${zone.id}_${zone.xFraction}_${zone.yFraction}"
        val gesture = cachedGestures.getOrPut(key) {
            val x = (zone.xFraction * dm.widthPixels).coerceIn(1f, dm.widthPixels - 1f)
            val y = (zone.yFraction * dm.heightPixels).coerceIn(1f, dm.heightPixels - 1f)
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 40L)
            GestureDescription.Builder().addStroke(stroke).build()
        }
        dispatchGesture(gesture, null, null)
    }

    fun dispatchMacro(macro: TouchMacro) {
        if (macro.steps.isEmpty()) return
        val dm = resources.displayMetrics
        serviceScope.launch {
            for (step in macro.steps) {
                val x = (step.xFraction * dm.widthPixels).coerceIn(1f, dm.widthPixels - 1f)
                val y = (step.yFraction * dm.heightPixels).coerceIn(1f, dm.heightPixels - 1f)
                val path = Path().apply { moveTo(x, y) }
                val stroke = GestureDescription.StrokeDescription(path, 0L, 35L)
                dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
                if (step.delayMs > 0L) delay(step.delayMs.coerceIn(20L, 2000L))
            }
        }
    }

    /**
     * Analog stick / right-stick camera drag helper for hardware gamepads & Bluetooth controllers.
     * Call from an Activity/Overlay receiving MotionEvent (SOURCE_JOYSTICK / SOURCE_GAMEPAD).
     */
    fun dispatchAnalogAim(axisX: Float, axisY: Float, sensitivity: Float = 1.0f) {
        val deadzone = 0.14f
        if (kotlin.math.abs(axisX) < deadzone && kotlin.math.abs(axisY) < deadzone) return
        val dm = resources.displayMetrics
        val cx = dm.widthPixels * 0.72f
        val cy = dm.heightPixels * 0.50f
        val maxDelta = dm.heightPixels * 0.14f * sensitivity.coerceIn(0.4f, 2.5f)
        val tx = (cx + axisX * maxDelta).coerceIn(2f, dm.widthPixels - 2f)
        val ty = (cy + axisY * maxDelta).coerceIn(2f, dm.heightPixels - 2f)
        val path = Path().apply {
            moveTo(cx, cy)
            lineTo(tx, ty)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun clearGestureCache() {
        cachedGestures.clear()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: TouchMappingAccessibilityService? = null
            private set

        fun isServiceEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val target = "${context.packageName}/${TouchMappingAccessibilityService::class.java.name}"
            return enabled.contains(target, ignoreCase = true)
        }

        fun keyLabel(keyCode: Int): String = when (keyCode) {
            0 -> "None"
            KeyEvent.KEYCODE_VOLUME_UP -> "Vol Up"
            KeyEvent.KEYCODE_VOLUME_DOWN -> "Vol Down"
            KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
            KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
            KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
            KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
            KeyEvent.KEYCODE_BUTTON_A -> "Btn A"
            KeyEvent.KEYCODE_BUTTON_B -> "Btn B"
            KeyEvent.KEYCODE_BUTTON_X -> "Btn X"
            KeyEvent.KEYCODE_BUTTON_Y -> "Btn Y"
            KeyEvent.KEYCODE_SPACE -> "Space"
            KeyEvent.KEYCODE_F -> "Key F"
            KeyEvent.KEYCODE_R -> "Key R"
            else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        }

        val BINDABLE_KEYS = listOf(
            0,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_F,
            KeyEvent.KEYCODE_R
        )

        /** Helper to forward controller MotionEvent right-stick to active service. */
        fun handleControllerMotion(event: MotionEvent, sensitivity: Float = 1.0f): Boolean {
            val svc = instance ?: return false
            val rx = event.getAxisValue(MotionEvent.AXIS_Z)
            val ry = event.getAxisValue(MotionEvent.AXIS_RZ)
            if (kotlin.math.abs(rx) > 0.14f || kotlin.math.abs(ry) > 0.14f) {
                svc.dispatchAnalogAim(rx, ry, sensitivity)
                return true
            }
            return false
        }
    }
}
