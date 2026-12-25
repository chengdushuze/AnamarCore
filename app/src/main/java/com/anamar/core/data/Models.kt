package com.anamar.core.data

enum class GameModeOption(val label: String, val cliValue: String) {
    STANDARD("Standard", "standard"),
    PERFORMANCE("Performance", "performance"),
    BATTERY("Battery", "battery")
}

enum class LightTexturePreset(val label: String, val description: String) {
    OFF("Off", "Textures as the game draws them"),
    SOFT("Soft", "Textures slightly blurred"),
    PIXEL("Pixel", "Textures in sharp blocks"),
    FLAT("Flat", "Textures almost plain"),
    FLAT_PLAIN("Flat Plain", "Almost plain, without streaks"),
    RETRO("Retro", "Plain and blocky, also far away"),
    CUSTOM("Custom", "Custom mipmap & LOD bias")
}

enum class CrosshairStyle(val label: String) {
    SCOPE("Scope"),
    DOT("Dot"),
    CLASSIC("Classic"),
    CHEVRON("Chevron")
}

enum class PanelStyle(val label: String) {
    CORE("Core"),
    COCKPIT("Cockpit"),
    SIDE_RAIL("Side Rail")
}

enum class FootstepBoostLevel(val label: String, val gainMb: Int) {
    OFF("Off", 0),
    FOOTSTEP("Footstep", 600),
    CLARITY("Clarity", 450),
    PUNCH("Punch", 700),
    NIGHT("Night", 350),
    CUSTOM("Custom", 500)
}

enum class PrivateDnsOption(val label: String, val modeValue: String, val host: String) {
    OFF("Off", "off", ""),
    AUTO("Automatic", "opportunistic", ""),
    ADGUARD("AdGuard DNS", "hostname", "dns.adguard-dns.com"),
    CLOUDFLARE("Cloudflare 1.1.1.1", "hostname", "1dot1dot1dot1.cloudflare-dns.com"),
    GOOGLE("Google DNS", "hostname", "dns.google"),
    QUAD9("Quad9", "hostname", "dns.quad9.net"),
    CUSTOM("Custom Hostname", "hostname", "")
}

data class TouchZone(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Int = 56,
    val keyCode: Int = 0
)

data class TouchMacroStep(
    val xFraction: Float,
    val yFraction: Float,
    val delayMs: Long = 80L
)

data class TouchMacro(
    val id: String,
    val name: String,
    val keyCode: Int = 0,
    val steps: List<TouchMacroStep> = emptyList()
)

data class GameSessionSummary(
    val packageName: String,
    val gameName: String,
    val avgFps: Int,
    val low1PercentFps: Int,
    val peakCpuTempC: Float,
    val peakBatteryTempC: Float,
    val durationSec: Long,
    val timestampMs: Long
)

data class GameProfile(
    val packageName: String,
    val gameMode: GameModeOption = GameModeOption.STANDARD,
    val downscalePercent: Int = 100,
    val fpsLimit: Int = 0,
    val lightTexture: LightTexturePreset = LightTexturePreset.OFF,
    val customTextureScale: Int = 70,
    val useAngleDriver: Boolean = false,
    val textureMipmapLevel: Int = 0,
    val textureLodBias: Float = 0f,
    val textureFilterMode: String = "DEFAULT",
    val disablePostProcess: Boolean = false,
    val forceLowShadow: Boolean = false,
    val isCompiled: Boolean = false
)

data class GameItem(
    val packageName: String,
    val name: String,
    val playTimeMinutes: Int = 0,
    val lastPlayedMs: Long = 0L,
    val profile: GameProfile = GameProfile(packageName)
)

data class TweaksState(
    // Overlay
    val fpsMonitorEnabled: Boolean = false,
    val hudShowFps: Boolean = true,
    val hudShowCpu: Boolean = true,
    val hudShowTemp: Boolean = true,
    val hudShowRam: Boolean = true,
    val hudShowGraph: Boolean = true,
    val hudOpacity: Float = 0.90f,
    val crosshairEnabled: Boolean = false,
    val crosshairStyle: CrosshairStyle = CrosshairStyle.SCOPE,
    val crosshairSizeDp: Int = 24,
    val crosshairThicknessPx: Int = 2,
    val crosshairOpacity: Float = 0.85f,
    val crosshairOutline: Boolean = true,
    val crosshairColorHex: Long = 0xFFEF4444,
    val inGamePanelEnabled: Boolean = true,
    val panelStyle: PanelStyle = PanelStyle.SIDE_RAIL,
    val panelColor1Hex: Long = 0xFF00E5FF,
    val panelColor2Hex: Long = 0xFFA855F7,
    val panelGlowEnabled: Boolean = true,
    val panelOpacity: Float = 0.94f,
    val panelQuickSliders: Boolean = true,
    val screenRecorderBitrateMbps: Int = 8,
    val screenRecorderResolution: String = "Auto",
    val screenRecorderAudio: String = "No audio",
    // Touch
    val touchSensitivityBoost: Boolean = false,
    val sensPreset: String = "MID",
    val sensHorizontal: Float = 1.0f,
    val sensVertical: Float = 1.0f,
    val sensBoost: Int = 50,
    val touchMappingEnabled: Boolean = false,
    val touchMappingEditMode: Boolean = false,
    val zoneOpacity: Float = 0.85f,
    val zoneShowLabels: Boolean = true,
    val zoneShowOutlines: Boolean = true,
    // System tweaks
    val animationSpeed: Float = 1.0f,
    val networkFocus: Boolean = false,
    val stopBackgroundScan: Boolean = false,
    val refreshRateHz: Int = 0, // 0 = Default, up to 240
    val smallestWidthDp: Int = 0,
    val turnOffVibration: Boolean = false,
    val footstepBoost: FootstepBoostLevel = FootstepBoostLevel.OFF,
    // v1.0.1 Muimex11 System Tweaks
    val fixedPerfMode: Boolean = false,
    val thermalOverride: Boolean = false,
    val focusModeHeadsUpOff: Boolean = false,
    val disableWindowBlurs: Boolean = false,
    val globalResScalePercent: Int = 100, // 100, 85, 75, 60, 50
    val privateDnsOption: PrivateDnsOption = PrivateDnsOption.AUTO,
    val privateDnsCustomHost: String = "",
    // Samsung One UI
    val samsungGosDisabled: Boolean = false,
    val samsungRamPlusOff: Boolean = false,
    val samsungLoggingFrozen: Boolean = false,
    val samsungSecurityFrozen: Boolean = false,
    val samsungBloatFrozen: Boolean = false
)

data class SystemStats(
    val fps: Int = 0,
    val cpuUsagePercent: Int = 0,
    val cpuFreqMhz: Int = 0,
    val cpuTempC: Float = 0f,
    val batteryTempC: Float = 0f,
    val batteryPercent: Int = 100,
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val netTxKbps: Int = 0,
    val netRxKbps: Int = 0,
    val chipsetName: String = "Unknown SoC",
    val maxRefreshRateHz: Int = 60
)
