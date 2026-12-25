package com.anamar.core.engine

import com.anamar.core.data.GameSessionSummary
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lightweight rolling-window FPS & frame-time sampler with duplicate/spike filtering
 * and per-session summary tracking.
 */
object FpsSamplingEngine {
    private const val MAX_SAMPLES = 60

    private val fpsWindow = ArrayDeque<Int>(MAX_SAMPLES)
    private val frameTimeMsWindow = ArrayDeque<Float>(MAX_SAMPLES)

    private var lastRawFps: Int = 0
    private var lastSampleTimeMs: Long = 0L

    // Active game session tracking
    private var activePkg: String? = null
    private var activeGameName: String = ""
    private var sessionStartMs: Long = 0L
    private var sessionFpsSum: Long = 0L
    private var sessionFpsCount: Int = 0
    private val sessionFpsSamples = ArrayList<Int>(256)
    private var peakCpuTempC: Float = 0f
    private var peakBatteryTempC: Float = 0f

    @Synchronized
    fun recordSample(rawFps: Int, cpuTempC: Float = 0f, batteryTempC: Float = 0f): Int {
        val now = System.currentTimeMillis()
        if (rawFps !in 1..240) {
            return if (fpsWindow.isEmpty()) 0 else fpsWindow.last()
        }

        // Ignore duplicate spikes within 150ms
        if (rawFps == lastRawFps && now - lastSampleTimeMs < 150L) {
            return currentFps()
        }

        // Soft spike rejection: clamp wild single-frame jumps > 90 fps if we already have history
        val filtered = if (fpsWindow.size >= 3) {
            val prevAvg = fpsWindow.takeLast(3).average()
            if (kotlin.math.abs(rawFps - prevAvg) > 90.0) {
                ((prevAvg * 0.65) + (rawFps * 0.35)).roundToInt().coerceIn(1, 240)
            } else {
                rawFps
            }
        } else {
            rawFps
        }

        lastRawFps = rawFps
        lastSampleTimeMs = now

        if (fpsWindow.size >= MAX_SAMPLES) fpsWindow.removeFirst()
        fpsWindow.addLast(filtered)

        val ftMs = (1000f / filtered.toFloat()).coerceIn(1f, 200f)
        if (frameTimeMsWindow.size >= MAX_SAMPLES) frameTimeMsWindow.removeFirst()
        frameTimeMsWindow.addLast(ftMs)

        if (activePkg != null) {
            sessionFpsSum += filtered
            sessionFpsCount++
            if (sessionFpsSamples.size < 1800) sessionFpsSamples.add(filtered)
            peakCpuTempC = max(peakCpuTempC, cpuTempC)
            peakBatteryTempC = max(peakBatteryTempC, batteryTempC)
        }

        return filtered
    }

    @Synchronized
    fun startSession(packageName: String, gameName: String) {
        if (activePkg == packageName) return
        activePkg = packageName
        activeGameName = gameName
        sessionStartMs = System.currentTimeMillis()
        sessionFpsSum = 0L
        sessionFpsCount = 0
        sessionFpsSamples.clear()
        peakCpuTempC = 0f
        peakBatteryTempC = 0f
    }

    @Synchronized
    fun endSession(): GameSessionSummary? {
        val pkg = activePkg ?: return null
        val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(1L)
        val summary = if (sessionFpsCount >= 2 && durationSec >= 5L) {
            val avg = (sessionFpsSum.toDouble() / sessionFpsCount).roundToInt()
            val sorted = sessionFpsSamples.sorted()
            val idx1 = ((sorted.size * 0.01).toInt()).coerceIn(0, sorted.lastIndex)
            val low1 = sorted[idx1]
            GameSessionSummary(
                packageName = pkg,
                gameName = activeGameName.ifBlank { pkg.substringAfterLast('.') },
                avgFps = avg,
                low1PercentFps = low1,
                peakCpuTempC = peakCpuTempC,
                peakBatteryTempC = peakBatteryTempC,
                durationSec = durationSec,
                timestampMs = System.currentTimeMillis()
            )
        } else null

        activePkg = null
        activeGameName = ""
        sessionStartMs = 0L
        sessionFpsSum = 0L
        sessionFpsCount = 0
        sessionFpsSamples.clear()
        peakCpuTempC = 0f
        peakBatteryTempC = 0f
        return summary
    }

    @Synchronized
    fun currentFps(): Int = fpsWindow.lastOrNull() ?: 0

    @Synchronized
    fun averageFps(): Int = if (fpsWindow.isEmpty()) 0 else fpsWindow.average().roundToInt()

    @Synchronized
    fun low1PercentFps(): Int {
        if (fpsWindow.isEmpty()) return 0
        val sorted = fpsWindow.sorted()
        val idx = ((sorted.size * 0.01).toInt()).coerceIn(0, sorted.lastIndex)
        return sorted[idx]
    }

    @Synchronized
    fun getFpsHistory(): List<Int> = fpsWindow.toList()

    @Synchronized
    fun getFrameTimeHistory(): List<Float> = frameTimeMsWindow.toList()
}
