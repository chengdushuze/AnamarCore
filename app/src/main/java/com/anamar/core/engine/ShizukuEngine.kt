package com.anamar.core.engine

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import com.anamar.core.BuildConfig
import com.anamar.core.IShellService
import com.anamar.core.data.GameModeOption
import com.anamar.core.data.LightTexturePreset
import com.anamar.core.data.PrivateDnsOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import kotlin.math.min

enum class ShizukuStatus {
    NOT_RUNNING,
    NO_PERMISSION,
    READY
}

data class ShizukuResult(
    val ok: Boolean,
    val output: String,
    val userMessage: String
)

object ShizukuEngine {
    private const val REQ_CODE = 1042
    private const val MAX_RETRIES = 6
    private const val BASE_RETRY_MS = 800L

    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    private val _isReconnecting = MutableStateFlow(false)
    val isReconnecting: StateFlow<Boolean> = _isReconnecting

    @Volatile
    private var shellService: IShellService? = null

    @Volatile
    private var isBound = false

    private var retryAttempt = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private val retryRunnable = Runnable { attemptReconnect() }

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(BuildConfig.APPLICATION_ID, ShellUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shell_service")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = IShellService.Stub.asInterface(service)
            isBound = true
            retryAttempt = 0
            _isReconnecting.value = false
            _lastError.value = null
            _status.value = ShizukuStatus.READY
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            isBound = false
            if (isAliveSafe()) {
                scheduleReconnect("Shizuku service disconnected — reconnecting…")
            } else {
                _status.value = ShizukuStatus.NOT_RUNNING
                _lastError.value = "Shizuku stopped — tap to reconnect"
            }
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        retryAttempt = 0
        refreshStatus()
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        isBound = false
        _status.value = ShizukuStatus.NOT_RUNNING
        _lastError.value = "Shizuku stopped — tap to reconnect"
        scheduleReconnect("Shizuku binder lost — waiting to reconnect…")
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQ_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                _lastError.value = null
                _status.value = ShizukuStatus.READY
                bindUserService()
            } else {
                _status.value = ShizukuStatus.NO_PERMISSION
                _lastError.value = "Shizuku permission denied — grant Anamar Core in Shizuku"
            }
        }
    }

    private var initialized = false

    fun init() {
        if (initialized) {
            refreshStatus()
            return
        }
        try {
            Shizuku.addBinderReceivedListenerSticky(binderListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
            initialized = true
            refreshStatus()
        } catch (_: Throwable) {
            _status.value = ShizukuStatus.NOT_RUNNING
            _lastError.value = "Shizuku API unavailable on this device"
        }
    }

    private fun isAliveSafe(): Boolean = try {
        Shizuku.pingBinder() && !Shizuku.isPreV11()
    } catch (_: Throwable) {
        false
    }

    fun refreshStatus(): ShizukuStatus {
        val st = try {
            val alive = Shizuku.pingBinder()
            if (!alive) {
                _lastError.value = "Shizuku stopped — tap to reconnect"
                ShizukuStatus.NOT_RUNNING
            } else if (Shizuku.isPreV11()) {
                _lastError.value = "Shizuku version is too old — update Shizuku"
                ShizukuStatus.NOT_RUNNING
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                _lastError.value = null
                bindUserService()
                ShizukuStatus.READY
            } else {
                _lastError.value = "Shizuku running — tap to grant Anamar Core permission"
                ShizukuStatus.NO_PERMISSION
            }
        } catch (_: Throwable) {
            _lastError.value = "Shizuku stopped — tap to reconnect"
            ShizukuStatus.NOT_RUNNING
        }
        _status.value = st
        return st
    }

    /** Call on Activity onResume or when user taps Reconnect. */
    fun reconnectNow() {
        retryAttempt = 0
        mainHandler.removeCallbacks(retryRunnable)
        isBound = false
        shellService = null
        refreshStatus()
    }

    private fun scheduleReconnect(reason: String) {
        if (retryAttempt >= MAX_RETRIES) {
            _isReconnecting.value = false
            _lastError.value = "Shizuku stopped — tap to reconnect"
            return
        }
        _isReconnecting.value = true
        _lastError.value = reason
        val delayMs = min(BASE_RETRY_MS * (1L shl retryAttempt), 15_000L)
        retryAttempt++
        mainHandler.removeCallbacks(retryRunnable)
        mainHandler.postDelayed(retryRunnable, delayMs)
    }

    private fun attemptReconnect() {
        if (isAliveSafe() && hasPermissionSafe()) {
            bindUserService()
            _status.value = ShizukuStatus.READY
            _isReconnecting.value = false
            _lastError.value = null
        } else if (retryAttempt < MAX_RETRIES) {
            scheduleReconnect("Retrying Shizuku connection ($retryAttempt/$MAX_RETRIES)…")
        } else {
            _isReconnecting.value = false
            _status.value = if (isAliveSafe()) ShizukuStatus.NO_PERMISSION else ShizukuStatus.NOT_RUNNING
        }
    }

    private fun hasPermissionSafe(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQ_CODE)
            }
        } catch (_: Throwable) {
            _lastError.value = "Could not open Shizuku permission prompt"
        }
    }

    private fun bindUserService() {
        if (!isBound || shellService == null) {
            try {
                Shizuku.bindUserService(userServiceArgs, serviceConnection)
            } catch (_: Throwable) {
                scheduleReconnect("Binding Shizuku shell service…")
            }
        }
    }

    fun clearError() {
        _lastError.value = null
    }

    suspend fun exec(command: String): String = withContext(Dispatchers.IO) {
        val svc = shellService
        if (svc == null) {
            if (isAliveSafe() && hasPermissionSafe()) {
                bindUserService()
            } else {
                _lastError.value = "Shizuku stopped — tap to reconnect"
            }
            return@withContext ""
        }
        return@withContext try {
            svc.exec(command) ?: ""
        } catch (_: Exception) {
            shellService = null
            isBound = false
            scheduleReconnect("Shizuku connection dropped — reconnecting…")
            ""
        }
    }

    suspend fun execResult(command: String, successMsg: String, failMsg: String = "Shizuku stopped — tap to reconnect"): ShizukuResult {
        if (_status.value != ShizukuStatus.READY) {
            return ShizukuResult(false, "", failMsg)
        }
        val out = exec(command)
        val hasErr = out.contains("Permission denied", ignoreCase = true) ||
            out.contains("Unknown command", ignoreCase = true) ||
            out.contains("Exception", ignoreCase = true)
        return if (hasErr) {
            val cleaned = out.lineSequence().firstOrNull { it.isNotBlank() }?.take(120) ?: failMsg
            _lastError.value = cleaned
            ShizukuResult(false, out, cleaned)
        } else {
            ShizukuResult(true, out, successMsg)
        }
    }

    // -------------------------------------------------------------------------
    // Core Game & Profile Commands
    // -------------------------------------------------------------------------

    suspend fun applyGameMode(pkg: String, mode: GameModeOption): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return exec("cmd game mode ${mode.cliValue} $pkg")
        }
        return "Requires Android 12+ GameManager (using local profile)"
    }

    suspend fun applyDownscale(pkg: String, percent: Int): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val ratio = (percent.coerceIn(30, 100) / 100f)
            val cmd = if (percent >= 100) {
                "cmd game set --downscale disable $pkg"
            } else {
                "cmd game mode performance $pkg; cmd game set --mode 2 --downscale $ratio $pkg"
            }
            return exec(cmd)
        }
        return "Downscale requires Android 12+"
    }

    suspend fun applyFpsLimit(pkg: String, fps: Int): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cmd = if (fps <= 0) {
                "cmd game set --fps 0 $pkg"
            } else {
                "cmd game mode performance $pkg; cmd game set --mode 2 --fps $fps $pkg"
            }
            return exec(cmd)
        }
        return "FPS Limit requires Android 12+"
    }

    suspend fun checkAnglePackage(): String? {
        if (_status.value != ShizukuStatus.READY) return null
        val out = exec("pm list packages | grep -i angle | head -n 1").trim()
        return if (out.startsWith("package:")) out.removePrefix("package:").trim() else null
    }

    suspend fun injectTap(xPx: Int, yPx: Int): String = exec("input tap $xPx $yPx")

    suspend fun setPointerLocation(enable: Boolean): String =
        exec("settings put system pointer_location ${if (enable) 1 else 0}")

    suspend fun setShowTouches(enable: Boolean): String =
        exec("settings put system show_touches ${if (enable) 1 else 0}")

    suspend fun takeScreenshot(): String {
        val path = "/sdcard/Pictures/AnamarCore_${System.currentTimeMillis()}.png"
        return exec("mkdir -p /sdcard/Pictures; screencap -p $path")
    }

    suspend fun applyLightTexture(
        pkg: String,
        preset: LightTexturePreset,
        customScalePercent: Int = 70,
        useAngleDriver: Boolean = false,
        mipmapLevel: Int = 0,
        lodBias: Float = 0f,
        filterMode: String = "DEFAULT",
        disablePostProcess: Boolean = false,
        forceLowShadow: Boolean = false
    ): String {
        val customRatio = (customScalePercent.coerceIn(30, 100) / 100f)
        val cmds = mutableListOf<String>()
        if (useAngleDriver && preset != LightTexturePreset.OFF) {
            val anglePkg = checkAnglePackage()
            if (anglePkg == null) {
                _lastError.value = "ANGLE not installed on this device — using standard GL driver"
            } else {
                cmds.add("settings put global angle_gl_driver_selection_pkgs $pkg")
                cmds.add("settings put global angle_gl_driver_selection_values angle")
            }
        } else {
            cmds.add("settings delete global angle_gl_driver_selection_pkgs")
            cmds.add("settings delete global angle_gl_driver_selection_values")
        }
        when (preset) {
            LightTexturePreset.OFF -> cmds.addAll(
                listOf(
                    "setprop debug.hwui.use_buffer_age true",
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.sf.latch_unsignaled 0",
                    "setprop debug.hwui.skip_empty_damage true",
                    "cmd game set --downscale disable $pkg"
                )
            )
            LightTexturePreset.SOFT -> cmds.addAll(
                listOf(
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.sf.disable_backpressure 1",
                    "setprop debug.sf.latch_unsignaled 1",
                    "cmd game set --mode 2 --downscale 0.85 $pkg"
                )
            )
            LightTexturePreset.PIXEL -> cmds.addAll(
                listOf(
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.hwui.filter_test_overhead false",
                    "setprop debug.hwui.disable_draw_defer true",
                    "cmd game set --mode 2 --downscale 0.65 $pkg"
                )
            )
            LightTexturePreset.FLAT -> cmds.addAll(
                listOf(
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.hwui.disable_vsync false",
                    "setprop debug.hwui.disable_draw_reorder true",
                    "cmd game set --mode 2 --downscale 0.55 $pkg"
                )
            )
            LightTexturePreset.FLAT_PLAIN -> cmds.addAll(
                listOf(
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.sf.disable_backpressure 1",
                    "setprop debug.hwui.disable_draw_defer true",
                    "cmd game set --mode 2 --downscale 0.50 $pkg"
                )
            )
            LightTexturePreset.RETRO -> cmds.addAll(
                listOf(
                    "setprop debug.egl.force_msaa false",
                    "setprop debug.hwui.disable_draw_defer true",
                    "setprop debug.hwui.disable_draw_reorder true",
                    "cmd game set --mode 2 --downscale 0.40 $pkg"
                )
            )
            LightTexturePreset.CUSTOM -> {
                val effectiveRatio = (customRatio - (mipmapLevel * 0.04f) - (lodBias * 0.02f)).coerceIn(0.30f, 1.0f)
                cmds.add("setprop debug.egl.force_msaa false")
                cmds.add("setprop debug.hwui.filter_test_overhead ${if (filterMode == "NEAREST") "false" else "true"}")
                if (disablePostProcess) {
                    cmds.add("setprop debug.sf.disable_backpressure 1")
                }
                if (forceLowShadow) {
                    cmds.add("setprop debug.hwui.disable_draw_defer true")
                    cmds.add("setprop debug.hwui.disable_draw_reorder true")
                }
                cmds.add("cmd game set --mode 2 --downscale ${"%.2f".format(effectiveRatio)} $pkg")
            }
        }
        val out = exec(cmds.joinToString("; "))
        exec("am force-stop $pkg")
        return out
    }

    suspend fun resetGameProfile(pkg: String): String {
        return exec(
            "cmd game mode standard $pkg; " +
                "cmd game set --downscale disable $pkg; " +
                "cmd game set --fps 0 $pkg; " +
                "settings delete global angle_gl_driver_selection_pkgs; " +
                "settings delete global angle_gl_driver_selection_values"
        )
    }

    suspend fun resetGraphics(): String {
        return exec(
            "settings delete global angle_gl_driver_selection_pkgs; " +
                "settings delete global angle_gl_driver_selection_values; " +
                "setprop debug.egl.force_msaa false; " +
                "setprop debug.sf.disable_backpressure 0; " +
                "setprop debug.sf.latch_unsignaled 0; " +
                "setprop debug.hwui.disable_draw_defer false; " +
                "setprop debug.hwui.disable_draw_reorder false; " +
                "wm size reset; wm density reset"
        )
    }

    suspend fun compilePackage(pkg: String): String =
        exec("cmd package compile -m speed-profile -f $pkg")

    suspend fun compileAllGames(packages: List<String>): String {
        if (packages.isEmpty()) return "No games to compile"
        val joined = packages.joinToString("; ") { "cmd package compile -m speed-profile -f $it" }
        return exec(joined)
    }

    // -------------------------------------------------------------------------
    // v1.0.1 Muimex11 System Commands
    // -------------------------------------------------------------------------

    suspend fun gameBoost(pkg: String? = null): ShizukuResult {
        val gameCmd = if (!pkg.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "; cmd game mode performance $pkg"
        } else ""
        return execResult(
            "am kill-all; pm trim-caches 1G$gameCmd",
            if (!pkg.isNullOrBlank()) "Game Boost applied for $pkg" else "Game Boost completed (RAM & cache trimmed)"
        )
    }

    suspend fun ramBoost(): ShizukuResult =
        execResult("am kill-all", "Background processes cleared")

    suspend fun cleanCache(): ShizukuResult =
        execResult("pm trim-caches 999G", "App caches trimmed")

    suspend fun runFstrim(): ShizukuResult =
        execResult("sm fstrim", "Storage fstrim completed")

    suspend fun setFixedPerformanceMode(enable: Boolean): ShizukuResult =
        execResult(
            "cmd power set-fixed-performance-mode-enabled ${if (enable) "true" else "false"}",
            if (enable) "Fixed Performance Mode enabled" else "Fixed Performance Mode disabled"
        )

    suspend fun setThermalOverride(enable: Boolean): ShizukuResult {
        val cmd = if (enable) {
            "cmd thermalservice override-status 0"
        } else {
            "cmd thermalservice reset"
        }
        return execResult(
            cmd,
            if (enable) "Thermal override active (status 0)" else "Thermal throttling restored to default"
        )
    }

    suspend fun setFocusMode(enable: Boolean): ShizukuResult =
        execResult(
            "settings put global heads_up_notifications_enabled ${if (enable) 0 else 1}",
            if (enable) "Focus Mode ON (heads-up muted)" else "Focus Mode OFF (heads-up restored)"
        )

    suspend fun setDisableWindowBlurs(disable: Boolean): ShizukuResult =
        execResult(
            "settings put global disable_window_blurs ${if (disable) 1 else 0}",
            if (disable) "Window blurs disabled" else "Window blurs restored"
        )

    suspend fun setGlobalResolutionScale(percent: Int): ShizukuResult {
        if (_status.value != ShizukuStatus.READY) {
            return ShizukuResult(false, "", "Shizuku stopped — tap to reconnect")
        }
        if (percent >= 100) {
            return execResult("wm size reset; wm density reset", "Display resolution reset to 100%")
        }
        val sizeOut = exec("wm size")
        val physMatch = Regex("Physical size:\\s*(\\d+)x(\\d+)").find(sizeOut)
            ?: Regex("(\\d+)x(\\d+)").find(sizeOut)
        if (physMatch == null) {
            return ShizukuResult(false, sizeOut, "Could not read physical display size")
        }
        val physW = physMatch.groupValues[1].toIntOrNull() ?: return ShizukuResult(false, sizeOut, "Invalid screen width")
        val physH = physMatch.groupValues[2].toIntOrNull() ?: return ShizukuResult(false, sizeOut, "Invalid screen height")
        val scale = percent.coerceIn(50, 100) / 100f
        val newW = ((physW * scale).toInt() / 2) * 2
        val newH = ((physH * scale).toInt() / 2) * 2
        return execResult("wm size ${newW}x${newH}", "Resolution scaled to $percent% (${newW}x${newH})")
    }

    suspend fun setPrivateDns(option: PrivateDnsOption, customHost: String = ""): ShizukuResult {
        val cmd = when (option) {
            PrivateDnsOption.OFF -> "settings put global private_dns_mode off"
            PrivateDnsOption.AUTO -> "settings put global private_dns_mode opportunistic"
            PrivateDnsOption.CUSTOM -> {
                val host = customHost.trim()
                if (host.isBlank()) {
                    return ShizukuResult(false, "", "Enter a valid Private DNS hostname")
                }
                "settings put global private_dns_mode hostname; settings put global private_dns_specifier $host"
            }
            else -> "settings put global private_dns_mode hostname; settings put global private_dns_specifier ${option.host}"
        }
        val label = if (option == PrivateDnsOption.CUSTOM) customHost.trim() else option.label
        return execResult(cmd, "Private DNS set to $label")
    }

    suspend fun setAppFrozen(pkg: String, freeze: Boolean): ShizukuResult {
        val cmd = if (freeze) "pm disable-user --user 0 $pkg" else "pm enable --user 0 $pkg"
        return execResult(cmd, if (freeze) "Froze $pkg" else "Unfroze $pkg")
    }

    suspend fun forceStopPackage(pkg: String): ShizukuResult =
        execResult("am force-stop $pkg", "Force-stopped $pkg")

    suspend fun getForegroundPackageViaShizuku(): String? {
        if (_status.value != ShizukuStatus.READY) return null
        val out = exec("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' | head -n 3")
        val match = Regex("([a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+)/").find(out)
        return match?.groupValues?.getOrNull(1)
    }

    suspend fun resetAllTweaks(): ShizukuResult {
        val cmd = listOf(
            "cmd power set-fixed-performance-mode-enabled false",
            "cmd thermalservice reset",
            "settings put global heads_up_notifications_enabled 1",
            "settings put global disable_window_blurs 0",
            "settings put global window_animation_scale 1.0",
            "settings put global transition_animation_scale 1.0",
            "settings put global animator_duration_scale 1.0",
            "settings delete system min_refresh_rate",
            "settings delete system peak_refresh_rate",
            "settings put global wifi_scan_always_enabled 1",
            "settings put global ble_scan_always_enabled 1",
            "cmd netpolicy set restrict-background false",
            "settings delete global angle_gl_driver_selection_pkgs",
            "settings delete global angle_gl_driver_selection_values",
            "setprop debug.egl.force_msaa false",
            "setprop debug.sf.disable_backpressure 0",
            "setprop debug.sf.latch_unsignaled 0",
            "setprop debug.hwui.disable_draw_defer false",
            "setprop debug.hwui.disable_draw_reorder false",
            "wm size reset",
            "wm density reset"
        ).joinToString("; ")
        return execResult(cmd, "All system tweaks reset to defaults")
    }

    // -------------------------------------------------------------------------
    // Samsung One UI Commands
    // -------------------------------------------------------------------------

    suspend fun samsungMaxBoost(): ShizukuResult {
        val cmd = listOf(
            "am kill-all",
            "pm trim-caches 1G",
            "cmd power set-fixed-performance-mode-enabled true",
            "cmd thermalservice override-status 0",
            "settings put global disable_window_blurs 1",
            "settings put global heads_up_notifications_enabled 0"
        ).joinToString("; ")
        return execResult(cmd, "Samsung One UI Max Boost applied")
    }

    suspend fun samsungSetGosDisabled(disable: Boolean): ShizukuResult {
        val action = if (disable) "disable-user --user 0" else "enable --user 0"
        return execResult(
            "pm $action com.samsung.android.game.gos",
            if (disable) "Samsung GOS disabled" else "Samsung GOS restored"
        )
    }

    suspend fun samsungDisableRamPlus(disable: Boolean): ShizukuResult {
        val valMb = if (disable) 0 else 4096
        return execResult(
            "settings put global ram_expand_size $valMb",
            if (disable) "RAM Plus disabled (reboot to apply)" else "RAM Plus restored (4 GB, reboot to apply)"
        )
    }

    suspend fun samsungFreezeLogging(freeze: Boolean): ShizukuResult {
        val pkgs = listOf(
            "com.sec.android.diagmonagent",
            "com.samsung.android.dqagent",
            "com.sec.android.soagent"
        )
        val cmd = pkgs.joinToString("; ") {
            if (freeze) "pm disable-user --user 0 $it" else "pm enable --user 0 $it"
        }
        return execResult(
            cmd,
            if (freeze) "Samsung logging daemons frozen" else "Samsung logging daemons restored"
        )
    }

    suspend fun samsungFreezeSecurity(freeze: Boolean): ShizukuResult {
        val pkgs = listOf(
            "com.samsung.android.sm.devicesecurity",
            "com.samsung.android.app.spage"
        )
        val cmd = pkgs.joinToString("; ") {
            if (freeze) "pm disable-user --user 0 $it" else "pm enable --user 0 $it"
        }
        return execResult(
            cmd,
            if (freeze) "Device Security daemon frozen" else "Device Security daemon restored"
        )
    }

    suspend fun samsungFreezeBloatware(freeze: Boolean): ShizukuResult {
        val pkgs = listOf(
            "com.samsung.android.bixby.agent",
            "com.samsung.android.app.tips",
            "com.samsung.android.game.gamehome",
            "com.samsung.android.arzone",
            "com.samsung.android.messaging"
        )
        val cmd = pkgs.joinToString("; ") {
            if (freeze) "pm disable-user --user 0 $it" else "pm enable --user 0 $it"
        }
        return execResult(
            cmd,
            if (freeze) "Samsung bloatware frozen" else "Samsung bloatware restored"
        )
    }

    suspend fun samsungRestoreDefaults(): ShizukuResult {
        samsungSetGosDisabled(false)
        samsungDisableRamPlus(false)
        samsungFreezeLogging(false)
        samsungFreezeSecurity(false)
        samsungFreezeBloatware(false)
        return resetAllTweaks().copy(userMessage = "All Samsung One UI defaults restored")
    }

    // -------------------------------------------------------------------------
    // Existing System Controls
    // -------------------------------------------------------------------------

    suspend fun setAnimationSpeed(context: Context, scale: Float) {
        if (_status.value == ShizukuStatus.READY) {
            exec(
                "settings put global window_animation_scale $scale; " +
                    "settings put global transition_animation_scale $scale; " +
                    "settings put global animator_duration_scale $scale"
            )
        } else if (Settings.System.canWrite(context)) {
            try {
                Settings.Global.putFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
                Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
                Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
            } catch (_: SecurityException) {
            }
        }
    }

    suspend fun setRefreshRate(hz: Int) {
        val safeHz = hz.coerceIn(0, 240)
        if (safeHz <= 0) {
            exec("settings delete system min_refresh_rate; settings delete system peak_refresh_rate")
        } else {
            exec("settings put system min_refresh_rate $safeHz; settings put system peak_refresh_rate $safeHz")
        }
    }

    suspend fun setSmallestWidth(dp: Int) {
        if (dp <= 0) {
            exec("wm density reset")
        } else {
            val sizeOut = exec("wm size")
            val match = Regex("(\\d+)x(\\d+)").find(sizeOut)
            if (match != null) {
                val w = match.groupValues[1].toIntOrNull() ?: 1080
                val h = match.groupValues[2].toIntOrNull() ?: 2400
                val minPx = minOf(w, h)
                val targetDensity = ((minPx * 160f) / dp).toInt().coerceIn(160, 640)
                exec("wm density $targetDensity")
            }
        }
    }

    suspend fun setBackgroundScan(stop: Boolean) {
        val valInt = if (stop) 0 else 1
        exec(
            "settings put global wifi_scan_always_enabled $valInt; " +
                "settings put global ble_scan_always_enabled $valInt"
        )
    }

    suspend fun setNetworkFocus(enable: Boolean) {
        exec("cmd netpolicy set restrict-background ${if (enable) "true" else "false"}")
    }

    suspend fun setTouchSensitivity(context: Context, boost: Boolean) {
        val speed = if (boost) 7 else 0
        if (_status.value == ShizukuStatus.READY) {
            exec("settings put system pointer_speed $speed")
        } else if (Settings.System.canWrite(context)) {
            try {
                Settings.System.putInt(context.contentResolver, "pointer_speed", speed)
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    suspend fun setVibrationOff(context: Context, off: Boolean) {
        val v = if (off) 0 else 1
        if (_status.value == ShizukuStatus.READY) {
            exec("settings put system haptic_feedback_enabled $v; settings put system vibrate_on $v")
        } else if (Settings.System.canWrite(context)) {
            try {
                Settings.System.putInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, v)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun readProcStatLine(): String? {
        if (_status.value != ShizukuStatus.READY) return null
        val out = exec("head -n 1 /proc/stat")
        return if (out.startsWith("cpu ")) out.trim() else null
    }

    private var lastGfxPkg: String? = null
    private var lastGfxFrames: Long = 0L
    private var lastGfxTimeMs: Long = 0L

    /**
     * Computes real FPS via Shizuku using:
     * 1) dumpsys SurfaceFlinger --latency on the game's SurfaceView/BLAST layer
     * 2) dumpsys gfxinfo <pkg> Total frames rendered delta
     */
    suspend fun readSurfaceFlingerFps(pkg: String?): Int? {
        if (_status.value != ShizukuStatus.READY) return null

        if (!pkg.isNullOrBlank()) {
            val layerOut = exec("dumpsys SurfaceFlinger --list | grep -F '$pkg' | grep -E 'SurfaceView|BLAST' | tail -n 1").trim()
            if (layerOut.isNotBlank()) {
                val safeLayer = layerOut.replace("'", "")
                val out = exec("dumpsys SurfaceFlinger --latency '$safeLayer'")
                val fps = parseSurfaceFlingerLatency(out)
                if (fps != null) return fps
            }

            val gfxOut = exec("dumpsys gfxinfo $pkg | grep -m 1 'Total frames rendered:'")
            val totalFrames = Regex("(\\d+)").find(gfxOut)?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (totalFrames != null) {
                val now = System.currentTimeMillis()
                if (lastGfxPkg == pkg && lastGfxTimeMs > 0L && totalFrames >= lastGfxFrames) {
                    val dtMs = now - lastGfxTimeMs
                    val df = totalFrames - lastGfxFrames
                    lastGfxFrames = totalFrames
                    lastGfxTimeMs = now
                    if (dtMs in 200L..5000L && df > 0L) {
                        val fps = ((df * 1000.0) / dtMs).toInt()
                        if (fps in 1..240) return fps
                    }
                } else {
                    lastGfxPkg = pkg
                    lastGfxFrames = totalFrames
                    lastGfxTimeMs = now
                }
            }
        }

        val globalOut = exec("dumpsys SurfaceFlinger --latency")
        return parseSurfaceFlingerLatency(globalOut)
    }

    private fun parseSurfaceFlingerLatency(out: String): Int? {
        if (out.isBlank()) return null
        val timestamps = out.lineSequence()
            .drop(1)
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("\\s+"))
                parts.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L && it != Long.MAX_VALUE }
            }
            .toList()
        if (timestamps.size < 2) return null
        val spanNs = timestamps.last() - timestamps.first()
        if (spanNs <= 0L) return null
        val fps = (((timestamps.size - 1) * 1_000_000_000.0) / spanNs).toInt()
        return fps.takeIf { it in 1..240 }
    }
}
