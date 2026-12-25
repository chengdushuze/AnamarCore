package com.anamar.core.engine

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.WindowManager
import java.io.File

data class FeatureSupportItem(
    val feature: String,
    val detail: String,
    val supported: Boolean
)

data class DeviceSpecs(
    // Identity
    val manufacturer: String,
    val model: String,
    val brand: String,
    val device: String,
    val board: String,
    val hardware: String,
    // CPU / SoC
    val socName: String,
    val cpuCores: Int,
    val abis: String,
    val is64Bit: Boolean,
    val maxCpuFreqLabel: String,
    // OS
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildDisplay: String,
    // Display & GPU
    val resolutionPx: String,
    val densityDpi: Int,
    val smallestWidthDp: Int,
    val currentRefreshHz: Int,
    val maxRefreshHz: Int,
    val supportedRatesLabel: String,
    val glEsVersion: String,
    val hasVulkan: Boolean,
    // Memory & Storage
    val ramUsedGb: String,
    val ramTotalGb: String,
    val storageFreeGb: String,
    val storageTotalGb: String,
    // Battery
    val batteryLevel: Int,
    val batteryTempC: Float,
    val batteryVoltageMv: Int,
    val batteryHealth: String,
    val batteryStatus: String,
    val batteryTech: String,
    // Sensors
    val sensorCount: Int,
    val hasGyroscope: Boolean,
    val hasAccelerometer: Boolean,
    val hasMagnetometer: Boolean,
    // Compatibility
    val verdictTitle: String,
    val verdictSubtitle: String,
    val verdictLevel: Int, // 2 = Fully Supported, 1 = Partially Supported, 0 = Limited
    val featureChecks: List<FeatureSupportItem>
)

object DeviceSpecsReader {
    fun read(context: Context): DeviceSpecs {
        val pm = context.packageManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val dm = context.resources.displayMetrics

        // SoC & CPU
        val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val m = Build.SOC_MODEL
            val mfr = Build.SOC_MANUFACTURER
            when {
                !m.isNullOrBlank() && m != "unknown" && !mfr.isNullOrBlank() && mfr != "unknown" -> "$mfr $m"
                !m.isNullOrBlank() && m != "unknown" -> m
                else -> Build.HARDWARE
            }
        } else {
            "${Build.HARDWARE} (${Build.BOARD})"
        }
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val abis = Build.SUPPORTED_ABIS.joinToString(", ")
        val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        val maxCpuKhz = readMaxCpuFreqKhz(cpuCores)
        val maxCpuFreqLabel = if (maxCpuKhz > 0) "${"%.2f".format(maxCpuKhz / 1_000_000f)} GHz" else "N/A"

        // Display & Refresh rates
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display ?: wm.defaultDisplay
        } else {
            wm.defaultDisplay
        }
        val currentHz = display?.refreshRate?.toInt() ?: 60
        val allRates = display?.supportedModes
            ?.map { it.refreshRate.toInt() }
            ?.distinct()
            ?.sorted()
            ?: listOf(currentHz)
        val maxHz = allRates.maxOrNull() ?: currentHz
        val supportedRatesLabel = allRates.joinToString(" / ") { "${it}Hz" }
        val resolutionPx = "${dm.widthPixels} × ${dm.heightPixels}"
        val smallestWidthDp = context.resources.configuration.smallestScreenWidthDp
        val glEsVersion = try {
            am.deviceConfigurationInfo.glEsVersion ?: "Unknown"
        } catch (_: Exception) {
            "Unknown"
        }
        val hasVulkan = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)

        // Memory
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ramTotalGb = "%.2f GB".format(mi.totalMem / (1024.0 * 1024.0 * 1024.0))
        val ramUsedGb = "%.2f GB".format((mi.totalMem - mi.availMem).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0))

        // Storage
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val storageTotalGb = "%.1f GB".format(totalBytes / (1024.0 * 1024.0 * 1024.0))
        val storageFreeGb = "%.1f GB".format(freeBytes / (1024.0 * 1024.0 * 1024.0))

        // Battery
        val bIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bLevel = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val bScale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryLevel = if (bScale > 0) (bLevel * 100) / bScale else 0
        val batteryTempC = (bIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val batteryVoltageMv = bIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val batteryTech = bIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"
        val batteryHealth = when (bIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val batteryStatus = when (bIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        // Sensors
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val allSensors = sm.getSensorList(Sensor.TYPE_ALL)
        val hasGyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
        val hasAccel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        val hasMag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

        // Compatibility checks
        val sdkOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        val gameManagerOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val shizukuReady = ShizukuEngine.status.value == ShizukuStatus.READY
        val highHzOk = maxHz >= 90
        val ramOk = mi.totalMem >= 3L * 1024L * 1024L * 1024L

        val checks = listOf(
            FeatureSupportItem(
                "Game Space, HUD & Crosshair",
                if (sdkOk) "Supported on Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" else "Requires Android 8.0+",
                sdkOk
            ),
            FeatureSupportItem(
                "Game Mode, Downscale & FPS Limit",
                if (gameManagerOk) "Android 12+ GameManager supported (requires Shizuku)" else "Requires Android 12+ (API 31+)",
                gameManagerOk
            ),
            FeatureSupportItem(
                "Shizuku Privileged Engine",
                if (shizukuReady) "Connected & active" else "Not connected yet (grant in Core tab)",
                shizukuReady
            ),
            FeatureSupportItem(
                "High Refresh Rate Control",
                if (highHzOk) "Up to $maxHz Hz supported ($supportedRatesLabel)" else "60 Hz panel detected",
                highHzOk
            ),
            FeatureSupportItem(
                "64-bit Gaming Performance",
                if (is64Bit) "64-bit ABI supported ($abis)" else "32-bit only ($abis)",
                is64Bit
            ),
            FeatureSupportItem(
                "Vulkan Graphics API",
                if (hasVulkan) "Hardware Vulkan supported" else "OpenGL ES $glEsVersion only",
                hasVulkan
            ),
            FeatureSupportItem(
                "Memory Headroom (3 GB+)",
                "$ramTotalGb total RAM ($ramUsedGb used)",
                ramOk
            )
        )

        val coreScore = listOf(sdkOk, gameManagerOk, is64Bit, ramOk).count { it }
        val (level, title, subtitle) = when {
            sdkOk && gameManagerOk && ramOk -> Triple(
                2,
                "Device Fully Supported",
                "All Anamar Core features work on this device."
            )
            sdkOk -> Triple(
                1,
                "Partially Supported",
                "HUD, Crosshair, Panel, Recorder & basic tweaks work. GameManager Downscale/FPS Limit needs Android 12+."
            )
            else -> Triple(
                0,
                "Limited Support",
                "Android ${Build.VERSION.RELEASE} is below the recommended Android 8.0+."
            )
        }

        return DeviceSpecs(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            device = Build.DEVICE,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            socName = socName,
            cpuCores = cpuCores,
            abis = abis,
            is64Bit = is64Bit,
            maxCpuFreqLabel = maxCpuFreqLabel,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "Unknown",
            buildDisplay = Build.DISPLAY,
            resolutionPx = resolutionPx,
            densityDpi = dm.densityDpi,
            smallestWidthDp = smallestWidthDp,
            currentRefreshHz = currentHz,
            maxRefreshHz = maxHz,
            supportedRatesLabel = supportedRatesLabel,
            glEsVersion = glEsVersion,
            hasVulkan = hasVulkan,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            storageFreeGb = storageFreeGb,
            storageTotalGb = storageTotalGb,
            batteryLevel = batteryLevel,
            batteryTempC = batteryTempC,
            batteryVoltageMv = batteryVoltageMv,
            batteryHealth = batteryHealth,
            batteryStatus = batteryStatus,
            batteryTech = batteryTech,
            sensorCount = allSensors.size,
            hasGyroscope = hasGyro,
            hasAccelerometer = hasAccel,
            hasMagnetometer = hasMag,
            verdictTitle = title,
            verdictSubtitle = "$subtitle ($coreScore/4 core checks passed)",
            verdictLevel = level,
            featureChecks = checks
        )
    }

    private fun readMaxCpuFreqKhz(cores: Int): Long {
        var maxKhz = 0L
        for (i in 0 until cores.coerceAtMost(12)) {
            try {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (f.exists()) {
                    val v = f.readText().trim().toLongOrNull() ?: 0L
                    if (v > maxKhz) maxKhz = v
                }
            } catch (_: Exception) {
            }
        }
        return maxKhz
    }
}
