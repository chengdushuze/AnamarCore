package com.anamar.core.engine

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.view.WindowManager
import com.anamar.core.data.SystemStats
import java.io.File
import java.io.RandomAccessFile

class SystemMonitor(private val context: Context) {
    private var prevIdle = 0L
    private var prevTotal = 0L

    private var prevTxBytes = TrafficStats.getTotalTxBytes()
    private var prevRxBytes = TrafficStats.getTotalRxBytes()
    private var prevNetTimeMs = System.currentTimeMillis()

    fun getChipsetName(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && soc != "unknown") "$soc (${Build.HARDWARE})" else Build.HARDWARE
        } else {
            "${Build.HARDWARE} • ${Build.BOARD}"
        }
    }

    fun getMaxRefreshRateHz(): Int {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display ?: wm.defaultDisplay
            } else {
                wm.defaultDisplay
            }
            display?.supportedModes?.maxOfOrNull { it.refreshRate.toInt() } ?: 60
        } catch (_: Exception) {
            60
        }
    }

    fun readStats(currentFps: Int, shizukuCpuOverride: Int? = null): SystemStats {
        val (battTempC, level) = readBatteryInfo()
        val (usedMb, totalMb) = readRamInfo()
        val cpu = shizukuCpuOverride ?: readCpuUsagePercent()
        val cpuFreq = readCpuFreqMhz()
        val cpuTemp = readCpuTempC().let { if (it > 0f) it else battTempC }
        val (txKbps, rxKbps) = readNetworkKbps()
        return SystemStats(
            fps = currentFps,
            cpuUsagePercent = cpu,
            cpuFreqMhz = cpuFreq,
            cpuTempC = cpuTemp,
            batteryTempC = battTempC,
            batteryPercent = level,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            netTxKbps = txKbps,
            netRxKbps = rxKbps,
            chipsetName = getChipsetName(),
            maxRefreshRateHz = getMaxRefreshRateHz()
        )
    }

    private fun readBatteryInfo(): Pair<Float, Int> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (scale > 0) (level * 100) / scale else 0
        return (tempTenths / 10f) to pct
    }

    private fun readRamInfo(): Pair<Int, Int> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalMb = (mi.totalMem / (1024 * 1024)).toInt()
        val availMb = (mi.availMem / (1024 * 1024)).toInt()
        return (totalMb - availMb).coerceAtLeast(0) to totalMb
    }

    private fun readCpuFreqMhz(): Int {
        return try {
            var maxFreqKhz = 0L
            for (i in 0 until 8) {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                if (f.exists()) {
                    val v = f.readText().trim().toLongOrNull() ?: 0L
                    if (v > maxFreqKhz) maxFreqKhz = v
                }
            }
            (maxFreqKhz / 1000L).toInt()
        } catch (_: Exception) {
            0
        }
    }

    private fun readCpuTempC(): Float {
        return try {
            var maxC = 0f
            for (i in 0 until 12) {
                val typeFile = File("/sys/class/thermal/thermal_zone$i/type")
                val tempFile = File("/sys/class/thermal/thermal_zone$i/temp")
                if (!tempFile.exists()) continue
                val typeName = if (typeFile.exists()) typeFile.readText().trim().lowercase() else ""
                if (typeName.contains("cpu") || typeName.contains("soc") || typeName.contains("tsens") || typeName.contains("ap")) {
                    val raw = tempFile.readText().trim().toFloatOrNull() ?: continue
                    val celsius = if (raw > 1000f) raw / 1000f else if (raw > 200f) raw / 10f else raw
                    if (celsius in 15f..120f && celsius > maxC) {
                        maxC = celsius
                    }
                }
            }
            maxC
        } catch (_: Exception) {
            0f
        }
    }

    private fun readNetworkKbps(): Pair<Int, Int> {
        return try {
            val now = System.currentTimeMillis()
            val curTx = TrafficStats.getTotalTxBytes()
            val curRx = TrafficStats.getTotalRxBytes()
            if (curTx == TrafficStats.UNSUPPORTED.toLong() || curRx == TrafficStats.UNSUPPORTED.toLong()) {
                return 0 to 0
            }
            val dtSec = ((now - prevNetTimeMs) / 1000.0).coerceAtLeast(0.5)
            val dTx = (curTx - prevTxBytes).coerceAtLeast(0L)
            val dRx = (curRx - prevRxBytes).coerceAtLeast(0L)
            prevTxBytes = curTx
            prevRxBytes = curRx
            prevNetTimeMs = now
            val txKbps = ((dTx / 1024.0) / dtSec).toInt().coerceAtLeast(0)
            val rxKbps = ((dRx / 1024.0) / dtSec).toInt().coerceAtLeast(0)
            txKbps to rxKbps
        } catch (_: Exception) {
            0 to 0
        }
    }

    /**
     * Reads real CPU load across Snapdragon, MediaTek, Exynos, Tensor, and Unisoc:
     * tries /proc/stat first, then /sys/devices/system/cpu/cpuN/cpufreq.
     */
    private fun readCpuUsagePercent(): Int {
        try {
            RandomAccessFile("/proc/stat", "r").use { reader ->
                val line = reader.readLine()
                if (line != null && line.startsWith("cpu ")) {
                    val parsed = parseProcStatLine(line)
                    if (parsed != null) return parsed
                }
            }
        } catch (_: Exception) {
        }

        return try {
            var sumRatio = 0f
            var cores = 0
            for (i in 0 until 12) {
                val base = "/sys/devices/system/cpu/cpu$i/cpufreq"
                val curFile = File("$base/scaling_cur_freq")
                val maxFile = File("$base/cpuinfo_max_freq")
                if (curFile.exists() && maxFile.exists()) {
                    val cur = curFile.readText().trim().toFloatOrNull() ?: continue
                    val max = maxFile.readText().trim().toFloatOrNull() ?: continue
                    if (max > 0f) {
                        sumRatio += (cur / max).coerceIn(0f, 1f)
                        cores++
                    }
                }
            }
            if (cores > 0) ((sumRatio / cores) * 100).toInt().coerceIn(0, 100) else -1
        } catch (_: Exception) {
            -1
        }
    }

    fun parseProcStatLine(line: String): Int? {
        val toks = line.trim().split(Regex("\\s+"))
        if (toks.size < 5) return null
        val user = toks[1].toLongOrNull() ?: return null
        val nice = toks[2].toLongOrNull() ?: return null
        val sys = toks[3].toLongOrNull() ?: return null
        val idle = toks[4].toLongOrNull() ?: return null
        val iowait = toks.getOrNull(5)?.toLongOrNull() ?: 0L
        val total = user + nice + sys + idle + iowait
        val dTotal = total - prevTotal
        val dIdle = idle - prevIdle
        prevTotal = total
        prevIdle = idle
        if (dTotal <= 0) return null
        return (((dTotal - dIdle) * 100) / dTotal).toInt().coerceIn(0, 100)
    }

    fun getWeeklyPlayTimeMinutes(packageName: String): Int {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val weekAgo = now - (7L * 24L * 60L * 60L * 1000L)
            val statsMap = usm.queryAndAggregateUsageStats(weekAgo, now)
            val fgMs = statsMap?.get(packageName)?.totalTimeInForeground ?: 0L
            (fgMs / 60_000L).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun getForegroundPackage(): String? {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 10_000L, now)
            stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        } catch (_: Exception) {
            null
        }
    }

    fun clearBackgroundMemory() {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)
        for (app in apps) {
            if (app.packageName != context.packageName) {
                try {
                    am.killBackgroundProcesses(app.packageName)
                } catch (_: Exception) {
                }
            }
        }
    }
}
